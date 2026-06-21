package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.Texts;

import java.util.LinkedHashMap;
import java.util.Map;

public record FxiaokeOwnerChange(
        String objectDataId,
        String ownerId
) {

    public FxiaokeOwnerChange {
        objectDataId = Texts.requireText(objectDataId, "objectDataId");
        ownerId = Texts.requireText(ownerId, "ownerId");
    }

    public Map<String, Object> toMap() {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("objectDataId", objectDataId);
        row.put("ownerId", ownerId);
        return row;
    }
}
