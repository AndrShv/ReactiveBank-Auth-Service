package com.example.auth.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

@Aspect
@Component
@RequiredArgsConstructor
public class ServiceMetricsAspect {

    private final MeterRegistry meterRegistry;

    @Around("execution(public * com.example.auth.services..*(..))")
    public Object recordServiceMetrics(ProceedingJoinPoint joinPoint) throws Throwable {
        Timer.Sample sample = Timer.start(meterRegistry);
        String service = joinPoint.getTarget().getClass().getSimpleName();
        String method = ((MethodSignature) joinPoint.getSignature()).getMethod().getName();
        String outcome = "success";

        try {
            return joinPoint.proceed();
        } catch (Throwable ex) {
            outcome = "error";
            throw ex;
        } finally {
            Counter.builder("auth.service.calls.total")
                    .description("Total service method calls")
                    .tag("service", service)
                    .tag("method", method)
                    .tag("outcome", outcome)
                    .register(meterRegistry)
                    .increment();

            sample.stop(Timer.builder("auth.service.duration")
                    .description("Service method execution time")
                    .tag("service", service)
                    .tag("method", method)
                    .tag("outcome", outcome)
                    .register(meterRegistry));
        }
    }
}
