package com.example.crmopenapi.gateway;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@ConditionalOnProperty(prefix = "crm.gateway", name = "enabled", havingValue = "true", matchIfMissing = true)
public class OpenApiWebMvcConfigurer implements WebMvcConfigurer {

    private final GatewaySecurityProperties properties;
    private final RateLimitInterceptor rateLimitInterceptor;
    private final ApiAuthInterceptor apiAuthInterceptor;

    public OpenApiWebMvcConfigurer(GatewaySecurityProperties properties,
                                   RateLimitInterceptor rateLimitInterceptor,
                                   ApiAuthInterceptor apiAuthInterceptor) {
        this.properties = properties;
        this.rateLimitInterceptor = rateLimitInterceptor;
        this.apiAuthInterceptor = apiAuthInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        /*
         * 执行顺序：
         * 1. MdcTraceFilter 最先进入，生成/注入 X-Trace-Id 与 MDC。
         * 2. RateLimitInterceptor 先于鉴权执行，用 anonymous 桶保护缺失 AppKey 的恶意流量。
         * 3. ApiAuthInterceptor 做 HMAC-SHA256、防篡改、防重放校验。
         */
        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(properties.getPublicPaths())
                .order(0);
        registry.addInterceptor(apiAuthInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(properties.getPublicPaths())
                .order(1);
    }
}
