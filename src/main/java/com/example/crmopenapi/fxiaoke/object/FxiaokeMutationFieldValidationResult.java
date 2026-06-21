package com.example.crmopenapi.fxiaoke.object;

import java.util.List;

public record FxiaokeMutationFieldValidationResult(
        FxiaokeObjectRef objectRef,
        FxiaokeMutationOperation operation,
        List<FxiaokeObjectFieldDescribe> requiredFields,
        List<FxiaokeObjectFieldDescribe> missingFields,
        List<String> unknownFields,
        List<FxiaokeObjectFieldDescribe> inactiveFields,
        List<FxiaokeFieldOptionViolation> optionViolations,
        List<FxiaokeDetailFieldValidationResult> detailResults
) {

    public FxiaokeMutationFieldValidationResult(FxiaokeObjectRef objectRef,
                                                FxiaokeMutationOperation operation,
                                                List<FxiaokeObjectFieldDescribe> requiredFields,
                                                List<FxiaokeObjectFieldDescribe> missingFields,
                                                List<String> unknownFields,
                                                List<FxiaokeObjectFieldDescribe> inactiveFields) {
        this(objectRef, operation, requiredFields, missingFields, unknownFields, inactiveFields, List.of());
    }

    public FxiaokeMutationFieldValidationResult(FxiaokeObjectRef objectRef,
                                                FxiaokeMutationOperation operation,
                                                List<FxiaokeObjectFieldDescribe> requiredFields,
                                                List<FxiaokeObjectFieldDescribe> missingFields,
                                                List<String> unknownFields,
                                                List<FxiaokeObjectFieldDescribe> inactiveFields,
                                                List<FxiaokeFieldOptionViolation> optionViolations) {
        this(objectRef,
                operation,
                requiredFields,
                missingFields,
                unknownFields,
                inactiveFields,
                optionViolations,
                List.of());
    }

    public FxiaokeMutationFieldValidationResult {
        requiredFields = requiredFields == null ? List.of() : List.copyOf(requiredFields);
        missingFields = missingFields == null ? List.of() : List.copyOf(missingFields);
        unknownFields = unknownFields == null ? List.of() : List.copyOf(unknownFields);
        inactiveFields = inactiveFields == null ? List.of() : List.copyOf(inactiveFields);
        optionViolations = optionViolations == null ? List.of() : List.copyOf(optionViolations);
        detailResults = detailResults == null ? List.of() : List.copyOf(detailResults);
    }

    public boolean valid() {
        return missingFields.isEmpty()
                && unknownFields.isEmpty()
                && inactiveFields.isEmpty()
                && optionViolations.isEmpty()
                && detailResults.stream().allMatch(FxiaokeDetailFieldValidationResult::valid);
    }

    public List<String> missingFieldApiNames() {
        return missingFields.stream().map(FxiaokeObjectFieldDescribe::apiName).toList();
    }

    public List<String> inactiveFieldApiNames() {
        return inactiveFields.stream().map(FxiaokeObjectFieldDescribe::apiName).toList();
    }

    public List<String> optionViolationSummaries() {
        return optionViolations.stream()
                .map(this::optionViolationSummary)
                .toList();
    }

    public List<String> detailViolationSummaries() {
        return detailResults.stream()
                .filter(result -> !result.valid())
                .map(this::detailViolationSummary)
                .toList();
    }

    private String optionViolationSummary(FxiaokeFieldOptionViolation violation) {
        List<Object> allowedPreview = violation.allowedValues().stream()
                .limit(10)
                .toList();
        String suffix = violation.allowedValues().size() > allowedPreview.size()
                ? " ... total=" + violation.allowedValues().size()
                : "";
        return violation.fieldApiName()
                + " invalid=" + violation.invalidValues()
                + " allowed=" + allowedPreview
                + suffix;
    }

    private String detailViolationSummary(FxiaokeDetailFieldValidationResult detailResult) {
        FxiaokeMutationFieldValidationResult result = detailResult.result();
        return detailResult.detailObjectApiName()
                + "[" + detailResult.rowIndex() + "]"
                + " missing=" + result.missingFieldApiNames()
                + ", unknown=" + result.unknownFields()
                + ", inactive=" + result.inactiveFieldApiNames()
                + ", optionViolations=" + result.optionViolationSummaries();
    }
}
