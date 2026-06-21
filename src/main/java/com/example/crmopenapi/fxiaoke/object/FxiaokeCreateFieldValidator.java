package com.example.crmopenapi.fxiaoke.object;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
public class FxiaokeCreateFieldValidator {

    private final FxiaokeObjectDescribeClient describeClient;

    public FxiaokeCreateFieldValidator(FxiaokeObjectDescribeClient describeClient) {
        this.describeClient = describeClient;
    }

    public FxiaokeCreateFieldValidationResult validate(FxiaokeObjectRef objectRef,
                                                       FxiaokeObjectMutation mutation) {
        return validate(objectRef, mutation, FxiaokeObjectDescribeOptions.defaults());
    }

    public FxiaokeCreateFieldValidationResult validate(FxiaokeObjectRef objectRef,
                                                       FxiaokeObjectMutation mutation,
                                                       FxiaokeObjectDescribeOptions describeOptions) {
        Objects.requireNonNull(objectRef, "objectRef must not be null");
        FxiaokeObjectMutation safeMutation = mutation == null ? FxiaokeObjectMutation.of(Map.of()) : mutation;
        FxiaokeObjectDescribe describe = describeClient.describe(objectRef, describeOptions);
        List<FxiaokeObjectFieldDescribe> requiredFields = describe.requiredCreateFields();
        List<FxiaokeObjectFieldDescribe> missingFields = requiredFields.stream()
                .filter(field -> !field.hasDefaultValue())
                .filter(field -> !safeMutation.fields().containsKey(field.apiName()))
                .toList();
        return new FxiaokeCreateFieldValidationResult(objectRef, requiredFields, missingFields);
    }

    public void validateOrThrow(FxiaokeObjectRef objectRef, FxiaokeObjectMutation mutation) {
        validateOrThrow(objectRef, mutation, FxiaokeObjectDescribeOptions.defaults());
    }

    public void validateOrThrow(FxiaokeObjectRef objectRef,
                                FxiaokeObjectMutation mutation,
                                FxiaokeObjectDescribeOptions describeOptions) {
        FxiaokeCreateFieldValidationResult result = validate(objectRef, mutation, describeOptions);
        if (!result.valid()) {
            throw new FxiaokeCreateFieldValidationException(result);
        }
    }
}
