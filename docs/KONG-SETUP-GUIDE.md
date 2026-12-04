# Hướng dẫn setup Kong Gateway làm API Gateway

Stack tham chiếu: Kong Gateway OSS `3.9.1`, chế độ **DB-less (declarative)**, Docker Compose.

Phía trước Kong có Nginx làm edge proxy — xem [NGINX-SETUP-GUIDE.md](NGINX-SETUP-GUIDE.md).

---

## 1. Kiến trúc

```
Client ──► Kong :8000 ──► template-app :8080
           │  /template/api/v1/thread → /api/v1/thread
           │
           ├─ correlation-id  (sinh/forward X-Request-ID → RequestIdFilter)
           ├─ cors
           ├─ rate-limiting   (theo IP)
           ├─ request-size-limiting
           └─ prometheus      (metrics ở :8100/metrics)
```

| Port | Mục đích | Expose |
|---|---|---|
| `8000` | Proxy — client gọi vào đây | public |
| `8001` | Admin API | chỉ `127.0.0.1` |
| `8002` | Kong Manager (UI, read-only ở DB-less) | chỉ `127.0.0.1` |
| `8100` | Status API (`/status`, `/metrics`) — dùng cho k8s probe & Prometheus | trong network |

### Vì sao DB-less?

- Config nằm trong git (`kong/kong.yml`) → review qua PR, rollback bằng git.
- Không cần Postgres riêng cho Kong; mỗi node Kong độc lập, scale ngang thoải mái (phù hợp chạy nhiều replica trên k8s).
- Đánh đổi: không tạo route/consumer qua Admin API lúc runtime (Admin API chỉ đọc, trừ `POST /config`). Plugin cần lưu state (vd. rate-limiting) phải dùng Redis nếu muốn đếm chung giữa các node.

## 2. Các file trong repo

| Đường dẫn | Nội dung |
|---|---|
| `docker-compose.yml` | Service `kong` |
| `kong/kong.yml` | Declarative config: services, routes, plugins |

## 3. Chạy local

```bash
docker compose --env-file .env.docker up -d kong

# Kiểm tra
docker compose exec kong kong health
curl -i http://localhost:8000/template/api/v1/thread
```

Response sẽ có header `X-Request-ID` (do Kong sinh) và `RateLimit-Remaining`. Log app hiển thị cùng request id đó vì `RequestIdFilter` đọc header `X-Request-ID`.

Gửi request id của riêng mình — Kong giữ nguyên, không sinh mới:

```bash
curl -i -H 'X-Request-ID: my-trace-123' http://localhost:8000/template/api/v1/thread
```

Đổi port qua biến môi trường: `KONG_PROXY_PORT`, `KONG_ADMIN_PORT`, `KONG_MANAGER_PORT`.

## 4. Thay đổi config

1. Sửa `kong/kong.yml`.
2. Validate:
   ```bash
   docker compose exec kong kong config parse /kong/declarative/kong.yml
   ```
3. Áp dụng **không cần restart** (hot reload):
   ```bash
   curl -sS -X POST http://localhost:8001/config -F config=@kong/kong.yml
   ```
   Hoặc `docker compose restart kong`.

Xem config đang chạy: `curl -s http://localhost:8001/services`, `.../routes`, `.../plugins`, hoặc mở Kong Manager http://localhost:8002.

## 5. Thêm một service mới

```yaml
services:
  - name: order-service
    url: http://order-app:8080
    routes:
      - name: order-api
        paths:
          - /order
        strip_path: true
```

Quy ước: mỗi service một prefix (`/template`, `/order`…), `strip_path: true` để app không cần biết prefix.

## 6. Thêm xác thực (key-auth)

```yaml
consumers:
  - username: merchant-a
    keyauth_credentials:
      - key: '{vault://env/merchant-a-key}'   # đọc từ env MERCHANT_A_KEY, không commit key vào git

services:
  - name: template-service
    plugins:
      - name: key-auth
        config:
          key_names:
            - X-API-Key
          hide_credentials: true
```

Kong gắn header `X-Consumer-Username` khi forward sang app — app có thể dùng để biết caller là ai.
Thay bằng plugin `jwt` hoặc `openid-connect` (Enterprise) nếu dùng token.

## 7. Lên production / k8s

### 7.1. Rate limiting khi chạy nhiều node Kong

`policy: local` đếm riêng từng node → với N replica, giới hạn thực tế ≈ N × `minute`. Đổi sang Redis để đếm chung:

```yaml
- name: rate-limiting
  config:
    minute: 600
    policy: redis
    redis:
      host: redis
      port: 6379
      password: '{vault://env/redis-password}'   # env REDIS_PASSWORD
      database: 1                                # tách DB với app
    fault_tolerant: true                          # Redis chết vẫn cho request qua
```

### 7.2. Chỉ expose Kong

- App chỉ nhận traffic qua Kong: bỏ `ports` của `app` (compose) / Service `ClusterIP` (k8s).
- **Không** public Admin API (`8001`) và Kong Manager (`8002`). Trên k8s có thể tắt hẳn: `KONG_ADMIN_LISTEN: 'off'`.
- `KONG_TRUSTED_IPS`: đặt bằng CIDR của load balancer phía trước, không để `0.0.0.0/0`, để client không giả mạo được `X-Forwarded-For`.
- CORS: thay `origins: ['*']` bằng danh sách domain frontend cụ thể.

### 7.3. Triển khai trên Kubernetes

Hai lựa chọn:

| Cách | Khi nào |
|---|---|
| **Kong Ingress Controller** (Helm chart `kong/ingress`) | Muốn khai báo route bằng `Ingress`/`HTTPRoute` (Gateway API) + `KongPlugin` CRD ngay trong manifest của từng service |
| **Kong DB-less + ConfigMap** chứa `kong.yml` | Giữ nguyên file `kong.yml` như local, đơn giản nhất |

Probe dùng status listener:

```yaml
readinessProbe:
  httpGet: { path: /status/ready, port: 8100 }
livenessProbe:
  httpGet: { path: /status, port: 8100 }
```

### 7.4. Header forward sang app

Kong gửi `X-Forwarded-For/Proto/Host/Port/Prefix`. App đang đặt `server.forward-headers-strategy: native` nên Tomcat xử lý `For/Proto/Host/Port`. `X-Forwarded-Prefix` (vd. `/template`) chỉ được áp dụng khi đổi sang `framework` — cần nếu app tự sinh absolute URL (redirect, HATEOAS, Swagger UI).

## 8. Troubleshooting

| Triệu chứng | Nguyên nhân thường gặp |
|---|---|
| `{"message":"no Route matched with those values"}` | Sai prefix path, hoặc config mới chưa được load |
| `502 Bad Gateway` / `An invalid response was received from the upstream server` | App chưa lên, hoặc `url` service sai host (trong compose phải là tên service `app`, không phải `localhost`) |
| `504 Gateway Timeout` | Tăng `read_timeout` của service |
| `429 API rate limit exceeded` | Chạm `rate-limiting` |
| `413 Request size limit exceeded` | Chạm `request-size-limiting` |
| `405` khi `POST /config` | Kong không chạy ở chế độ DB-less |

Log: `docker compose logs -f kong`.
