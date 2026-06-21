package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.Texts;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record FxiaokePoolRemoveRequest(
        FxiaokePoolObjectApiName apiName,
        String objectPoolId,
        List<String> objectIds,
        String owner,
        boolean keepOwner
) {

    public FxiaokePoolRemoveRequest {
        Objects.requireNonNull(apiName, "apiName must not be null");
        objectPoolId = Texts.requireText(objectPoolId, "objectPoolId");
        objectIds = FxiaokePoolChooseRequest.safeObjectIds(objectIds);
        owner = Texts.trimToNull(owner);
        if (!keepOwner && owner == null) {
            throw new IllegalArgumentException("owner must not be blank when keepOwner is false");
        }
    }

    public FxiaokePoolRemoveRequest(FxiaokePoolObjectApiName apiName,
                                    String objectPoolId,
                                    Collection<String> objectIds,
                                    String owner,
                                    boolean keepOwner) {
        this(apiName, objectPoolId, objectIds == null ? null : List.copyOf(objectIds), owner, keepOwner);
    }

    public Map<String, Object> toPayload() {
        Map<String, Object> data = new LinkedHashMap<>();
        if (owner != null) {
            data.put("owner", owner);
        }
        data.put("objectPoolId", objectPoolId);
        data.put("apiName", apiName.apiName());
        data.put("isKeepOwner", keepOwner);
        data.put("objectIDs", objectIds);
        return Map.of("data", data);
    }
}
