package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.client.FxiaokeApiException;
import com.example.crmopenapi.fxiaoke.client.FxiaokeRequestInterceptor;
import com.example.crmopenapi.fxiaoke.client.FxiaokeResponse;
import com.example.crmopenapi.fxiaoke.common.Texts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class FxiaokeLegacyObjectDescribeClient {

    private static final Logger log = LoggerFactory.getLogger(FxiaokeLegacyObjectDescribeClient.class);

    private static final ParameterizedTypeReference<FxiaokeResponse<Map<String, Object>>> MAP_RESPONSE =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient restClient;

    public FxiaokeLegacyObjectDescribeClient(@Qualifier("fxiaokeAuthRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public FxiaokeObjectDescribe describe(FxiaokeObjectDescribeCredential credential,
                                          String objectApiName,
                                          FxiaokeObjectDescribeOptions options) {
        FxiaokeResponse<Map<String, Object>> response = post(
                FxiaokeObjectApiPaths.OBJECT_DESCRIBE,
                FxiaokeObjectDescribePayloadFactory.legacyDescribe(credential, objectApiName, options));
        FxiaokeObjectDescribe describe = FxiaokeObjectDescribe.from(response.data());
        log.info("fxiaoke legacy object describe success objectApiName={} fieldCount={}",
                describe.apiName(), describe.fields().size());
        return describe;
    }

    public List<FxiaokeObjectSummary> listObjects(FxiaokeObjectDescribeCredential credential, boolean includeNull) {
        FxiaokeResponse<Map<String, Object>> response = post(
                FxiaokeObjectApiPaths.OBJECT_LIST,
                FxiaokeObjectDescribePayloadFactory.legacyList(credential, includeNull));
        Object objects = response.data().get("objects");
        if (!(objects instanceof List<?> list)) {
            return List.of();
        }
        return list.stream()
                .filter(Map.class::isInstance)
                .map(item -> FxiaokeObjectSummary.from((Map<?, ?>) item))
                .toList();
    }

    private FxiaokeResponse<Map<String, Object>> post(String path, Object requestBody) {
        String thirdTraceId = UUID.randomUUID().toString();
        FxiaokeResponse<Map<String, Object>> response = restClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path(path)
                        .queryParam(FxiaokeRequestInterceptor.THIRD_TRACE_ID_PARAM, thirdTraceId)
                        .build())
                .body(requestBody)
                .retrieve()
                .body(MAP_RESPONSE);
        if (response == null) {
            throw new FxiaokeApiException(null, "Fxiaoke API returned empty response", null, thirdTraceId, false);
        }
        if (response.success()) {
            return response;
        }
        String message = Texts.hasText(response.errorMessage())
                ? response.errorMessage()
                : response.errorDescription();
        throw new FxiaokeApiException(response.errorCode(), message, response.traceId(), thirdTraceId, false);
    }
}
