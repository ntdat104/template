package io.tcbs.template.concurrency;

import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RSemaphore;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DistributedSemaphoreTemplate {

    private final RedissonClient redissonClient;

    public <T> T execute(String semaphoreKey, int maxPermits, SemaphoreCallback<T> action) {
        RSemaphore semaphore = redissonClient.getSemaphore(semaphoreKey);

        semaphore.trySetPermits(maxPermits);

        boolean acquired = false;
        try {
            semaphore.acquire();
            acquired = true;
            return action.doInSemaphore();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Thread bị ngắt khi đang chờ Semaphore cho key: {}", semaphoreKey, e);
            throw new RuntimeException("Thread interrupted during semaphore waiting", e);
        } catch (Exception e) {
            log.error("Lỗi xảy ra trong Callback của Semaphore key: {}", semaphoreKey, e);
            throw new RuntimeException("Execution error inside semaphore callback", e);
        } finally {
            if (acquired) {
                semaphore.release();
            }
        }
    }

    public <T> T execute(
        String semaphoreKey,
        int maxPermits,
        long timeout,
        TimeUnit unit,
        SemaphoreCallback<T> action,
        SemaphoreCallback<T> fallback
    ) {
        RSemaphore semaphore = redissonClient.getSemaphore(semaphoreKey);

        semaphore.trySetPermits(maxPermits);

        boolean acquired = false;
        try {
            acquired = semaphore.tryAcquire(timeout, unit);
            if (acquired) {
                return action.doInSemaphore();
            } else {
                log.warn("Lấy Distributed Semaphore thất bại cho key: {}. Chuyển sang Fallback", semaphoreKey);
                return fallback.doInSemaphore();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Thread bị ngắt khi chờ Semaphore cho key: {}", semaphoreKey, e);
            throw new RuntimeException("Thread interrupted during semaphore waiting", e);
        } catch (Exception e) {
            log.error("Lỗi xảy ra trong Callback của Semaphore key: {}", semaphoreKey, e);
            throw new RuntimeException("Execution error inside semaphore callback", e);
        } finally {
            if (acquired) {
                semaphore.release();
            }
        }
    }
}
