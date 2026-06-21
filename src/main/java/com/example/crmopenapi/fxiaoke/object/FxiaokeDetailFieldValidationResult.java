package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.Texts;

public record FxiaokeDetailFieldValidationResult(
        String detailObjectApiName,
        int rowIndex,
        FxiaokeMutationFieldValidationResult result
) {

    public FxiaokeDetailFieldValidationResult {
        detailObjectApiName = Texts.requireText(detailObjectApiName, "detailObjectApiName");
        if (rowIndex < 0) {
            throw new IllegalArgumentException("rowIndex must not be negative");
        }
        if (result == null) {
            throw new IllegalArgumentException("result must not be null");
        }
    }

    public boolean valid() {
        return result.valid();
    }
}
