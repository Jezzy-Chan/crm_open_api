package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.ImmutableCopies;
import org.springframework.stereotype.Component;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
public class FxiaokeMutationFieldValidator {

    private final FxiaokeObjectDescribeClient describeClient;

    public FxiaokeMutationFieldValidator(FxiaokeObjectDescribeClient describeClient) {
        this.describeClient = describeClient;
    }

    public FxiaokeMutationFieldValidationResult validateCreate(FxiaokeObjectRef objectRef,
                                                               FxiaokeObjectMutation mutation) {
        return validate(objectRef, mutation, FxiaokeMutationOperation.CREATE, FxiaokeObjectDescribeOptions.defaults());
    }

    public FxiaokeMutationFieldValidationResult validateUpdate(FxiaokeObjectRef objectRef,
                                                               FxiaokeObjectMutation mutation) {
        return validate(objectRef, mutation, FxiaokeMutationOperation.UPDATE, FxiaokeObjectDescribeOptions.defaults());
    }

    public FxiaokeMutationFieldValidationResult validate(FxiaokeObjectRef objectRef,
                                                         FxiaokeObjectMutation mutation,
                                                         FxiaokeMutationOperation operation,
                                                         FxiaokeObjectDescribeOptions describeOptions) {
        Objects.requireNonNull(objectRef, "objectRef must not be null");
        Objects.requireNonNull(operation, "operation must not be null");
        FxiaokeObjectDescribeOptions safeDescribeOptions = describeOptions == null
                ? FxiaokeObjectDescribeOptions.defaults()
                : describeOptions;
        FxiaokeObjectMutation safeMutation = mutation == null ? FxiaokeObjectMutation.of(Map.of()) : mutation;
        FxiaokeObjectDescribe describe = describeClient.describe(objectRef, safeDescribeOptions);
        return validateDescribed(objectRef, safeMutation, operation, safeDescribeOptions, describe, true);
    }

    private FxiaokeMutationFieldValidationResult validateDescribed(FxiaokeObjectRef objectRef,
                                                                   FxiaokeObjectMutation safeMutation,
                                                                   FxiaokeMutationOperation operation,
                                                                   FxiaokeObjectDescribeOptions describeOptions,
                                                                   FxiaokeObjectDescribe describe,
                                                                   boolean includeDetails) {
        List<FxiaokeObjectFieldDescribe> requiredFields = operation == FxiaokeMutationOperation.CREATE
                ? describe.requiredCreateFields()
                : List.of();
        List<FxiaokeObjectFieldDescribe> missingFields = requiredFields.stream()
                .filter(field -> !field.hasDefaultValue())
                .filter(field -> !safeMutation.fields().containsKey(field.apiName()))
                .toList();
        List<String> unknownFields = safeMutation.fields().keySet().stream()
                .filter(fieldName -> !describe.fields().containsKey(fieldName))
                .toList();
        List<FxiaokeObjectFieldDescribe> inactiveFields = safeMutation.fields().keySet().stream()
                .map(describe.fields()::get)
                .filter(field -> field != null && !field.active())
                .toList();
        List<FxiaokeFieldOptionViolation> optionViolations = optionViolations(describe, safeMutation);
        List<FxiaokeDetailFieldValidationResult> detailResults = includeDetails
                ? detailResults(safeMutation, describeOptions)
                : List.of();
        return new FxiaokeMutationFieldValidationResult(
                objectRef,
                operation,
                requiredFields,
                missingFields,
                unknownFields,
                inactiveFields,
                optionViolations,
                detailResults);
    }

    public void validateCreateOrThrow(FxiaokeObjectRef objectRef, FxiaokeObjectMutation mutation) {
        throwIfInvalid(validateCreate(objectRef, mutation));
    }

    public void validateUpdateOrThrow(FxiaokeObjectRef objectRef, FxiaokeObjectMutation mutation) {
        throwIfInvalid(validateUpdate(objectRef, mutation));
    }

    private void throwIfInvalid(FxiaokeMutationFieldValidationResult result) {
        if (!result.valid()) {
            throw new FxiaokeMutationFieldValidationException(result);
        }
    }

    private List<FxiaokeFieldOptionViolation> optionViolations(FxiaokeObjectDescribe describe,
                                                               FxiaokeObjectMutation mutation) {
        List<FxiaokeFieldOptionViolation> violations = new ArrayList<>();
        mutation.fields().forEach((fieldApiName, value) -> {
            FxiaokeObjectFieldDescribe field = describe.fields().get(fieldApiName);
            if (field == null || field.writableOptions().isEmpty()) {
                return;
            }
            List<Object> invalidValues = normalizedValues(value).stream()
                    .filter(candidate -> !optionValueAllowed(field, candidate))
                    .toList();
            if (!invalidValues.isEmpty()) {
                violations.add(new FxiaokeFieldOptionViolation(field, invalidValues, field.writableOptions()));
            }
        });
        return List.copyOf(violations);
    }

    private List<FxiaokeDetailFieldValidationResult> detailResults(FxiaokeObjectMutation mutation,
                                                                   FxiaokeObjectDescribeOptions describeOptions) {
        if (mutation.details().isEmpty()) {
            return List.of();
        }
        List<FxiaokeDetailFieldValidationResult> results = new ArrayList<>();
        Map<String, FxiaokeObjectDescribe> detailDescribes = new HashMap<>();
        mutation.details().forEach((detailObjectApiName, detailRows) -> {
            List<Map<String, Object>> rows = detailRows(detailRows);
            FxiaokeObjectRef detailObjectRef = detailObjectRef(detailObjectApiName);
            FxiaokeObjectDescribe detailDescribe = detailDescribes.computeIfAbsent(
                    detailObjectApiName,
                    ignored -> describeClient.describe(detailObjectRef, describeOptions));
            for (int index = 0; index < rows.size(); index++) {
                FxiaokeObjectMutation detailMutation = FxiaokeObjectMutation.of(rows.get(index));
                FxiaokeMutationFieldValidationResult result = validateDescribed(
                        detailObjectRef,
                        detailMutation,
                        FxiaokeMutationOperation.UPDATE,
                        describeOptions,
                        detailDescribe,
                        false);
                results.add(new FxiaokeDetailFieldValidationResult(detailObjectApiName, index, result));
            }
        });
        return List.copyOf(results);
    }

    private List<Map<String, Object>> detailRows(Object detailRows) {
        if (detailRows instanceof Map<?, ?> map) {
            return List.of(copyRow(map));
        }
        if (detailRows instanceof Collection<?> collection) {
            return collection.stream()
                    .filter(Map.class::isInstance)
                    .map(row -> copyRow((Map<?, ?>) row))
                    .toList();
        }
        return List.of();
    }

    private Map<String, Object> copyRow(Map<?, ?> row) {
        return ImmutableCopies.stringObjectMap(row);
    }

    private FxiaokeObjectRef detailObjectRef(String detailObjectApiName) {
        return FxiaokePresetObjectApiName.fromApiName(detailObjectApiName)
                .map(FxiaokeObjectRef::preset)
                .orElseGet(() -> detailObjectApiName.endsWith("__c")
                        ? FxiaokeObjectRef.custom(detailObjectApiName)
                        : FxiaokeObjectRef.preset(detailObjectApiName));
    }

    private boolean optionValueAllowed(FxiaokeObjectFieldDescribe field, Object candidate) {
        return field.writableOptions().stream()
                .anyMatch(option -> valueMatches(option.value(), candidate));
    }

    private boolean valueMatches(Object allowed, Object candidate) {
        if (Objects.equals(allowed, candidate)) {
            return true;
        }
        if (allowed == null || candidate == null) {
            return false;
        }
        return String.valueOf(allowed).equals(String.valueOf(candidate));
    }

    private List<Object> normalizedValues(Object value) {
        if (value == null) {
            return List.of();
        }
        if (value instanceof String text) {
            String trimmed = text.strip();
            return trimmed.isEmpty() ? List.of() : List.of(trimmed);
        }
        if (value instanceof Collection<?> collection) {
            return collection.stream()
                    .flatMap(item -> normalizedValues(item).stream())
                    .toList();
        }
        if (value.getClass().isArray()) {
            List<Object> values = new ArrayList<>();
            int length = Array.getLength(value);
            for (int index = 0; index < length; index++) {
                values.addAll(normalizedValues(Array.get(value, index)));
            }
            return List.copyOf(values);
        }
        return List.of(value);
    }
}
