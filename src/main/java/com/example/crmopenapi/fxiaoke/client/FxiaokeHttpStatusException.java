package com.example.crmopenapi.fxiaoke.client;

public class FxiaokeHttpStatusException extends RuntimeException {

    private final int statusCode;
    private final String responseBody;
    private final String traceId;
    private final String thirdTraceId;
    private final boolean retryable;

    public FxiaokeHttpStatusException(int statusCode,
                                      String responseBody,
                                      String traceId,
                                      String thirdTraceId,
                                      boolean retryable) {
        super("Fxiaoke HTTP status error, statusCode=" + statusCode + ", retryable=" + retryable);
        this.statusCode = statusCode;
        this.responseBody = responseBody;
        this.traceId = traceId;
        this.thirdTraceId = thirdTraceId;
        this.retryable = retryable;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getResponseBody() {
        return responseBody;
    }

    public String getTraceId() {
        return traceId;
    }

    public String getThirdTraceId() {
        return thirdTraceId;
    }

    public boolean isRetryable() {
        return retryable;
    }
}
