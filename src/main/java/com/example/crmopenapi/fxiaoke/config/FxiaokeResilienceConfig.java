package com.example.crmopenapi.fxiaoke.config;

import com.example.crmopenapi.fxiaoke.client.FxiaokeHttpStatusException;
import io.github.resilience4j.common.ratelimiter.configuration.RateLimiterConfigCustomizer;
import io.github.resilience4j.common.retry.configuration.RetryConfigCustomizer;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import io.github.resilience4j.retry.RetryRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.ResourceAccessException;

import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.time.Duration;

@Configuration
public class FxiaokeResilienceConfig {

    public static final String FXIAOKE_API = "fxiaokeApi";

    private static final Logger log = LoggerFactory.getLogger(FxiaokeResilienceConfig.class);

    @Bean
    RateLimiterConfigCustomizer fxiaokeRateLimiterCustomizer() {
        return RateLimiterConfigCustomizer.of(FXIAOKE_API, builder -> builder
                .limitForPeriod(50)
                .limitRefreshPeriod(Duration.ofSeconds(1))
                // Fail fast when no permit is available so caller threads are not blocked at peak.
                .timeoutDuration(Duration.ZERO));
    }

    @Bean
    RetryConfigCustomizer fxiaokeRetryCustomizer() {
        return RetryConfigCustomizer.of(FXIAOKE_API, builder -> builder
                .maxAttempts(3)
                /*
                 * Retry only transient transport failures: connect/read timeout, refused connection,
                 * HTTP 429, and 5xx. Business errorCode responses are parsed outside this layer and
                 * are not retried here, which prevents write APIs from amplifying deterministic failures.
                 */
                .retryOnException(throwable -> throwable instanceof Throwable
                        && shouldRetry((Throwable) throwable))
                .intervalFunction(IntervalFunction.ofExponentialBackoff(Duration.ofMillis(200), 2.0)));
    }

    private static boolean shouldRetry(Throwable throwable) {
        if (throwable == null) {
            return false;
        }
        if (throwable instanceof FxiaokeHttpStatusException statusException) {
            return statusException.isRetryable();
        }
        if (throwable instanceof ResourceAccessException
                || throwable instanceof SocketTimeoutException
                || throwable instanceof ConnectException) {
            return true;
        }
        Throwable cause = throwable.getCause();
        return cause != null && cause != throwable && shouldRetry(cause);
    }

    @Bean
    ApplicationRunner fxiaokeResilienceEventLogger(RetryRegistry retryRegistry,
                                                   RateLimiterRegistry rateLimiterRegistry) {
        return args -> {
            retryRegistry.retry(FXIAOKE_API).getEventPublisher()
                    .onRetry(event -> log.warn(
                            "fxiaoke retry triggered traceId={} name={} attempt={} lastThrowable={}",
                            MDC.get("traceId"),
                            event.getName(),
                            event.getNumberOfRetryAttempts(),
                            event.getLastThrowable() == null ? null : event.getLastThrowable().toString()));

            rateLimiterRegistry.rateLimiter(FXIAOKE_API).getEventPublisher()
                    .onFailure(event -> log.warn(
                            "fxiaoke rate limiter rejected traceId={} name={} eventType={}",
                            MDC.get("traceId"),
                            event.getRateLimiterName(),
                            event.getEventType()));
        };
    }
}
