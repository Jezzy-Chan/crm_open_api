package com.example.crmopenapi.logging;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(200)
public class OperationLoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(OperationLoggingAspect.class);

    @Pointcut("within(com.example.crmopenapi..*)"
            + " && !within(com.example.crmopenapi.logging..*)"
            + " && !within(com.example.crmopenapi.security..*)"
            + " && !within(com.example.crmopenapi..config..*)")
    void applicationCode() {
    }

    @Pointcut("@within(org.springframework.web.bind.annotation.RestController)"
            + " || @within(org.springframework.stereotype.Controller)")
    void inboundEndpoint() {
    }

    @Pointcut("@within(org.springframework.stereotype.Repository)"
            + " || this(org.springframework.data.repository.Repository)")
    void databaseGateway() {
    }

    @Pointcut("@within(org.springframework.stereotype.Service)"
            + " || @within(org.springframework.stereotype.Component)")
    void springComponent() {
    }

    @Pointcut("execution(public * *(..))")
    void publicOperation() {
    }

    @Around("applicationCode() && publicOperation() && (inboundEndpoint() || databaseGateway() || springComponent())")
    public Object logOperation(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.nanoTime();
        String component = componentName(joinPoint);
        String method = joinPoint.getSignature().getName();
        String category = category(joinPoint, component);
        log.info("event=operation.begin category={} component={} method={}", category, component, method);
        try {
            Object result = joinPoint.proceed();
            log.info(
                    "event=operation.end category={} component={} method={} elapsedMs={} result={}",
                    category,
                    component,
                    method,
                    elapsedMillis(start),
                    OperationResultSummary.summarize(result));
            return result;
        } catch (Throwable ex) {
            log.warn(
                    "event=operation.error category={} component={} method={} elapsedMs={} errorType={} errorMessage={}",
                    category,
                    component,
                    method,
                    elapsedMillis(start),
                    ex.getClass().getSimpleName(),
                    OperationLogSanitizer.sanitize(ex.getMessage()));
            throw ex;
        }
    }

    private String componentName(ProceedingJoinPoint joinPoint) {
        Object target = joinPoint.getTarget();
        return target == null
                ? joinPoint.getSignature().getDeclaringType().getSimpleName()
                : target.getClass().getSimpleName();
    }

    private String category(ProceedingJoinPoint joinPoint, String component) {
        Class<?> declaringType = joinPoint.getSignature().getDeclaringType();
        if (hasAnnotation(declaringType, "org.springframework.web.bind.annotation.RestController")
                || hasAnnotation(declaringType, "org.springframework.stereotype.Controller")) {
            return "inbound";
        }
        if (hasAnnotation(declaringType, "org.springframework.stereotype.Repository")
                || implementsRepository(declaringType)) {
            return "database";
        }
        if (component.endsWith("Client")
                || component.endsWith("Gateway")
                || component.endsWith("HttpExecutor")
                || component.endsWith("RequestInterceptor")) {
            return "external";
        }
        if (component.endsWith("Publisher") || component.endsWith("Listener")) {
            return "messaging";
        }
        return "service";
    }

    private boolean hasAnnotation(Class<?> type, String annotationClassName) {
        for (java.lang.annotation.Annotation annotation : type.getAnnotations()) {
            if (annotation.annotationType().getName().equals(annotationClassName)) {
                return true;
            }
        }
        return false;
    }

    private boolean implementsRepository(Class<?> type) {
        for (Class<?> contract : type.getInterfaces()) {
            if (contract.getName().equals("org.springframework.data.repository.Repository")
                    || implementsRepository(contract)) {
                return true;
            }
        }
        Class<?> parent = type.getSuperclass();
        return parent != null && implementsRepository(parent);
    }

    private long elapsedMillis(long startNanos) {
        return java.time.Duration.ofNanos(System.nanoTime() - startNanos).toMillis();
    }
}
