package com.example.crmopenapi.gateway;

import java.time.Instant;

public record ApiErrorResponse(
        int code,
        String msg,
        String traceId,
        String path,
        Instant timestamp) {
}
