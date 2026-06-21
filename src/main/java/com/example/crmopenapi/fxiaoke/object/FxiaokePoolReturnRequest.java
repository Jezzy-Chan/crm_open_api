package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.Texts;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record FxiaokePoolReturnRequest(
        FxiaokePoolObjectApiName apiName,
        String objectPoolId,
        List<String> objectIds,
        String backReason,
        String backReasonOther
) {

    public FxiaokePoolReturnRequest {
        Objects.requireNonNull(apiName, "apiName must not be null");
        objectPoolId = Texts.requireText(objectPoolId, "objectPoolId");
        objectIds = FxiaokePoolChooseRequest.safeObjectIds(objectIds);
        backReason = Texts.requireText(backReason, "backReason");
        backReasonOther = Texts.trimToNull(backReasonOther);
        if ("other".equalsIgnoreCase(backReason) && backReasonOther == null) {
            throw new IllegalArgumentException("backReasonOther must not be blank when backReason is other");
        }
    }

    public FxiaokePoolReturnRequest(FxiaokePoolObjectApiName apiName,
                                    String objectPoolId,
                                    Collection<String> objectIds,
                                    String backReason,
                                    String backReasonOther) {
        this(apiName, objectPoolId, objectIds == null ? null : List.copyOf(objectIds), backReason, backReasonOther);
    }

    public Map<String, Object> toPayload() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("objectPoolId", objectPoolId);
        data.put("apiName", apiName.apiName());
        if (backReasonOther != null) {
            data.put("backReason__o", backReasonOther);
        }
        data.put("objectIds", objectIds);
        data.put("backReason", backReason);
        return Map.of("data", data);
    }
}
