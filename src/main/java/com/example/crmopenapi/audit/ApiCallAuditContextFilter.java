package com.example.crmopenapi.audit;

import com.example.crmopenapi.fxiaoke.common.Texts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 5)
@ConditionalOnProperty(prefix = "api.audit", name = "enabled", havingValue = "true")
public class ApiCallAuditContextFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String requestId = firstText(request.getHeader("X-Request-Id"), request.getHeader("X-Correlation-Id"));
        if (requestId == null) {
            requestId = UUID.randomUUID().toString();
        }
        String traceId = firstText(request.getHeader("X-B3-TraceId"), request.getHeader("traceId"), requestId);
        ApiCallAuditContext context = new ApiCallAuditContext(
                requestId,
                traceId,
                clientIp(request),
                firstText(request.getHeader("X-Source-System"), request.getHeader("Origin")),
                request.getHeader("User-Agent"),
                firstText(request.getHeader("X-Tenant-Key"), request.getHeader("X-Corp-Id")),
                firstText(request.getHeader("X-Operator-Id"), request.getHeader("X-Open-User-Id")));

        response.setHeader("X-Request-Id", requestId);
        String previousTraceId = MDC.get("traceId");
        MDC.put("traceId", traceId);
        try (ApiCallAuditContext.Scope ignored = ApiCallAuditContext.use(context)) {
            filterChain.doFilter(request, response);
        } finally {
            if (previousTraceId == null) {
                MDC.remove("traceId");
            } else {
                MDC.put("traceId", previousTraceId);
            }
        }
    }

    private String clientIp(HttpServletRequest request) {
        String forwardedFor = firstText(request.getHeader("X-Forwarded-For"));
        if (forwardedFor != null) {
            int comma = forwardedFor.indexOf(',');
            return comma >= 0 ? forwardedFor.substring(0, comma).trim() : forwardedFor;
        }
        return firstText(request.getHeader("X-Real-IP"), request.getRemoteAddr());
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
