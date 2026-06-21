package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.ImmutableCopies;

import java.util.List;
import java.util.Map;

public record FxiaokeObjectMutation(
        Map<String, Object> fields,
        Map<String, Object> details
) {

    public FxiaokeObjectMutation {
        fields = ImmutableCopies.stringObjectMap(fields);
        details = ImmutableCopies.stringObjectMap(details);
    }

    public static FxiaokeObjectMutation of(Map<String, Object> fields) {
        return new FxiaokeObjectMutation(fields, Map.of());
    }

    public static FxiaokeObjectMutation of(Map<String, Object> fields, Map<String, Object> details) {
        return new FxiaokeObjectMutation(fields, details);
    }

    public static Object detailRows(List<Map<String, Object>> rows) {
        return rows == null ? List.of() : rows.stream().map(ImmutableCopies::stringObjectMap).toList();
    }
}
