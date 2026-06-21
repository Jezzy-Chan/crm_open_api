package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.ImmutableCopies;

import java.util.Map;

public record FxiaokeObjectWriteResult(
        String dataId,
        Map<String, Object> data,
        FxiaokeObjectRef objectRef
) {

    public FxiaokeObjectWriteResult {
        data = ImmutableCopies.stringObjectMap(data);
    }
}
