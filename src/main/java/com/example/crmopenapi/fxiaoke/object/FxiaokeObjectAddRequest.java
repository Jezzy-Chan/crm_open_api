package com.example.crmopenapi.fxiaoke.object;

import java.util.Objects;

public record FxiaokeObjectAddRequest<T>(
        T body,
        FxiaokeCreateOptions options
) {

    public FxiaokeObjectAddRequest {
        Objects.requireNonNull(body, "body must not be null");
        options = options == null ? FxiaokeCreateOptions.defaults() : options;
    }
}
