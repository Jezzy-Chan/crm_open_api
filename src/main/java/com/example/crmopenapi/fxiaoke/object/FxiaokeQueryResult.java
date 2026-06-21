package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.ImmutableCopies;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record FxiaokeQueryResult(
        List<Map<String, Object>> records,
        Long total,
        Map<String, Object> rawData
) {

    public FxiaokeQueryResult {
        records = records == null
                ? List.of()
                : records.stream().map(ImmutableCopies::stringObjectMap).toList();
        rawData = ImmutableCopies.stringObjectMap(rawData);
    }

    public static FxiaokeQueryResult from(Map<String, Object> data) {
        if (data == null) {
            return new FxiaokeQueryResult(List.of(), null, Map.of());
        }

        Object listCandidate = firstPresent(data, "dataList", "records", "list", "objectDataList");
        List<Map<String, Object>> records = new ArrayList<>();
        if (listCandidate instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> map) {
                    records.add(ImmutableCopies.stringObjectMap(map));
                }
            }
        }

        Object totalCandidate = firstPresent(data, "total", "totalNum", "totalSize", "totalCount");
        Long total = totalCandidate instanceof Number number ? number.longValue() : null;
        return new FxiaokeQueryResult(records, total, data);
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
