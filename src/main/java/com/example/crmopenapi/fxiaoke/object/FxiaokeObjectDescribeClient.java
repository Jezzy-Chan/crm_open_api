package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.client.FxiaokeApiClient;
import com.example.crmopenapi.fxiaoke.client.FxiaokeResponse;
import com.example.crmopenapi.fxiaoke.common.ImmutableCopies;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
public class FxiaokeObjectDescribeClient {

    private static final Logger log = LoggerFactory.getLogger(FxiaokeObjectDescribeClient.class);

    private static final ParameterizedTypeReference<FxiaokeResponse<Map<String, Object>>> MAP_RESPONSE =
            new ParameterizedTypeReference<>() {
            };

    private final FxiaokeApiClient apiClient;

    public FxiaokeObjectDescribeClient(FxiaokeApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public FxiaokeObjectDescribe describe(FxiaokeObjectRef objectRef) {
        return describe(objectRef, FxiaokeObjectDescribeOptions.defaults());
    }

    public FxiaokeObjectDescribe describe(FxiaokeObjectRef objectRef, FxiaokeObjectDescribeOptions options) {
        Objects.requireNonNull(objectRef, "objectRef must not be null");
        Map<String, Object> data = apiClient.postForData(
                FxiaokeObjectApiPaths.OBJECT_DESCRIBE,
                FxiaokeObjectDescribePayloadFactory.describe(objectRef.apiName(), options),
                MAP_RESPONSE);
        FxiaokeObjectDescribe describe = FxiaokeObjectDescribe.from(data);
        log.info("fxiaoke object describe success objectApiName={} fieldCount={}",
                describe.apiName(), describe.fields().size());
        return describe;
    }

    public List<FxiaokeObjectSummary> listObjects(boolean includeNull) {
        Map<String, Object> data = apiClient.postForData(
                FxiaokeObjectApiPaths.OBJECT_LIST,
                FxiaokeObjectDescribePayloadFactory.list(includeNull),
                MAP_RESPONSE);
        Object objects = data.get("objects");
        if (!(objects instanceof List<?> list)) {
            return List.of();
        }
        return list.stream()
                .filter(Map.class::isInstance)
                .map(item -> FxiaokeObjectSummary.from(ImmutableCopies.stringObjectMap((Map<?, ?>) item)))
                .toList();
    }
}
