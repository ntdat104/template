package io.tcbs.template.concurrency;

import io.tcbs.template.constants.LockKey;
import io.tcbs.template.enums.ErrorCode;
import io.tcbs.template.exception.BusinessException;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
@Component
@RequiredArgsConstructor
public class DistributedLockTemplate {

    private final RedissonClient redissonClient;

    @SneakyThrows
    public <T> T execute(String key, long waitTime, long leaseTime, TimeUnit unit, LockCallback<T> action) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            log.warn("[LOCK_INSIDE_TRANSACTION] key={} is acquired inside an active transaction, it will be released before commit", key);
        }

        RLock lock = redissonClient.getLock(LockKey.PREFIX + key);
        if (!tryLock(lock, key, waitTime, leaseTime, unit)) {
            log.warn("[LOCK_TIMEOUT] key={}, waitTime={} {}", key, waitTime, unit);
            throw new BusinessException(ErrorCode.RESOURCE_LOCKED, key);
        }

        log.info("[LOCK_ACQUIRED] key={}", key);
        try {
            return action.doInLock();
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
                log.info("[LOCK_RELEASED] key={}", key);
            } else {
                log.warn("[LOCK_LEASE_EXPIRED] key={} expired before the action finished", key);
            }
        }
    }

    private boolean tryLock(RLock lock, String key, long waitTime, long leaseTime, TimeUnit unit) {
        try {
            return lock.tryLock(waitTime, leaseTime, unit);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.RESOURCE_LOCKED, key);
        }
    }
}
