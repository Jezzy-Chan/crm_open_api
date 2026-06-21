package com.example.crmopenapi.fxiaoke.common;

import io.micrometer.tracing.Tracer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TraceIdProviderTest {

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void currentTraceIdReturnsExistingMdcValue() {
        TraceIdProvider provider = new TraceIdProvider(emptyTracerProvider());
        MDC.put("traceId", "trace-from-mdc");

        assertThat(provider.currentTraceId()).isEqualTo("trace-from-mdc");
    }

    @Test
    void currentTraceIdGeneratesAndStoresMdcValueWhenAbsent() {
        TraceIdProvider provider = new TraceIdProvider(emptyTracerProvider());

        String traceId = provider.currentTraceId();

        assertThat(traceId).isNotBlank();
        assertThat(MDC.get("traceId")).isEqualTo(traceId);
    }

    @SuppressWarnings("unchecked")
    private ObjectProvider<Tracer> emptyTracerProvider() {
        ObjectProvider<Tracer> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(null);
        return provider;
    }
}
