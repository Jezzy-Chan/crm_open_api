package com.example.crmopenapi.gateway;

import com.example.crmopenapi.fxiaoke.common.Texts;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import java.time.Duration;

@Component
@ConditionalOnProperty(prefix = "crm.gateway", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final String ANONYMOUS_APP_KEY = "anonymous";

    private final GatewaySecurityProperties properties;
    private final RedisSlidingWindowRateLimiter rateLimiter;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public RateLimitInterceptor(GatewaySecurityProperties properties, RedisSlidingWindowRateLimiter rateLimiter) {
        this.properties = properties;
        this.rateLimiter = rateLimiter;
    }

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) {
        if (!properties.isEnabled() || !properties.getRateLimit().isEnabled() || isPublicPath(request)) {
            return true;
        }

        OpenApiRateLimit annotation = rateLimitAnnotation(handler);
        int permits = annotation != null && annotation.permits() > 0
                ? annotation.permits()
                : properties.getRateLimit().getDefaultPermits();
        Duration window = annotation != null && annotation.windowMillis() > 0
                ? Duration.ofMillis(annotation.windowMillis())
                : properties.getRateLimit().getWindow();
        String routeKey = routeKey(request, annotation);
        String appKey = appKey(request);

        RedisSlidingWindowRateLimiter.RateLimitDecision decision =
                rateLimiter.tryAcquire(appKey, routeKey, permits, window);
        if (!decision.allowed()) {
            throw new RateLimitException(decision.retryAfterMillis());
        }
        request.setAttribute("openApiRateLimit.current", decision.current());
        request.setAttribute("openApiRateLimit.limit", permits);
        return true;
    }

    private OpenApiRateLimit rateLimitAnnotation(Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return null;
        }
        OpenApiRateLimit methodAnnotation = AnnotatedElementUtils.findMergedAnnotation(
                handlerMethod.getMethod(), OpenApiRateLimit.class);
        if (methodAnnotation != null) {
            return methodAnnotation;
        }
        return AnnotatedElementUtils.findMergedAnnotation(handlerMethod.getBeanType(), OpenApiRateLimit.class);
    }

    private String routeKey(HttpServletRequest request, OpenApiRateLimit annotation) {
        if (annotation != null && Texts.hasText(annotation.key())) {
            return annotation.key();
        }
        Object bestPattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        String route = bestPattern instanceof String text && Texts.hasText(text) ? text : requestPath(request);
        return properties.getRateLimit().isIncludeHttpMethod()
                ? request.getMethod() + " " + route
                : route;
    }

    private String appKey(HttpServletRequest request) {
        String appKey = Texts.trimToNull(request.getHeader(properties.getSecurity().getAppKeyHeader()));
        return appKey == null ? ANONYMOUS_APP_KEY : appKey;
    }

    private boolean isPublicPath(HttpServletRequest request) {
        String path = requestPath(request);
        return properties.getPublicPaths().stream().anyMatch(pattern -> pathMatcher.match(pattern, path));
    }

    private String requestPath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        return contextPath != null && !contextPath.isBlank() && uri.startsWith(contextPath)
                ? uri.substring(contextPath.length())
                : uri;
    }
}
