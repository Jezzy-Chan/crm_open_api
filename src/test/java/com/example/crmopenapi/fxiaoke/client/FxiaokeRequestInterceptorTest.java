package com.example.crmopenapi.fxiaoke.client;

import com.example.crmopenapi.fxiaoke.common.TraceIdProvider;
import com.example.crmopenapi.fxiaoke.token.FxiaokeTokenService;
import com.example.crmopenapi.fxiaoke.token.TokenCacheEntry;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;

import java.io.IOException;
import java.net.URI;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FxiaokeRequestInterceptorTest {

    @Test
    void interceptAddsAuthHeadersAndThirdTraceIdForPost() throws IOException {
        FxiaokeTokenService tokenService = mock(FxiaokeTokenService.class);
        TraceIdProvider traceIdProvider = mock(TraceIdProvider.class);
        FxiaokeRequestInterceptor interceptor = new FxiaokeRequestInterceptor(tokenService, traceIdProvider);

        when(traceIdProvider.currentTraceId()).thenReturn("trace-1");
        when(tokenService.getToken("trace-1")).thenReturn(token());
        MockClientHttpRequest request = new MockClientHttpRequest(HttpMethod.POST, URI.create("https://example.test/api"));

        ClientHttpResponse response = interceptor.intercept(request, new byte[0], (outbound, body) -> {
            assertThat(outbound.getHeaders().getFirst(FxiaokeRequestInterceptor.TRACE_ID_HEADER)).isEqualTo("trace-1");
            assertThat(outbound.getHeaders().getFirst(FxiaokeRequestInterceptor.FS_EA_HEADER)).isEqualTo("ea");
            assertThat(outbound.getHeaders().getFirst(FxiaokeRequestInterceptor.FS_USER_ID_HEADER)).isEqualTo("fs-user");
            assertThat(outbound.getHeaders().getFirst(FxiaokeRequestInterceptor.THIRD_TRACE_ID_HEADER)).isNotBlank();
            assertThat(outbound.getHeaders().getFirst("Authorization")).isEqualTo("Bearer access-token");
            assertThat(outbound.getURI().getQuery()).contains("thirdTraceId=");
            return new MockClientHttpResponse(new byte[0], 200);
        });

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        verify(tokenService).getToken("trace-1");
    }

    @Test
    void interceptKeepsExistingThirdTraceIdQueryParam() throws IOException {
        FxiaokeTokenService tokenService = mock(FxiaokeTokenService.class);
        TraceIdProvider traceIdProvider = mock(TraceIdProvider.class);
        FxiaokeRequestInterceptor interceptor = new FxiaokeRequestInterceptor(tokenService, traceIdProvider);

        when(tokenService.getToken("trace-1")).thenReturn(token());
        MockClientHttpRequest request = new MockClientHttpRequest(
                HttpMethod.POST,
                URI.create("https://example.test/api?thirdTraceId=existing"));
        request.getHeaders().set(FxiaokeRequestInterceptor.TRACE_ID_HEADER, "trace-1");
        request.getHeaders().set(FxiaokeRequestInterceptor.THIRD_TRACE_ID_HEADER, "existing");

        interceptor.intercept(request, new byte[0], (outbound, body) -> {
            assertThat(outbound.getURI().toString()).endsWith("?thirdTraceId=existing");
            return new MockClientHttpResponse(new byte[0], 200);
        });
    }

    private TokenCacheEntry token() {
        return new TokenCacheEntry("access-token", "app", "ea", "open-user", "fs-user", Instant.now().plusSeconds(600));
    }
}
