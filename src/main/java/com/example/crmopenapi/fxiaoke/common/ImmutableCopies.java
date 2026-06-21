package com.example.crmopenapi.fxiaoke.common;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ImmutableCopies {

    private ImmutableCopies() {
    }

    public static Map<String, Object> stringObjectMap(Map<?, ?> source) {
        if (source == null || source.isEmpty()) {
            return Map.of();
        }

        Map<String, Object> copy = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : source.entrySet()) {
            Object key = entry.getKey();
            if (key == null) {
                throw new IllegalArgumentException("map key must not be null");
            }
            copy.put(String.valueOf(key), immutableValue(entry.getValue()));
        }
        return Collections.unmodifiableMap(copy);
    }

    private static Object immutableValue(Object value) {
        if (value instanceof Map<?, ?> map) {
            return stringObjectMap(map);
        }
        if (value instanceof List<?> list) {
            return list.stream().map(ImmutableCopies::immutableValue).toList();
        }
        return value;
    }
}
