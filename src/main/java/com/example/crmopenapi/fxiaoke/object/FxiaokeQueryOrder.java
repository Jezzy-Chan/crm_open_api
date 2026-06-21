package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.Texts;

import java.util.Map;

public record FxiaokeQueryOrder(
        String fieldName,
        boolean isAsc
) {

    public FxiaokeQueryOrder {
        fieldName = Texts.requireText(fieldName, "fieldName");
    }

    public Map<String, Object> toMap() {
        return Map.of(
                "field_name", fieldName,
                "isAsc", isAsc);
    }
}
