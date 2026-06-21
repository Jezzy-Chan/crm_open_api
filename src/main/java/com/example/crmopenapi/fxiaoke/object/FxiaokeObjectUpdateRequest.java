package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.Texts;

import java.util.Objects;

public record FxiaokeObjectUpdateRequest<T>(
        String dataId,
        T body,
        FxiaokeUpdateOptions options
) {

    public FxiaokeObjectUpdateRequest {
        dataId = Texts.requireText(dataId, "dataId");
        Objects.requireNonNull(body, "body must not be null");
        options = options == null ? FxiaokeUpdateOptions.defaults() : options;
    }
}
