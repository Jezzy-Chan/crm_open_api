package com.example.crmopenapi.fxiaoke.client;

import com.example.crmopenapi.fxiaoke.common.Texts;
import com.example.crmopenapi.fxiaoke.config.FxiaokeResilienceConfig;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.util.StopWatch;
import org.springframework.util.StreamUtils;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

@Component
public class FxiaokeHttpExecutor {

    private static final Logger log = LoggerFactory.getLogger(FxiaokeHttpExecutor.class);
    private static final int MAX_ERROR_BODY_LOG_LENGTH = 2_048;

    private final RestClient restClient;

    public FxiaokeHttpExecutor(@Qualifier("fxiaokeRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    @Retry(name = FxiaokeResilienceConfig.FXIAOKE_API)
    @RateLimiter(name = FxiaokeResilienceConfig.FXIAOKE_API)
    public <T> FxiaokeResponse<T> post(String path,
                                       Object requestBody,
                                       ParameterizedTypeReference<FxiaokeResponse<T>> responseType,
                                       String traceId,
                                       String thirdTraceId) {
        if (!Texts.hasText(path)) {
            throw new IllegalArgumentException("path must not be blank");
        }
        if (!Texts.hasText(traceId)) {
            throw new IllegalArgumentException("traceId must not be blank");
        }
        if (!Texts.hasText(thirdTraceId)) {
            throw new IllegalArgumentException("thirdTraceId must not be blank");
        }
        StopWatch stopWatch = new StopWatch();
        stopWatch.start();
        log.info("fxiaoke outbound request begin traceId={} thirdTraceId={} method=POST path={}",
                traceId, thirdTraceId, path);

        try {
            FxiaokeResponse<T> response = restClient.post()
                    .uri(uriBuilder -> uriBuilder
                            .path(path)
                            .queryParam(FxiaokeRequestInterceptor.THIRD_TRACE_ID_PARAM, thirdTraceId)
                            .build())
                    .header(FxiaokeRequestInterceptor.TRACE_ID_HEADER, traceId)
                    .header(FxiaokeRequestInterceptor.THIRD_TRACE_ID_HEADER, thirdTraceId)
                    .body(requestBody)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (request, clientResponse) -> {
                        HttpStatusCode statusCode = clientResponse.getStatusCode();
                        String responseBody = StreamUtils.copyToString(
                                clientResponse.getBody(),
                                StandardCharsets.UTF_8);
                        boolean retryable = statusCode.value() == 429 || statusCode.is5xxServerError();
                        log.warn("fxiaoke outbound http status error traceId={} thirdTraceId={} path={} status={} retryable={} body={}",
                                traceId, thirdTraceId, path, statusCode.value(), retryable, truncate(responseBody));
                        throw new FxiaokeHttpStatusException(
                                statusCode.value(),
                                responseBody,
                                traceId,
                                thirdTraceId,
                                retryable);
                    })
                    .body(responseType);

            FxiaokeResponse<T> checkedResponse = Objects.requireNonNull(
                    response,
                    "Fxiaoke API returned empty response body");
            stopWatch.stop();
            log.info("fxiaoke outbound request end traceId={} thirdTraceId={} path={} elapsedMs={} errorCode={} requestId={}",
                    traceId,
                    thirdTraceId,
                    path,
                    stopWatch.getTotalTimeMillis(),
                    checkedResponse.errorCode(),
                    checkedResponse.requestId());
            return checkedResponse;
        } catch (RuntimeException ex) {
            if (stopWatch.isRunning()) {
                stopWatch.stop();
            }
            log.warn("fxiaoke outbound request failed traceId={} thirdTraceId={} path={} elapsedMs={} cause={}",
                    traceId, thirdTraceId, path, stopWatch.getTotalTimeMillis(), ex.toString());
            throw ex;
        }
    }

    private String truncate(String value) {
        if (value == null || value.length() <= MAX_ERROR_BODY_LOG_LENGTH) {
            return value;
        }
        return value.substring(0, MAX_ERROR_BODY_LOG_LENGTH) + "...";
    }
}
