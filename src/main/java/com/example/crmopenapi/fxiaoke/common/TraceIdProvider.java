package com.example.crmopenapi.fxiaoke.common;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class TraceIdProvider {

    private final ObjectProvider<Tracer> tracerProvider;

    public TraceIdProvider(ObjectProvider<Tracer> tracerProvider) {
        this.tracerProvider = tracerProvider;
    }

    public String currentTraceId() {
        String mdcTraceId = MDC.get("traceId");
        if (Texts.hasText(mdcTraceId)) {
            return mdcTraceId;
        }

        Tracer tracer = tracerProvider.getIfAvailable();
        Span currentSpan = tracer == null ? null : tracer.currentSpan();
        if (currentSpan != null && currentSpan.context() != null) {
            String spanTraceId = currentSpan.context().traceId();
            if (Texts.hasText(spanTraceId)) {
                MDC.put("traceId", spanTraceId);
                return spanTraceId;
            }
        }

        String generatedTraceId = UUID.randomUUID().toString().replace("-", "");
        MDC.put("traceId", generatedTraceId);
        return generatedTraceId;
    }
}
