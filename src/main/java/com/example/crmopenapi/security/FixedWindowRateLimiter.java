package com.example.crmopenapi.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

final class FixedWindowRateLimiter {

    private final Clock clock;
    private final Cache<String, WindowCounter> counters;

    FixedWindowRateLimiter() {
        this(Clock.systemUTC());
    }

    FixedWindowRateLimiter(Clock clock) {
        this.clock = clock;
        this.counters = Caffeine.newBuilder()
                .maximumSize(100_000)
                .expireAfterAccess(10, TimeUnit.MINUTES)
                .build();
    }

    boolean tryAcquire(String key, int limit, Duration window) {
        if (limit <= 0) {
            throw new IllegalArgumentException("limit must be positive");
        }
        if (window == null || window.isZero() || window.isNegative()) {
            throw new IllegalArgumentException("window must be positive");
        }

        WindowCounter counter = counters.get(key, ignored -> new WindowCounter(clock.millis()));
        synchronized (counter) {
            long now = clock.millis();
            if (now - counter.windowStartedAtMillis >= window.toMillis()) {
                counter.windowStartedAtMillis = now;
                counter.count = 0;
            }
            if (counter.count >= limit) {
                return false;
            }
            counter.count++;
            return true;
        }
    }

    private static final class WindowCounter {
        private long windowStartedAtMillis;
        private int count;

        private WindowCounter(long windowStartedAtMillis) {
            this.windowStartedAtMillis = windowStartedAtMillis;
        }
    }
}
