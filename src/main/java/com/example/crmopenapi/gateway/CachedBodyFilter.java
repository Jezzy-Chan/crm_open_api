package com.example.crmopenapi.gateway;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.io.IOException;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
@ConditionalOnProperty(prefix = "crm.gateway", name = "enabled", havingValue = "true", matchIfMissing = true)
public class CachedBodyFilter extends OncePerRequestFilter {

    private final GatewaySecurityProperties properties;
    private final HandlerExceptionResolver exceptionResolver;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public CachedBodyFilter(GatewaySecurityProperties properties,
                            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) {
        this.properties = properties;
        this.exceptionResolver = exceptionResolver;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        applySecurityHeaders(response);
        if (isPublicPath(request)) {
            filterChain.doFilter(request, response);
            return;
        }
        if (request.getContentLengthLong() > properties.getMaxBodyBytes()) {
            exceptionResolver.resolveException(request, response, null, new RequestBodyTooLargeException());
            return;
        }
        try {
            filterChain.doFilter(CachedBodyHttpServletRequest.wrap(request, properties.getMaxBodyBytes()), response);
        } catch (CachedBodyHttpServletRequest.RequestBodyTooLargeIOException ex) {
            exceptionResolver.resolveException(request, response, null, new RequestBodyTooLargeException());
        }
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

    private void applySecurityHeaders(HttpServletResponse response) {
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("Referrer-Policy", "no-referrer");
        response.setHeader("Cache-Control", "no-store");
    }
}
