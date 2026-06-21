package com.example.crmopenapi.fxiaoke.client;

public class FxiaokeApiException extends RuntimeException {

    private final Integer errorCode;
    private final String errorMessage;
    private final String traceId;
    private final String thirdTraceId;
    private final boolean systemFailure;

    public FxiaokeApiException(Integer errorCode,
                               String errorMessage,
                               String traceId,
                               String thirdTraceId,
                               boolean systemFailure) {
        super("Fxiaoke API failed, errorCode=" + errorCode + ", errorMessage=" + errorMessage);
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.traceId = traceId;
        this.thirdTraceId = thirdTraceId;
        this.systemFailure = systemFailure;
    }

    public Integer getErrorCode() {
        return errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public String getTraceId() {
        return traceId;
    }

    public String getThirdTraceId() {
        return thirdTraceId;
    }

    public boolean isSystemFailure() {
        return systemFailure;
    }
}
