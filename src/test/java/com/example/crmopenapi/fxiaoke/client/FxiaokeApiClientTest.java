package com.example.crmopenapi.fxiaoke.client;

import com.example.crmopenapi.fxiaoke.common.TraceIdProvider;
import com.example.crmopenapi.fxiaoke.token.FxiaokeTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FxiaokeApiClientTest {

    private static final ParameterizedTypeReference<FxiaokeResponse<Map<String, Object>>> MAP_RESPONSE =
            new ParameterizedTypeReference<>() {
            };

    @Test
    void postReturnsSuccessfulResponse() {
        FxiaokeHttpExecutor executor = mock(FxiaokeHttpExecutor.class);
        FxiaokeTokenService tokenService = mock(FxiaokeTokenService.class);
        TraceIdProvider traceIdProvider = mock(TraceIdProvider.class);
        FxiaokeApiClient client = new FxiaokeApiClient(executor, tokenService, traceIdProvider);
        FxiaokeResponse<Map<String, Object>> response = success(Map.of("id", "1"));

        when(traceIdProvider.currentTraceId()).thenReturn("trace-1");
        when(executor.post(eq("/path"), eq(Map.of("name", "a")), eq(MAP_RESPONSE), eq("trace-1"), any()))
                .thenReturn(response);

        assertThat(client.post("/path", Map.of("name", "a"), MAP_RESPONSE)).isSameAs(response);
    }

    @Test
    void postForDataRejectsEmptyData() {
        FxiaokeHttpExecutor executor = mock(FxiaokeHttpExecutor.class);
        FxiaokeTokenService tokenService = mock(FxiaokeTokenService.class);
        TraceIdProvider traceIdProvider = mock(TraceIdProvider.class);
        FxiaokeApiClient client = new FxiaokeApiClient(executor, tokenService, traceIdProvider);

        when(traceIdProvider.currentTraceId()).thenReturn("trace-1");
        when(executor.post(eq("/path"), any(), eq(MAP_RESPONSE), eq("trace-1"), any()))
                .thenReturn(success(null));

        assertThatThrownBy(() -> client.postForData("/path", Map.of(), MAP_RESPONSE))
                .isInstanceOf(FxiaokeApiException.class)
                .hasMessageContaining("empty data");
    }

    @Test
    void tokenExpiredResponseRefreshesAndReplaysOnceWithSameThirdTraceId() {
        FxiaokeHttpExecutor executor = mock(FxiaokeHttpExecutor.class);
        FxiaokeTokenService tokenService = mock(FxiaokeTokenService.class);
        TraceIdProvider traceIdProvider = mock(TraceIdProvider.class);
        FxiaokeApiClient client = new FxiaokeApiClient(executor, tokenService, traceIdProvider);

        when(traceIdProvider.currentTraceId()).thenReturn("trace-1");
        when(executor.post(eq("/path"), any(), eq(MAP_RESPONSE), eq("trace-1"), any()))
                .thenReturn(new FxiaokeResponse<>("trace-1", 40001, null, "token expired", null, null, "req-1"))
                .thenReturn(success(Map.of("ok", true)));

        assertThat(client.postForData("/path", Map.of(), MAP_RESPONSE)).containsEntry("ok", true);
        verify(tokenService).forceRefresh("trace-1");
        verify(executor, times(2)).post(eq("/path"), any(), eq(MAP_RESPONSE), eq("trace-1"), any());
    }

    @Test
    void businessErrorThrowsApiException() {
        FxiaokeHttpExecutor executor = mock(FxiaokeHttpExecutor.class);
        FxiaokeTokenService tokenService = mock(FxiaokeTokenService.class);
        TraceIdProvider traceIdProvider = mock(TraceIdProvider.class);
        FxiaokeApiClient client = new FxiaokeApiClient(executor, tokenService, traceIdProvider);

        when(traceIdProvider.currentTraceId()).thenReturn("trace-1");
        when(executor.post(eq("/path"), any(), eq(MAP_RESPONSE), eq("trace-1"), any()))
                .thenReturn(new FxiaokeResponse<>("trace-1", 1001, "bad", null, null, null, "req-1"));

        assertThatThrownBy(() -> client.post("/path", Map.of(), MAP_RESPONSE))
                .isInstanceOf(FxiaokeApiException.class)
                .hasMessageContaining("errorCode=1001");
    }

    @Test
    void blankPathIsRejectedBeforeOutboundCall() {
        FxiaokeApiClient client = new FxiaokeApiClient(
                mock(FxiaokeHttpExecutor.class),
                mock(FxiaokeTokenService.class),
                traceIdProvider("trace-1"));

        assertThatThrownBy(() -> client.post(" ", Map.of(), MAP_RESPONSE))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("path");
    }

    private TraceIdProvider traceIdProvider(String traceId) {
        TraceIdProvider provider = mock(TraceIdProvider.class);
        when(provider.currentTraceId()).thenReturn(traceId);
        return provider;
    }

    private FxiaokeResponse<Map<String, Object>> success(Map<String, Object> data) {
        return new FxiaokeResponse<>("trace-1", 0, null, null, "data-1", data, "req-1");
    }
}
