package com.example.crmopenapi.audit;

import com.example.crmopenapi.fxiaoke.common.Texts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 8)
@ConditionalOnProperty(prefix = "api.audit", name = "enabled", havingValue = "true")
public class ApiCallHttpAuditFilter extends OncePerRequestFilter {

    private final ApiCallAuditProperties properties;
    private final ApiCallPayloadFactory payloadFactory;
    private final ApiCallAuditService auditService;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public ApiCallHttpAuditFilter(ApiCallAuditProperties properties,
                                  ApiCallPayloadFactory payloadFactory,
                                  ApiCallAuditService auditService) {
        this.properties = properties;
        this.payloadFactory = payloadFactory;
        this.auditService = auditService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = requestPath(request);
        return properties.getExcludedPaths().stream()
                .anyMatch(pattern -> pathMatcher.match(pattern, path));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        ContentCachingRequestWrapper requestWrapper = new ContentCachingRequestWrapper(request);
        ContentCachingResponseWrapper responseWrapper = new ContentCachingResponseWrapper(response);
        Instant startedAt = Instant.now();
        long startedNanos = System.nanoTime();
        Throwable failure = null;
        try {
            filterChain.doFilter(requestWrapper, responseWrapper);
        } catch (Exception ex) {
            failure = ex;
            throw ex;
        } finally {
            Instant finishedAt = Instant.now();
            record(requestWrapper, responseWrapper, failure, startedAt, finishedAt, elapsedMs(startedNanos));
            responseWrapper.copyBodyToResponse();
        }
    }

    private void record(ContentCachingRequestWrapper request,
                        ContentCachingResponseWrapper response,
                        Throwable failure,
                        Instant startedAt,
                        Instant finishedAt,
                        long elapsedMs) {
        ApiCallAuditContext context = ApiCallAuditContext.current();
        String requestId = firstText(context == null ? null : context.requestId(), request.getHeader("X-Request-Id"));
        String traceId = firstText(context == null ? null : context.traceId(), requestId);
        int status = failure == null ? response.getStatus() : statusOrDefault(response.getStatus(), 500);
        String route = route(request);
        String path = requestPath(request);

        auditService.record(ApiCallAuditRecord.builder()
                .requestId(nonBlankOrGenerated(requestId))
                .traceId(traceId)
                .callDirection(ApiCallDirection.INBOUND)
                .callCategory(ApiCallCategory.HTTP)
                .applicationName(properties.getApplicationName())
                .tenantKey(context == null ? null : context.tenantKey())
                .operatorId(context == null ? null : context.operatorId())
                .sourceIp(context == null ? clientIp(request) : context.sourceIp())
                .sourceSystem(context == null ? sourceSystem(request) : context.sourceSystem())
                .userAgent(context == null ? request.getHeader("User-Agent") : context.userAgent())
                .httpMethod(request.getMethod())
                .requestPath(path)
                .requestRoute(route)
                .requestParamsJson(payloadFactory.jsonValue(parameterMap(request)))
                .targetSystem(properties.getApplicationName())
                .targetEndpoint(path)
                .operationName("http." + request.getMethod() + " " + firstText(route, path))
                .requestHeadersJson(payloadFactory.jsonValue(headers(request)))
                .responseHeadersJson(payloadFactory.jsonValue(headers(response)))
                .requestPayload(properties.isStorePayload()
                        ? payloadFactory.httpPayload(request.getContentAsByteArray(), request.getContentType())
                        : null)
                .responsePayload(properties.isStorePayload()
                        ? payloadFactory.httpPayload(response.getContentAsByteArray(), response.getContentType())
                        : null)
                .statusCode(status)
                .success(status < 400 && failure == null)
                .errorCode(status >= 400 ? String.valueOf(status) : failure == null ? null : failure.getClass().getSimpleName())
                .errorMessage(failure == null ? null : payloadFactory.sanitizeText(failure.getMessage()))
                .startedAt(startedAt)
                .finishedAt(finishedAt)
                .elapsedMs(elapsedMs)
                .expireAt(expireAt(finishedAt))
                .build());
    }

    private Map<String, Object> parameterMap(HttpServletRequest request) {
        Map<String, Object> params = new LinkedHashMap<>();
        request.getParameterMap().forEach((key, values) -> {
            if (values == null || values.length == 0) {
                params.put(key, null);
            } else if (values.length == 1) {
                params.put(key, values[0]);
            } else {
                params.put(key, List.of(values));
            }
        });
        return params;
    }

    private Map<String, Object> headers(HttpServletRequest request) {
        Map<String, Object> headers = new LinkedHashMap<>();
        Collections.list(request.getHeaderNames())
                .forEach(name -> headers.put(name, Collections.list(request.getHeaders(name))));
        return headers;
    }

    private Map<String, Object> headers(HttpServletResponse response) {
        Map<String, Object> headers = new LinkedHashMap<>();
        response.getHeaderNames().forEach(name -> headers.put(name, response.getHeaders(name)));
        return headers;
    }

    private String route(HttpServletRequest request) {
        Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        return pattern == null ? null : String.valueOf(pattern);
    }

    private String requestPath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (Texts.hasText(contextPath) && uri.startsWith(contextPath)) {
            return uri.substring(contextPath.length());
        }
        return uri;
    }

    private String clientIp(HttpServletRequest request) {
        String forwardedFor = firstText(request.getHeader("X-Forwarded-For"));
        if (forwardedFor != null) {
            int comma = forwardedFor.indexOf(',');
            return comma >= 0 ? forwardedFor.substring(0, comma).trim() : forwardedFor;
        }
        return firstText(request.getHeader("X-Real-IP"), request.getRemoteAddr());
    }

    private String sourceSystem(HttpServletRequest request) {
        return firstText(request.getHeader("X-Source-System"), request.getHeader("Origin"));
    }

    private int statusOrDefault(int status, int defaultStatus) {
        return status > 0 ? status : defaultStatus;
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
