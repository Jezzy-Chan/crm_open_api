package com.example.crmopenapi.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

import java.lang.reflect.Method;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RateLimitInterceptorTest {

    @Test
    void appliesMethodAnnotationAndRejectsWhenRedisWindowIsFull() throws Exception {
        GatewaySecurityProperties properties = new GatewaySecurityProperties();
        RedisSlidingWindowRateLimiter limiter = mock(RedisSlidingWindowRateLimiter.class);
        RateLimitInterceptor interceptor = new RateLimitInterceptor(properties, limiter);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/orders");
        request.addHeader("X-App-Key", "app-a");
        HandlerMethod handlerMethod = handlerMethod("limited");

        when(limiter.tryAcquire("app-a", "/api/orders", 2, Duration.ofMillis(1000)))
                .thenReturn(new RedisSlidingWindowRateLimiter.RateLimitDecision(false, 2, 350));

        assertThatThrownBy(() -> interceptor.preHandle(request, new MockHttpServletResponse(), handlerMethod))
                .isInstanceOf(RateLimitException.class)
                .extracting("retryAfterSeconds")
                .isEqualTo(1L);
    }

    @Test
    void allowsAnonymousBucketSoMissingAppKeyIsStillProtectedBeforeAuth() throws Exception {
        GatewaySecurityProperties properties = new GatewaySecurityProperties();
        RedisSlidingWindowRateLimiter limiter = mock(RedisSlidingWindowRateLimiter.class);
        RateLimitInterceptor interceptor = new RateLimitInterceptor(properties, limiter);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/orders");
        HandlerMethod handlerMethod = handlerMethod("unlimited");

        when(limiter.tryAcquire("anonymous", "/api/orders", 50, Duration.ofSeconds(1)))
                .thenReturn(new RedisSlidingWindowRateLimiter.RateLimitDecision(true, 1, 0));

        assertThat(interceptor.preHandle(request, new MockHttpServletResponse(), handlerMethod)).isTrue();
        verify(limiter).tryAcquire("anonymous", "/api/orders", 50, Duration.ofSeconds(1));
    }

    private HandlerMethod handlerMethod(String name) throws NoSuchMethodException {
        Method method = DemoController.class.getDeclaredMethod(name);
        return new HandlerMethod(new DemoController(), method);
    }

    private static final class DemoController {

        @OpenApiRateLimit(permits = 2, windowMillis = 1000)
        void limited() {
        }

        void unlimited() {
        }
    }
}
