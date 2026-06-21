package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.ImmutableCopies;
import com.example.crmopenapi.fxiaoke.common.Texts;

import java.util.Map;

public record FxiaokeFieldOption(
        Object value,
        String label,
        boolean usable,
        String fontColor,
        Map<String, Object> raw
) {

    public FxiaokeFieldOption {
        label = Texts.trimToDefault(label, value == null ? "" : String.valueOf(value));
        fontColor = Texts.trimToNull(fontColor);
        raw = ImmutableCopies.stringObjectMap(raw);
    }

    public static FxiaokeFieldOption from(Map<?, ?> source) {
        Map<String, Object> raw = ImmutableCopies.stringObjectMap(source);
        return new FxiaokeFieldOption(
                firstPresent(raw, "value", "api_value", "apiValue", "optionValue", "id"),
                firstText(raw, "label", "displayName", "name"),
                usable(raw),
                firstText(raw, "font_color", "fontColor"),
                raw);
    }

    public String valueText() {
        return value == null ? null : String.valueOf(value);
    }

    private static boolean usable(Map<String, Object> raw) {
        if (bool(raw, false, "not_usable", "notUsable", "disabled")) {
            return false;
        }
        return bool(raw, true, "is_active", "isActive", "active");
    }

    private static boolean bool(Map<String, Object> data, boolean defaultValue, String... keys) {
        Object value = firstPresent(data, keys);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        return Boolean.parseBoolean(String.valueOf(value));
    }

    private static String firstText(Map<String, Object> data, String... keys) {
        Object value = firstPresent(data, keys);
        return value == null ? null : Texts.trimToNull(String.valueOf(value));
    }

    private static Object firstPresent(Map<String, Object> data, String... keys) {
        for (String key : keys) {
            if (data.containsKey(key)) {
                return data.get(key);
            }
        }
        return null;
    }
}
