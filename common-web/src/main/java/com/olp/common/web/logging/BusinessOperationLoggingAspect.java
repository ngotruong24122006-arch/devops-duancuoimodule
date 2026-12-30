package com.olp.common.web.logging;

import com.olp.common.web.correlation.CorrelationId;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

import java.util.UUID;

@Aspect
@Slf4j
@Order(Ordered.HIGHEST_PRECEDENCE)
public class BusinessOperationLoggingAspect {

    @Around("@within(org.springframework.stereotype.Service) && execution(public * *(..))")
    public Object logBusinessOperation(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.nanoTime();
        String traceId = CorrelationId.current();
        boolean generatedTraceId = traceId == null;
        if (generatedTraceId) {
            traceId = UUID.randomUUID().toString();
            CorrelationId.set(traceId);
        }
        String operation = joinPoint.getTarget().getClass().getSimpleName()
                + "." + joinPoint.getSignature().getName();
        try {
            Object result = joinPoint.proceed();
            log.info("Nghiệp vụ hoàn tất: operation={}, durationMs={}, traceId={}", operation,
                    (System.nanoTime() - start) / 1_000_000, traceId);
            return result;
        } catch (Throwable e) {
            log.warn("Nghiệp vụ thất bại: operation={}, durationMs={}, errorType={}, traceId={}", operation,
                    (System.nanoTime() - start) / 1_000_000, e.getClass().getSimpleName(), traceId);
            throw e;
        } finally {
            if (generatedTraceId) {
                CorrelationId.clear();
            }
        }
    }
}
