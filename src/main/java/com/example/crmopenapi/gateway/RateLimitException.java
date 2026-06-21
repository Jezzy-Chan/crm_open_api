package com.example.crmopenapi.gateway;

import org.springframework.http.HttpStatus;

public class RateLimitException extends OpenApiGatewayException {

    private final long retryAfterSeconds;

    public RateLimitException(long retryAfterMillis) {
        super(HttpStatus.TOO_MANY_REQUESTS, "Too Many Requests");
        long safeMillis = Math.max(1, retryAfterMillis);
        this.retryAfterSeconds = Math.max(1, (safeMillis + 999) / 1000);
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
