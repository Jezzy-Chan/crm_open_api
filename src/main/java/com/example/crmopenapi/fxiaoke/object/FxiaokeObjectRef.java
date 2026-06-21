package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.Texts;

import java.util.Objects;

public record FxiaokeObjectRef(
        FxiaokeObjectFamily family,
        String apiName
) {

    public FxiaokeObjectRef {
        if (family == null) {
            throw new IllegalArgumentException("object family must not be null");
        }
        apiName = Texts.requireText(apiName, "object apiName");
        if (family == FxiaokeObjectFamily.CUSTOM && !apiName.endsWith("__c")) {
            throw new IllegalArgumentException("custom object apiName must end with __c");
        }
    }

    public static FxiaokeObjectRef preset(FxiaokePresetObjectApiName apiName) {
        Objects.requireNonNull(apiName, "apiName must not be null");
        return new FxiaokeObjectRef(FxiaokeObjectFamily.PRESET, apiName.apiName());
    }

    public static FxiaokeObjectRef preset(String apiName) {
        return new FxiaokeObjectRef(FxiaokeObjectFamily.PRESET, apiName);
    }

    public static FxiaokeObjectRef custom(String apiName) {
        return new FxiaokeObjectRef(FxiaokeObjectFamily.CUSTOM, apiName);
    }
}
