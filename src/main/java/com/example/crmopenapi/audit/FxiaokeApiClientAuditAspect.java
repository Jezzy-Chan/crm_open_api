package com.example.crmopenapi.audit;

import com.example.crmopenapi.fxiaoke.client.FxiaokeApiException;
import com.example.crmopenapi.fxiaoke.client.FxiaokeHttpStatusException;
import com.example.crmopenapi.fxiaoke.client.FxiaokeResponse;
import com.example.crmopenapi.fxiaoke.common.Texts;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;

@Aspect
@Component
@Order(Ordered.LOWEST_PRECEDENCE - 50)
public class FxiaokeApiClientAuditAspect {

    private static final String TARGET_SYSTEM = "fxiaoke";

    private final ApiCallAuditProperties properties;
    private final ApiCallPayloadFactory payloadFactory;
    private final ApiCallAuditService auditService;

    public FxiaokeApiClientAuditAspect(ApiCallAuditProperties properties,
                                       ApiCallPayloadFactory payloadFactory,
                                       ApiCallAuditService auditService) {
        this.properties = properties;
        this.payloadFactory = payloadFactory;
        this.auditService = auditService;
    }

    @Around("execution(public * com.example.crmopenapi.fxiaoke.client.FxiaokeApiClient.post*(String, Object, ..))")
    public Object auditFxiaokeApiCall(ProceedingJoinPoint joinPoint) throws Throwable {
        Object[] args = joinPoint.getArgs();
        String path = args.length > 0 && args[0] instanceof String value ? value : null;
        Object requestBody = args.length > 1 ? args[1] : null;
        Instant startedAt = Instant.now();
        long startedNanos = System.nanoTime();
        try {
            Object result = joinPoint.proceed();
            Instant finishedAt = Instant.now();
            saveSuccess(path, requestBody, result, startedAt, finishedAt, elapsedMs(startedNanos));
            return result;
        } catch (Throwable ex) {
            Instant finishedAt = Instant.now();
            saveFailure(path, requestBody, ex, startedAt, finishedAt, elapsedMs(startedNanos));
            throw ex;
        }
    }

    private void saveSuccess(String path,
                             Object requestBody,
                             Object result,
                             Instant startedAt,
                             Instant finishedAt,
                             long elapsedMs) {
        FxiaokeResponse<?> response = result instanceof FxiaokeResponse<?> fxiaokeResponse
                ? fxiaokeResponse
                : null;
        ApiCallAuditContext context = ApiCallAuditContext.current();
        String traceId = firstText(response == null ? null : response.traceId(), contextTraceId(context));
        String requestId = firstText(response == null ? null : response.requestId(), contextRequestId(context), traceId);

        auditService.record(baseRecord(path, requestBody, startedAt, finishedAt, elapsedMs, context)
                .requestId(nonBlankOrGenerated(requestId))
                .traceId(traceId)
                .responsePayload(properties.isStorePayload() ? payloadFactory.jsonPayload(result) : null)
                .statusCode(200)
                .success(true)
                .expireAt(expireAt(finishedAt))
                .build());
    }

    private void saveFailure(String path,
                             Object requestBody,
                             Throwable ex,
                             Instant startedAt,
                             Instant finishedAt,
                             long elapsedMs) {
        ApiCallAuditContext context = ApiCallAuditContext.current();
        String traceId = firstText(exceptionTraceId(ex), contextTraceId(context));
        String requestId = firstText(contextRequestId(context), traceId);
        ApiCallAuditRecord.Payload responsePayload = null;
        if (ex instanceof FxiaokeHttpStatusException httpStatusException && properties.isStorePayload()) {
            responsePayload = payloadFactory.jsonPayload(Map.of(
                    "responseBody", Texts.trimToEmpty(httpStatusException.getResponseBody())));
        }

        auditService.record(baseRecord(path, requestBody, startedAt, finishedAt, elapsedMs, context)
                .requestId(nonBlankOrGenerated(requestId))
                .traceId(traceId)
                .responsePayload(responsePayload)
                .statusCode(exceptionStatusCode(ex))
                .success(false)
                .errorCode(exceptionErrorCode(ex))
                .errorMessage(payloadFactory.sanitizeText(exceptionMessage(ex)))
                .expireAt(expireAt(finishedAt))
                .build());
    }

    private ApiCallAuditRecord.Builder baseRecord(String path,
                                                  Object requestBody,
                                                  Instant startedAt,
                                                  Instant finishedAt,
                                                  long elapsedMs,
                                                  ApiCallAuditContext context) {
        return ApiCallAuditRecord.builder()
                .callDirection(ApiCallDirection.OUTBOUND)
                .callCategory(ApiCallCategory.OPENAPI)
                .applicationName(properties.getApplicationName())
                .tenantKey(context == null ? null : context.tenantKey())
                .operatorId(context == null ? null : context.operatorId())
                .sourceIp(context == null ? null : context.sourceIp())
                .sourceSystem(context == null ? null : context.sourceSystem())
                .userAgent(context == null ? null : context.userAgent())
                .httpMethod("POST")
                .requestPath(path)
                .targetSystem(TARGET_SYSTEM)
                .targetEndpoint(path)
                .operationName(operationName(path))
                .objectApiName(extractObjectApiName(requestBody))
                .requestPayload(properties.isStorePayload() ? payloadFactory.jsonPayload(requestBody) : null)
                .startedAt(startedAt)
                .finishedAt(finishedAt)
                .elapsedMs(elapsedMs);
    }

    private String operationName(String path) {
        String safePath = Texts.trimToNull(path);
        return safePath == null ? "fxiaoke.openapi" : "fxiaoke.openapi.POST " + safePath;
    }

    private String extractObjectApiName(Object value) {
        Object candidate = findObjectApiName(value);
        return candidate == null ? null : Texts.trimToNull(String.valueOf(candidate));
    }

    @SuppressWarnings("unchecked")
    private Object findObjectApiName(Object value) {
        if (value instanceof Map<?, ?> map) {
            for (String key : new String[]{"dataObjectApiName", "apiName", "objectApiName"}) {
                if (map.containsKey(key)) {
                    return map.get(key);
                }
            }
            for (Object item : map.values()) {
                Object candidate = findObjectApiName(item);
                if (candidate != null) {
                    return candidate;
                }
            }
        }
        if (value instanceof Collection<?> collection) {
            for (Object item : collection) {
                Object candidate = findObjectApiName(item);
                if (candidate != null) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private long elapsedMs(long startedNanos) {
        return Math.max(0, Duration.ofNanos(System.nanoTime() - startedNanos).toMillis());
    }

    private Instant expireAt(Instant finishedAt) {
        Duration retention = properties.getRetention();
        if (retention == null || retention.isZero() || retention.isNegative()) {
            return null;
        }
        return finishedAt.plus(retention);
    }

    private String exceptionTraceId(Throwable ex) {
        if (ex instanceof FxiaokeApiException apiException) {
            return apiException.getTraceId();
        }
        if (ex instanceof FxiaokeHttpStatusException httpStatusException) {
            return httpStatusException.getTraceId();
        }
        return null;
    }

    private Integer exceptionStatusCode(Throwable ex) {
        if (ex instanceof FxiaokeHttpStatusException httpStatusException) {
            return httpStatusException.getStatusCode();
        }
        return null;
    }

    private String exceptionErrorCode(Throwable ex) {
        if (ex instanceof FxiaokeApiException apiException && apiException.getErrorCode() != null) {
            return String.valueOf(apiException.getErrorCode());
        }
        if (ex instanceof FxiaokeHttpStatusException httpStatusException) {
            return String.valueOf(httpStatusException.getStatusCode());
        }
        return ex.getClass().getSimpleName();
    }

    private String exceptionMessage(Throwable ex) {
        if (ex instanceof FxiaokeApiException apiException) {
            return apiException.getErrorMessage();
        }
        return ex.getMessage();
    }

    private String contextRequestId(ApiCallAuditContext context) {
        return context == null ? null : context.requestId();
    }

    private String contextTraceId(ApiCallAuditContext context) {
        return context == null ? null : context.traceId();
    }

    private String nonBlankOrGenerated(String value) {
        String text = Texts.trimToNull(value);
        return text == null ? UUID.randomUUID().toString() : text;
    }

    private String firstText(String... values) {
        for (String value : values) {
            String text = Texts.trimToNull(value);
            if (text != null) {
                return text;
            }
        }
        return null;
    }
}
