package com.example.crmopenapi.gateway;

import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    @Test
    void gatewayErrorResponseAlwaysContainsTraceIdAndHeader() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/orders");
        request.setAttribute(MdcTraceFilter.TRACE_ID_ATTRIBUTE, "trace-123");

        ResponseEntity<ApiErrorResponse> response = handler.handleGatewayException(
                new InvalidSignatureException(),
                request);

        assertThat(response.getStatusCode().value()).isEqualTo(401);
        assertThat(response.getHeaders().getFirst(MdcTraceFilter.TRACE_ID_HEADER)).isEqualTo("trace-123");
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().traceId()).isEqualTo("trace-123");
        assertThat(response.getBody().msg()).isEqualTo("Invalid Signature");
    }

    @Test
    void rateLimitResponseAddsRetryAfter() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/orders");
        MDC.put(MdcTraceFilter.TRACE_ID_MDC_KEY, "trace-rate");
        try {
            ResponseEntity<ApiErrorResponse> response = handler.handleGatewayException(
                    new RateLimitException(1500),
                    request);

            assertThat(response.getStatusCode().value()).isEqualTo(429);
            assertThat(response.getHeaders().getFirst("Retry-After")).isEqualTo("2");
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().traceId()).isEqualTo("trace-rate");
        } finally {
            MDC.clear();
        }
    }
}
