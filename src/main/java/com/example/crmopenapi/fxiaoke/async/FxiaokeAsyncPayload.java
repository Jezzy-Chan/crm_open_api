package com.example.crmopenapi.fxiaoke.async;

import com.example.crmopenapi.fxiaoke.common.ImmutableCopies;
import com.example.crmopenapi.fxiaoke.common.Texts;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record FxiaokeAsyncPayload(Map<String, Object> values) {

    private static final String DETAILS = "details";
    private static final String DATA_ID = "dataId";
    private static final String OBJECT_API_NAME = "objectApiName";
    private static final String OBJECT_FAMILY = "objectFamily";

    public FxiaokeAsyncPayload {
        values = ImmutableCopies.stringObjectMap(values);
    }

    public static FxiaokeAsyncPayload from(Map<String, Object> values) {
        return new FxiaokeAsyncPayload(values);
    }

    public String requiredString(String key) {
        Object value = values.get(key);
        String text = Texts.trimToNull(value == null ? null : String.valueOf(value));
        if (text == null) {
            throw new IllegalArgumentException("Missing required payload field: " + key);
        }
        return text;
    }

    public String optionalString(String primaryKey, String fallbackKey) {
        Object value = values.containsKey(primaryKey) ? values.get(primaryKey) : values.get(fallbackKey);
        return Texts.trimToEmpty(value == null ? null : String.valueOf(value));
    }

    public String requiredDataId(String preferredDataId) {
        String normalizedPreferredDataId = Texts.trimToNull(preferredDataId);
        if (normalizedPreferredDataId != null) {
            return normalizedPreferredDataId;
        }
        return requiredString(DATA_ID);
    }

    public Map<String, Object> objectFields() {
        Map<String, Object> fields = new LinkedHashMap<>(values);
        fields.remove(DETAILS);
        fields.remove(DATA_ID);
        fields.remove(OBJECT_API_NAME);
        fields.remove(OBJECT_FAMILY);
        return Collections.unmodifiableMap(fields);
    }

    public Map<String, Object> details() {
        Object details = values.get(DETAILS);
        if (details instanceof Map<?, ?> detailMap) {
            return ImmutableCopies.stringObjectMap(detailMap);
        }
        return Map.of();
    }
}
