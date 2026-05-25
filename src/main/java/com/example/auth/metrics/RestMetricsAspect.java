package com.example.auth.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Aspect
@Component
@RequiredArgsConstructor
public class RestMetricsAspect {

    private final MeterRegistry meterRegistry;

    @Around("execution(public * com.example.auth.rest..*(..))")
    public Object recordRestMetrics(ProceedingJoinPoint joinPoint) throws Throwable {
        Timer.Sample sample = Timer.start(meterRegistry);
        String controller = joinPoint.getTarget().getClass().getSimpleName();
        String method = ((MethodSignature) joinPoint.getSignature()).getMethod().getName();
        String status = "unknown";
        String outcome = "success";

        try {
            Object result = joinPoint.proceed();
            status = statusFrom(result);
            return result;
        } catch (Throwable ex) {
            status = "exception";
            outcome = "error";
            throw ex;
        } finally {
            Counter.builder("auth.rest.requests.total")
                    .description("Total REST controller requests")
                    .tag("controller", controller)
                    .tag("method", method)
                    .tag("status", status)
                    .tag("outcome", outcome)
                    .register(meterRegistry)
                    .increment();

            sample.stop(Timer.builder("auth.rest.duration")
                    .description("REST controller execution time")
                    .tag("controller", controller)
                    .tag("method", method)
                    .tag("status", status)
                    .tag("outcome", outcome)
                    .register(meterRegistry));
        }
    }

    private String statusFrom(Object result) {
        if (result instanceof ResponseEntity<?> response) {
            return String.valueOf(response.getStatusCode().value());
        }
        return "unknown";
    }
}
