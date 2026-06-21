package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.ImmutableCopies;
import com.example.crmopenapi.fxiaoke.common.Texts;

import java.util.LinkedHashMap;
import java.util.Map;

public record FxiaokeProductCreateCommand(
        String name,
        String code,
        Map<String, Object> dynamicFields,
        Map<String, Object> details,
        FxiaokeCreateOptions options
) {

    public FxiaokeProductCreateCommand {
        name = Texts.trimToNull(name);
        code = Texts.trimToNull(code);
        dynamicFields = ImmutableCopies.stringObjectMap(dynamicFields);
        details = ImmutableCopies.stringObjectMap(details);
        options = options == null ? FxiaokeCreateOptions.defaults() : options;
    }

    public Map<String, Object> toFields() {
        if (!Texts.hasText(name)) {
            throw new IllegalArgumentException("product name must not be blank");
        }
        if (!Texts.hasText(code)) {
            throw new IllegalArgumentException("product code must not be blank");
        }

        Map<String, Object> fields = new LinkedHashMap<>();
        if (!dynamicFields.isEmpty()) {
            fields.putAll(dynamicFields);
        }
        fields.put("name", name);
        fields.put("code", code);
        return fields;
    }

    public FxiaokeObjectMutation toMutation() {
        return new FxiaokeObjectMutation(toFields(), details);
    }
}
