package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.Texts;

import java.util.List;
import java.util.Map;

public record FxiaokeSearchQueryInfo(
        int offset,
        int limit,
        List<String> fieldProjection,
        List<FxiaokeQueryFilter> filters,
        List<FxiaokeQueryOrder> orders
) {

    public FxiaokeSearchQueryInfo {
        if (offset < 0) {
            throw new IllegalArgumentException("offset must be greater than or equal to 0");
        }
        if (limit <= 0 || limit > 100) {
            throw new IllegalArgumentException("limit must be in range 1..100");
        }
        fieldProjection = sanitizeFieldProjection(fieldProjection);
        filters = filters == null ? List.of() : List.copyOf(filters);
        orders = orders == null ? List.of() : List.copyOf(orders);
    }

    public static FxiaokeSearchQueryInfo firstPage(int limit) {
        return new FxiaokeSearchQueryInfo(0, limit, List.of(), List.of(), List.of());
    }

    public Map<String, Object> toMap() {
        return Map.of(
                "offset", offset,
                "limit", limit,
                "fieldProjection", fieldProjection,
                "filters", filters.stream().map(FxiaokeQueryFilter::toMap).toList(),
                "orders", orders.stream().map(FxiaokeQueryOrder::toMap).toList());
    }

    private static List<String> sanitizeFieldProjection(List<String> fieldProjection) {
        if (fieldProjection == null || fieldProjection.isEmpty()) {
            return List.of();
        }
        return fieldProjection.stream()
                .map(fieldName -> {
                    if (!Texts.hasText(fieldName)) {
                        throw new IllegalArgumentException("fieldProjection must not contain blank field names");
                    }
                    return fieldName.strip();
                })
                .toList();
    }
}
