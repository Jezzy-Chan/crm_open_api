package com.example.fxiaoke.exception;

public class FxiaokeAPIException extends RuntimeException {

    private final Integer errorCode;
    private final String traceId;
    private final String errorDescription;
    private final String errorMessage;

    public FxiaokeAPIException(Integer errorCode,
                               String traceId,
                               String errorDescription,
                               String errorMessage) {
        super("Fxiaoke API failed, errorCode=%s, traceId=%s, description=%s, message=%s"
                .formatted(errorCode, traceId, errorDescription, errorMessage));
        this.errorCode = errorCode;
        this.traceId = traceId;
        this.errorDescription = errorDescription;
        this.errorMessage = errorMessage;
    }

    public Integer getErrorCode() {
        return errorCode;
    }

    public String getTraceId() {
        return traceId;
    }

    public String getErrorDescription() {
        return errorDescription;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
