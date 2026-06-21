package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.ImmutableCopies;
import com.example.crmopenapi.fxiaoke.common.Texts;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record FxiaokeObjectDescribe(
        String apiName,
        String displayName,
        Map<String, FxiaokeObjectFieldDescribe> fields,
        Map<String, Object> raw
) {

    public FxiaokeObjectDescribe {
        apiName = Texts.requireText(apiName, "object apiName");
        displayName = Texts.trimToDefault(displayName, apiName);
        fields = fields == null ? Map.of() : Map.copyOf(fields);
        raw = ImmutableCopies.stringObjectMap(raw);
    }

    public static FxiaokeObjectDescribe from(Map<String, Object> data) {
        Map<String, Object> rawData = ImmutableCopies.stringObjectMap(data);
        Map<String, Object> describe = describeMap(rawData);
        String apiName = requireFirstText(describe, "api_name", "apiName", "describeApiName");
        String displayName = firstText(describe, "display_name", "displayName", "describeDisplayName", "label", "name");
        Map<String, FxiaokeObjectFieldDescribe> fields = parseFields(describe.get("fields"));
        return new FxiaokeObjectDescribe(apiName, displayName, fields, rawData);
    }

    public List<FxiaokeObjectFieldDescribe> requiredCreateFields() {
        return fields.values().stream()
                .filter(FxiaokeObjectFieldDescribe::requiredForCreate)
                .toList();
    }

    private static Map<String, Object> describeMap(Map<String, Object> data) {
        Object describe = data.get("describe");
        if (describe instanceof Map<?, ?> map) {
            return ImmutableCopies.stringObjectMap(map);
        }
        return data;
    }

    private static Map<String, FxiaokeObjectFieldDescribe> parseFields(Object fieldsCandidate) {
        if (fieldsCandidate instanceof Map<?, ?> fieldMap) {
            return parseFieldMap(fieldMap);
        }
        if (fieldsCandidate instanceof List<?> fieldList) {
            return parseFieldList(fieldList);
        }
        return Map.of();
    }

    private static Map<String, FxiaokeObjectFieldDescribe> parseFieldMap(Map<?, ?> fieldMap) {
        if (fieldMap.isEmpty()) {
            return Map.of();
        }
        Map<String, FxiaokeObjectFieldDescribe> fields = new LinkedHashMap<>();
        fieldMap.forEach((key, value) -> {
            if (value instanceof Map<?, ?> map) {
                FxiaokeObjectFieldDescribe field = FxiaokeObjectFieldDescribe.from(String.valueOf(key), map);
                fields.put(field.apiName(), field);
            }
        });
        return Map.copyOf(fields);
    }

    private static Map<String, FxiaokeObjectFieldDescribe> parseFieldList(List<?> fieldList) {
        if (fieldList.isEmpty()) {
            return Map.of();
        }
        Map<String, FxiaokeObjectFieldDescribe> fields = new LinkedHashMap<>();
        for (Object value : fieldList) {
            if (value instanceof Map<?, ?> map) {
                FxiaokeObjectFieldDescribe field = FxiaokeObjectFieldDescribe.from(null, map);
                fields.put(field.apiName(), field);
            }
        }
        return Map.copyOf(fields);
    }

    private static String firstText(Map<String, Object> data, String... keys) {
        for (String key : keys) {
            Object value = data.get(key);
            if (value != null) {
                String text = Texts.trimToNull(String.valueOf(value));
                if (text != null) {
                    return text;
                }
            }
        }
        return null;
    }

    private static String requireFirstText(Map<String, Object> data, String... keys) {
        String text = firstText(data, keys);
        if (text == null) {
            throw new IllegalArgumentException("object describe apiName is missing");
        }
        return text;
    }
}
