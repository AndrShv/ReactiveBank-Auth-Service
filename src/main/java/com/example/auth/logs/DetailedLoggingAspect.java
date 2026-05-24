package com.example.auth.logs;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collection;
import java.util.Map;

@Slf4j
@Aspect
@Component
public class DetailedLoggingAspect {

    private static final ThreadLocal<Integer> DEPTH =
            ThreadLocal.withInitial(() -> 0);

    @Pointcut("""
        execution(public * com.example.auth.service..*(..))
        || execution(public * com.example.auth.controller..*(..))
        || execution(public * com.example.auth.rest..*(..))
    """)
    public void applicationLayer() {}

    @Around("applicationLayer()")
    public Object logExecution(ProceedingJoinPoint joinPoint)
            throws Throwable {

        int depth = DEPTH.get();
        DEPTH.set(depth + 1);

        String indent = "  ".repeat(depth);

        String className =
                joinPoint.getTarget().getClass().getSimpleName();

        String methodName =
                joinPoint.getSignature().getName();

        long start = System.currentTimeMillis();

        log.info(
                "{}→ {}.{}()",
                indent,
                className,
                methodName
        );

        if (log.isDebugEnabled()) {
            logArguments(joinPoint, indent);
        }

        try {
            Object result = joinPoint.proceed();

            long executionTime =
                    System.currentTimeMillis() - start;

            log.info(
                    "{}← {}.{}() [{} ms]",
                    indent,
                    className,
                    methodName,
                    executionTime
            );

            if (log.isDebugEnabled()) {
                log.debug(
                        "{}Result: {}",
                        indent,
                        sanitize(result)
                );
            }

            return result;

        } catch (Exception e) {

            long executionTime =
                    System.currentTimeMillis() - start;

            log.error(
                    "{}✗ {}.{}() failed after {} ms: {}",
                    indent,
                    className,
                    methodName,
                    executionTime,
                    e.getMessage()
            );

            throw e;

        } finally {
            DEPTH.set(depth);
        }
    }

    private void logArguments(
            ProceedingJoinPoint joinPoint,
            String indent
    ) {
        MethodSignature signature =
                (MethodSignature) joinPoint.getSignature();

        String[] paramNames =
                signature.getParameterNames();

        Object[] args = joinPoint.getArgs();

        for (int i = 0; i < args.length; i++) {

            String name =
                    paramNames != null
                            ? paramNames[i]
                            : "arg" + i;

            log.debug(
                    "{}arg {} = {}",
                    indent,
                    name,
                    sanitize(args[i])
            );
        }
    }

    private Object sanitize(Object obj) {

        if (obj == null) {
            return null;
        }

        String value =
                obj.toString().toLowerCase();

        if (value.contains("password")
                || value.contains("token")
                || value.contains("secret")) {
            return "[PROTECTED]";
        }

        if (obj instanceof Collection<?> collection) {
            return "Collection(size=" + collection.size() + ")";
        }

        if (obj instanceof Map<?, ?> map) {
            return "Map(size=" + map.size() + ")";
        }

        if (obj instanceof MultipartFile file) {
            return "MultipartFile(" +
                    file.getOriginalFilename() +
                    ")";
        }

        return obj;
    }
}