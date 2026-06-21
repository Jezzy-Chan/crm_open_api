package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.ImmutableCopies;

import java.util.Map;

public record FxiaokeMapObject(
        String dataId,
        Map<String, Object> fields,
        Map<String, Object> details
) implements FxiaokeDynamicObject {

    public FxiaokeMapObject {
        fields = ImmutableCopies.stringObjectMap(fields);
        details = ImmutableCopies.stringObjectMap(details);
    }

    public static FxiaokeMapObject of(Map<String, Object> fields) {
        return new FxiaokeMapObject(null, fields, Map.of());
    }
}
