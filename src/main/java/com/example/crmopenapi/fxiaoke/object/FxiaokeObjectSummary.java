package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.ImmutableCopies;
import com.example.crmopenapi.fxiaoke.common.Texts;

import java.util.Map;

public record FxiaokeObjectSummary(
        String apiName,
        String displayName,
        String defineType,
        boolean active,
        Map<String, Object> raw
) {

    public FxiaokeObjectSummary {
        apiName = Texts.requireText(apiName, "object apiName");
        displayName = Texts.trimToDefault(displayName, apiName);
        defineType = Texts.trimToNull(defineType);
        raw = ImmutableCopies.stringObjectMap(raw);
    }

    public static FxiaokeObjectSummary from(Map<?, ?> source) {
        Map<String, Object> raw = ImmutableCopies.stringObjectMap(source);
        return new FxiaokeObjectSummary(
                firstText(raw, "describeApiName", "api_name", "apiName"),
                firstText(raw, "describeDisplayName", "displayName", "label", "name"),
                firstText(raw, "defineType", "define_type"),
                boolDefault(raw, true, "isActive", "is_active", "active"),
                raw);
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

    private static boolean boolDefault(Map<String, Object> data, boolean defaultValue, String... keys) {
        for (String key : keys) {
            Object value = data.get(key);
            if (value instanceof Boolean bool) {
                return bool;
            }
            if (value != null) {
                return Boolean.parseBoolean(String.valueOf(value));
            }
        }
        return defaultValue;
    }
}
