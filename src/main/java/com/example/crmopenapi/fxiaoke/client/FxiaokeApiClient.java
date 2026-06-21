package com.example.crmopenapi.fxiaoke.client;

import com.example.crmopenapi.fxiaoke.common.TraceIdProvider;
import com.example.crmopenapi.fxiaoke.common.Texts;
import com.example.crmopenapi.fxiaoke.token.FxiaokeTokenService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.UUID;

@Component
public class FxiaokeApiClient {

    private static final Logger log = LoggerFactory.getLogger(FxiaokeApiClient.class);

    private final FxiaokeHttpExecutor httpExecutor;
    private final FxiaokeTokenService tokenService;
    private final TraceIdProvider traceIdProvider;

    public FxiaokeApiClient(FxiaokeHttpExecutor httpExecutor,
                            FxiaokeTokenService tokenService,
                            TraceIdProvider traceIdProvider) {
        this.httpExecutor = httpExecutor;
        this.tokenService = tokenService;
        this.traceIdProvider = traceIdProvider;
    }

    public <T> T postForData(String path,
                             Object requestBody,
                             ParameterizedTypeReference<FxiaokeResponse<T>> responseType) {
        String traceId = traceIdProvider.currentTraceId();
        /*
         * thirdTraceId represents one logical mutation request, not one network send.
         * Generate it before resilience retries so network retry and token-expiry replay
         * reuse the same idempotency key.
         */
        String thirdTraceId = UUID.randomUUID().toString();
        log.info("fxiaoke idempotency thirdTraceId generated traceId={} thirdTraceId={} path={}",
                traceId, thirdTraceId, path);

        FxiaokeResponse<T> response = post(path, requestBody, responseType, traceId, thirdTraceId);
        if (response.data() == null) {
            throw new FxiaokeApiException(
                    response.errorCode(),
                    "Fxiaoke API returned empty data",
                    traceId,
                    thirdTraceId,
                    false);
        }
        return response.data();
    }

    public <T> FxiaokeResponse<T> post(String path,
                                       Object requestBody,
                                       ParameterizedTypeReference<FxiaokeResponse<T>> responseType) {
        String traceId = traceIdProvider.currentTraceId();
        String thirdTraceId = UUID.randomUUID().toString();
        log.info("fxiaoke idempotency thirdTraceId generated traceId={} thirdTraceId={} path={}",
                traceId, thirdTraceId, path);
        return post(path, requestBody, responseType, traceId, thirdTraceId);
    }

    private <T> FxiaokeResponse<T> post(String path,
                                        Object requestBody,
                                        ParameterizedTypeReference<FxiaokeResponse<T>> responseType,
                                        String traceId,
                                        String thirdTraceId) {
        if (!Texts.hasText(path)) {
            throw new IllegalArgumentException("path must not be blank");
        }
        Objects.requireNonNull(responseType, "responseType must not be null");
        FxiaokeResponse<T> response = httpExecutor.post(path, requestBody, responseType, traceId, thirdTraceId);
        if (response.success()) {
            return response;
        }

        if (response.tokenExpired()) {
            log.warn("fxiaoke token expired response received traceId={} thirdTraceId={} errorCode={} message={}",
                    traceId, thirdTraceId, response.errorCode(), response.errorMessage());
            tokenService.forceRefresh(traceId);
            FxiaokeResponse<T> replayResponse = httpExecutor.post(path, requestBody, responseType, traceId, thirdTraceId);
            if (replayResponse.success()) {
                return replayResponse;
            }
            throw toApiException(replayResponse, traceId, thirdTraceId);
        }

        throw toApiException(response, traceId, thirdTraceId);
    }

    private FxiaokeApiException toApiException(FxiaokeResponse<?> response, String traceId, String thirdTraceId) {
        String message = response.errorMessage() != null ? response.errorMessage() : response.errorDescription();
        if (!Texts.hasText(message)) {
            message = "Fxiaoke API business error";
        }
        log.warn("fxiaoke business error traceId={} thirdTraceId={} errorCode={} message={} requestId={}",
                traceId, thirdTraceId, response.errorCode(), message, response.requestId());
        return new FxiaokeApiException(
                response.errorCode(),
                message,
                traceId,
                thirdTraceId,
                false);
    }
}
