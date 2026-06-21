package com.example.crmopenapi.fxiaoke.object;

public class FxiaokeMutationFieldValidationException extends RuntimeException {

    private final FxiaokeMutationFieldValidationResult result;

    public FxiaokeMutationFieldValidationException(FxiaokeMutationFieldValidationResult result) {
        super("Invalid " + result.operation() + " fields for " + result.objectRef().apiName()
                + ": missing=" + result.missingFieldApiNames()
                + ", unknown=" + result.unknownFields()
                + ", inactive=" + result.inactiveFieldApiNames()
                + ", optionViolations=" + result.optionViolationSummaries()
                + ", detailViolations=" + result.detailViolationSummaries());
        this.result = result;
    }

    public FxiaokeMutationFieldValidationResult result() {
        return result;
    }
}
