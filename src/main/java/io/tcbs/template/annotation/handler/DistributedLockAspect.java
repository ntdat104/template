package io.tcbs.template.annotation.handler;

import io.tcbs.template.annotation.DistributedLock;
import io.tcbs.template.concurrency.DistributedLockTemplate;
import io.tcbs.template.constants.AspectOrder;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(AspectOrder.DISTRIBUTED_LOCK)
@RequiredArgsConstructor
public class DistributedLockAspect {

    private final DistributedLockTemplate distributedLockTemplate;
    private final SpelExpressionResolver spelExpressionResolver;

    @Around("@annotation(distributedLock)")
    public Object around(ProceedingJoinPoint joinPoint, DistributedLock distributedLock) {
        String key = distributedLock.resource() + ":" + spelExpressionResolver.resolve(joinPoint, distributedLock.key());
        return distributedLockTemplate.execute(
            key,
            distributedLock.waitTime(),
            distributedLock.leaseTime(),
            distributedLock.unit(),
            joinPoint::proceed
        );
    }
}
