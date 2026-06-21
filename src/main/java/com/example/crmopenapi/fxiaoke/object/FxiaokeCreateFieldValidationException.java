package com.example.crmopenapi.fxiaoke.object;

public class FxiaokeCreateFieldValidationException extends RuntimeException {

    private final FxiaokeCreateFieldValidationResult result;

    public FxiaokeCreateFieldValidationException(FxiaokeCreateFieldValidationResult result) {
        super("Missing required fields for " + result.objectRef().apiName() + ": " + result.missingFieldApiNames());
        this.result = result;
    }

    public FxiaokeCreateFieldValidationResult result() {
        return result;
    }
}
