package com.example.crmopenapi.gateway;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@ConditionalOnProperty(prefix = "crm.gateway", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ApiAuthInterceptor implements HandlerInterceptor {

    public static final String APP_KEY_ATTRIBUTE = ApiAuthInterceptor.class.getName() + ".APP_KEY";
    public static final String TENANT_ID_ATTRIBUTE = ApiAuthInterceptor.class.getName() + ".TENANT_ID";

    private static final Logger log = LoggerFactory.getLogger(ApiAuthInterceptor.class);

    private final GatewaySecurityProperties properties;
    private final ApiSignatureVerifier signatureVerifier;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public ApiAuthInterceptor(GatewaySecurityProperties properties, ApiSignatureVerifier signatureVerifier) {
        this.properties = properties;
        this.signatureVerifier = signatureVerifier;
    }

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) {
        if (!properties.isEnabled() || isPublicPath(request)) {
            return true;
        }
        OpenApiPartnerCredential credential = signatureVerifier.verify(request);
        request.setAttribute(APP_KEY_ATTRIBUTE, credential.appKey());
        request.setAttribute(TENANT_ID_ATTRIBUTE, credential.tenantId());
        log.debug("openapi auth success appKey={} tenantId={} path={}",
                credential.appKey(), credential.tenantId(), request.getRequestURI());
        return true;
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
