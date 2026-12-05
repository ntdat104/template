package io.tcbs.template.annotation.handler;

import io.tcbs.template.annotation.BumpVersion;
import io.tcbs.template.annotation.VersionCache;
import io.tcbs.template.constants.AspectOrder;
import java.time.Duration;
import java.util.Map;
import java.util.StringJoiner;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Aspect
@Component
@Order(AspectOrder.VERSION_CACHE)
@RequiredArgsConstructor
public class VersionCacheAspect {

    private static final boolean IS_ENABLED_LOGGING = true;

    private static final Duration VERSION_KEY_TTL = Duration.ofDays(3);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final SpelExpressionResolver spelExpressionResolver;

    private final Map<String, ReentrantLock> keyLocks = new ConcurrentHashMap<>();

    @Around("@annotation(versionCache)")
    public Object handleRead(ProceedingJoinPoint joinPoint, VersionCache versionCache) throws Throwable {
        String dataKey;
        JavaType returnType;
        try {
            Object userId = parseSpel(joinPoint, versionCache.userId());
            String entity = versionCache.entity();
            long version = getVersion(buildVersionKey(entity, userId));

            String extraKey = buildExtraKey(joinPoint, versionCache.extraKeys());
            String methodName = versionCache.includeMethodName() ? joinPoint.getSignature().getName() : null;
            dataKey = buildDataKey(entity, userId, methodName, extraKey, version);
            returnType = objectMapper
                .getTypeFactory()
                .constructType(((MethodSignature) joinPoint.getSignature()).getMethod().getGenericReturnType());

            Object cached = readCache(dataKey, returnType);
            if (cached != null) {
                logHit("DATA_HIT", dataKey);
                return cached;
            }
        } catch (Exception ex) {
            logFallback(ex);
            return joinPoint.proceed();
        }

        logMiss(dataKey);

        ReentrantLock lock = keyLocks.computeIfAbsent(dataKey, k -> new ReentrantLock());
        lock.lock();
        try {
            Object retryCached = readCacheQuietly(dataKey, returnType);
            if (retryCached != null) {
                logHit("SINGLE_FLIGHT_RECOVERY", dataKey);
                return retryCached;
            }

            log.info("[SINGLE_FLIGHT] Only one thread fetching DB for: {}", dataKey);

            Object result = joinPoint.proceed();

            if (result != null) {
                writeCache(dataKey, result, Duration.of(versionCache.ttl(), versionCache.unit().toChronoUnit()));
            }
            return result;
        } finally {
            lock.unlock();
            keyLocks.remove(dataKey, lock);
        }
    }

    @AfterReturning("@annotation(bumpVersion)")
    public void handleWrite(JoinPoint joinPoint, BumpVersion bumpVersion) {
        String versionKey;
        try {
            versionKey = buildVersionKey(bumpVersion.entity(), parseSpel(joinPoint, bumpVersion.userId()));
        } catch (Exception ex) {
            logFallback(ex);
            return;
        }

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        bumpVersion(versionKey);
                    }
                }
            );
        } else {
            bumpVersion(versionKey);
        }
    }

    private void bumpVersion(String versionKey) {
        try {
            Long newVersion = redisTemplate.opsForValue().increment(versionKey);
            redisTemplate.expire(versionKey, VERSION_KEY_TTL);
            log.info("[CACHE_BUMP] key={}, version={}", versionKey, newVersion);
        } catch (Exception ex) {
            logFallback(ex);
        }
    }

    private long getVersion(String versionKey) {
        String version = redisTemplate.opsForValue().get(versionKey);
        return version == null ? 0L : Long.parseLong(version);
    }

    private Object readCache(String dataKey, JavaType returnType) {
        String cached = redisTemplate.opsForValue().get(dataKey);
        return cached == null ? null : objectMapper.readValue(cached, returnType);
    }

    private Object readCacheQuietly(String dataKey, JavaType returnType) {
        try {
            return readCache(dataKey, returnType);
        } catch (Exception ex) {
            logFallback(ex);
            return null;
        }
    }

    private void writeCache(String dataKey, Object value, Duration ttl) {
        try {
            redisTemplate.opsForValue().set(dataKey, objectMapper.writeValueAsString(value), ttl);
        } catch (Exception ex) {
            logFallback(ex);
        }
    }

    private String buildVersionKey(String entity, Object userId) {
        return "version:" + entity + ":" + userId;
    }

    private String buildDataKey(String entity, Object userId, String methodName, String extraKey, long version) {
        if (methodName != null) {
            return String.format("%s:data:%s:%s:%s:v%d", entity, userId, methodName, extraKey, version);
        }
        return String.format("%s:data:%s:%s:v%d", entity, userId, extraKey, version);
    }

    private String buildExtraKey(JoinPoint joinPoint, String[] expressions) {
        if (expressions == null || expressions.length == 0) return "default";
        StringJoiner joiner = new StringJoiner("_");
        for (String expr : expressions) {
            Object value = parseSpel(joinPoint, expr);
            joiner.add(value != null ? value.toString() : "null");
        }
        return joiner.toString();
    }

    private Object parseSpel(JoinPoint joinPoint, String expression) {
        if (expression == null || expression.isEmpty()) return "default";
        return spelExpressionResolver.resolve(joinPoint, expression);
    }

    private void logHit(String type, String key) {
        if (IS_ENABLED_LOGGING) log.info("[CACHE_{}] key={}", type, key);
    }

    private void logMiss(String key) {
        if (IS_ENABLED_LOGGING) log.info("[CACHE_MISS] key={}", key);
    }

    private void logFallback(Exception ex) {
        log.error("[CACHE_FALLBACK] Error occurred → fallback to DB", ex);
    }
}
