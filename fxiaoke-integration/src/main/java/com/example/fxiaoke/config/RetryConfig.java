package com.example.fxiaoke.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.retry.annotation.EnableRetry;

@Configuration
@EnableRetry
public class RetryConfig {
    /*
     * @EnableRetry 会启用 Spring AOP 代理，让 @Retryable 生效。
     * spring-aspects 依赖已在 pom.xml 中引入，避免运行期缺少 AOP 支撑。
     */
}
