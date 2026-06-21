package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.Texts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public record FxiaokeQueryFilter(
        String fieldName,
        FxiaokeQueryOperator operator,
        List<Object> values
) {

    public FxiaokeQueryFilter {
        fieldName = Texts.requireText(fieldName, "fieldName");
        if (operator == null) {
            throw new IllegalArgumentException("operator must not be null");
        }
        values = values == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(values));
    }

    public static FxiaokeQueryFilter eq(String fieldName, Object value) {
        return new FxiaokeQueryFilter(fieldName, FxiaokeQueryOperator.EQ, Collections.singletonList(value));
    }

    public Map<String, Object> toMap() {
        return Map.of(
                "field_name", fieldName,
                "operator", operator.name(),
                "field_values", values);
    }
}
