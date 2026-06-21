package com.example.crmopenapi.fxiaoke.object;

import java.util.List;

public record FxiaokeCreateFieldValidationResult(
        FxiaokeObjectRef objectRef,
        List<FxiaokeObjectFieldDescribe> requiredFields,
        List<FxiaokeObjectFieldDescribe> missingFields
) {

    public FxiaokeCreateFieldValidationResult {
        requiredFields = requiredFields == null ? List.of() : List.copyOf(requiredFields);
        missingFields = missingFields == null ? List.of() : List.copyOf(missingFields);
    }

    public boolean valid() {
        return missingFields.isEmpty();
    }

    public List<String> missingFieldApiNames() {
        return missingFields.stream()
                .map(FxiaokeObjectFieldDescribe::apiName)
                .toList();
    }
}
