# Hướng dẫn chọn và dùng lock (Optimistic lock / Distributed lock)

Service chạy nhiều pod trên k8s, nên mọi cơ chế lock trong JVM (`synchronized`, `ReentrantLock`) **không** bảo vệ được dữ liệu dùng chung giữa các pod. Có hai cơ chế dùng được, và nguồn sự thật cuối cùng luôn là DB.

## 1. Chọn cơ chế nào

| Tình huống | Chọn | Lý do |
|---|---|---|
| Tranh chấp thấp, xung đột hiếm (sửa hồ sơ, cập nhật cấu hình) | Optimistic lock | Không tốn round-trip Redis, không chặn ai |
| Người dùng sửa form dựa trên dữ liệu đã xem | Optimistic lock + version từ client, **không retry** | Phải báo cho người dùng tải lại, không được tự ghi đè |
| Tranh chấp cao trên cùng 1 bản ghi (trừ kho hàng hot, flash sale) | Distributed lock (+ `@Version` làm chốt chặn) | Xếp hàng thay vì retry dồn dập; demo: 200 luồng → optimistic hết retry 19 request, distributed thành công 200 |
| Gọi hệ thống ngoài không idempotent, job chỉ được chạy 1 pod | Distributed lock | Không có version DB để so sánh |
| Ràng buộc đơn giản, 1 câu lệnh (`stock = stock - ? WHERE stock >= ?`) | Atomic update ở DB | Nhanh nhất, không cần lock |

Distributed lock **không** thay thế được ràng buộc ở DB: Redis failover, GC pause dài hoặc lease hết hạn đều có thể khiến 2 pod cùng giữ lock. Vì vậy entity vẫn giữ `@Version` và DB vẫn có `CHECK`/`UNIQUE` constraint.

## 2. Thành phần trong repo

| Thành phần | Vị trí | Vai trò |
|---|---|---|
| `@Version` | `model/Product.java` | Hibernate tự thêm `WHERE version = ?` khi update, lệch thì ném `ObjectOptimisticLockingFailureException` |
| `@Retryable` (Spring Framework 7) | `service/impl/ProductServiceImpl.java` | Retry khi xung đột version; bật bằng `config/ResilienceConfiguration.java` |
| `RetryConfig.OptimisticLock` | `constants/RetryConfig.java` | Cấu hình retry dùng chung: 5 lần, 20ms, x2, jitter 10ms, tối đa 200ms |
| `@DistributedLock` | `annotation/DistributedLock.java` + `annotation/handler/DistributedLockAspect.java` | Lock khai báo bằng annotation, key là SpEL |
| `DistributedLockTemplate` | `concurrency/DistributedLockTemplate.java` | Lock bằng code khi key chỉ biết lúc runtime hoặc cần lock một đoạn trong method |
| `LockKey` | `constants/LockKey.java` | Tên resource và thời gian chờ; key Redis = `lock:{resource}:{key}` |
| Handler 409 | `exception/handler/GlobalExceptionHandler.java` | Hết retry → `4090003 CONCURRENT_MODIFICATION`; chờ lock quá hạn → `4090001 RESOURCE_LOCKED` |

## 3. Thứ tự lớp bọc (rất quan trọng)

```
@Retryable            (ngoài cùng, Spring tự đặt trước mọi advisor khác)
  @LogsActivity       (AspectOrder.LOGS_ACTIVITY = 10)
    @VersionCache     (AspectOrder.VERSION_CACHE = 20)
      @DistributedLock (AspectOrder.DISTRIBUTED_LOCK = 30)
        @Transactional (LOWEST_PRECEDENCE)
          method
```

- **Retry phải bọc ngoài transaction**: mỗi lần retry là một transaction mới, đọc lại bản ghi với version mới. Retry bên trong transaction cũ thì chỉ đọc lại dữ liệu cũ trong persistence context.
- **Lock phải bọc ngoài transaction**: thứ tự đúng là lock → begin → commit → unlock. Nếu unlock trước commit, pod khác lấy được lock và đọc dữ liệu chưa commit. `DistributedLockTemplate` sẽ log `[LOCK_INSIDE_TRANSACTION]` khi bị gọi trong một transaction đang mở.

## 4. Quy tắc khi thêm mới

1. Entity có cập nhật đồng thời thì luôn có cột `version BIGINT NOT NULL DEFAULT 0` và `@Version`.
2. Luôn `saveAndFlush` trong method có retry để xung đột lộ ra ngay trong method thay vì lúc commit.
3. Chỉ retry `OptimisticLockingFailureException`. Lỗi nghiệp vụ (`BusinessException`, hết hàng...) không được retry.
4. Cập nhật từ form người dùng: so version request với entity, lệch thì trả 409, **không** retry.
5. Key lock phải theo từng bản ghi (`#code`, `#userId`...), không lock cả bảng. Thêm resource mới vào `LockKey`.
6. Mặc định `leaseTime = -1` để Redisson watchdog tự gia hạn. Chỉ đặt lease cố định khi chắc chắn thời gian xử lý ngắn hơn lease; nếu lease hết trước, template log `[LOCK_LEASE_EXPIRED]`.
7. `waitTime` ngắn (mặc định 3s) và trả 409 khi quá hạn. Không chờ vô hạn, tránh dồn thread khi Redis chậm.
8. Annotation chỉ có tác dụng khi gọi qua proxy Spring. Gọi nội bộ trong cùng class thì dùng `DistributedLockTemplate`.

## 5. Chạy thử

Các request mẫu nằm ở cuối `api.http` / `test.http`. Endpoint burst trả về `consistent = true` khi `stockBefore - stockAfter == succeeded * quantity`.

```
POST /api/v1/lock/products/{code}/burst?strategy=OPTIMISTIC|DISTRIBUTED&concurrency=20&quantity=1
```
