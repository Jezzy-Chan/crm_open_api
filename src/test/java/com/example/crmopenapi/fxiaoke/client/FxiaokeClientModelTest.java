package com.example.crmopenapi.fxiaoke.client;

import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class FxiaokeClientModelTest {

    @Test
    void responseSuccessAndTokenExpiredHelpersWork() {
        assertThat(new FxiaokeResponse<>("t", null, null, null, null, Map.of(), null).success()).isTrue();
        assertThat(new FxiaokeResponse<>("t", 0, null, null, null, Map.of(), null).success()).isTrue();
        assertThat(new FxiaokeResponse<>("t", 1001, null, null, null, Map.of(), null).success()).isFalse();
        assertThat(new FxiaokeResponse<>("t", 40001, null, null, null, Map.of(), null).tokenExpired()).isTrue();
    }

    @Test
    void exceptionAccessorsExposeContext() {
        FxiaokeApiException apiException = new FxiaokeApiException(1, "bad", "trace", "third", true);
        FxiaokeHttpStatusException statusException =
                new FxiaokeHttpStatusException(500, "body", "trace", "third", true);

        assertThat(apiException.getErrorCode()).isEqualTo(1);
        assertThat(apiException.getErrorMessage()).isEqualTo("bad");
        assertThat(apiException.getTraceId()).isEqualTo("trace");
        assertThat(apiException.getThirdTraceId()).isEqualTo("third");
        assertThat(apiException.isSystemFailure()).isTrue();
        assertThat(statusException.getStatusCode()).isEqualTo(500);
        assertThat(statusException.getResponseBody()).isEqualTo("body");
        assertThat(statusException.isRetryable()).isTrue();
    }

    @Test
    void executorRejectsBlankParametersBeforeRestClientFluentCall() {
        FxiaokeHttpExecutor executor = new FxiaokeHttpExecutor(mock(RestClient.class));
        ParameterizedTypeReference<FxiaokeResponse<Map<String, Object>>> responseType =
                new ParameterizedTypeReference<>() {
                };

        assertThatThrownBy(() -> executor.post(" ", Map.of(), responseType, "trace", "third"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("path");
        assertThatThrownBy(() -> executor.post("/path", Map.of(), responseType, " ", "third"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("traceId");
        assertThatThrownBy(() -> executor.post("/path", Map.of(), responseType, "trace", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("thirdTraceId");
    }
}
