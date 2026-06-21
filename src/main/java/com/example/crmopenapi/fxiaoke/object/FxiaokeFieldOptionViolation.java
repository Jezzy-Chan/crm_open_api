package com.example.crmopenapi.fxiaoke.object;

import java.util.List;

public record FxiaokeFieldOptionViolation(
        FxiaokeObjectFieldDescribe field,
        List<Object> invalidValues,
        List<FxiaokeFieldOption> allowedOptions
) {

    public FxiaokeFieldOptionViolation {
        if (field == null) {
            throw new IllegalArgumentException("field must not be null");
        }
        invalidValues = invalidValues == null ? List.of() : List.copyOf(invalidValues);
        allowedOptions = allowedOptions == null ? List.of() : List.copyOf(allowedOptions);
    }

    public String fieldApiName() {
        return field.apiName();
    }

    public List<Object> allowedValues() {
        return allowedOptions.stream()
                .map(FxiaokeFieldOption::value)
                .toList();
    }
}
