package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.Texts;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record FxiaokePoolChooseRequest(
        FxiaokePoolObjectApiName apiName,
        List<String> objectIds
) {

    public FxiaokePoolChooseRequest {
        Objects.requireNonNull(apiName, "apiName must not be null");
        objectIds = safeObjectIds(objectIds);
    }

    public FxiaokePoolChooseRequest(FxiaokePoolObjectApiName apiName, Collection<String> objectIds) {
        this(apiName, objectIds == null ? null : List.copyOf(objectIds));
    }

    public Map<String, Object> toPayload() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("apiName", apiName.apiName());
        data.put("objectIds", objectIds);
        return Map.of("data", data);
    }

    static List<String> safeObjectIds(Collection<String> objectIds) {
        if (objectIds == null || objectIds.isEmpty()) {
            throw new IllegalArgumentException("objectIds must not be empty");
        }
        return objectIds.stream()
                .map(objectId -> Texts.requireText(objectId, "objectId"))
                .toList();
    }
}
