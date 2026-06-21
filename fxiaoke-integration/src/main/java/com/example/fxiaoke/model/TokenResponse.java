package com.example.fxiaoke.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public record TokenResponse(
        @JsonProperty("traceId") String traceId,
        @JsonProperty("errorDescription") String errorDescription,
        @JsonProperty("errorMessage") String errorMessage,
        @JsonProperty("errorCode") Integer errorCode,
        @JsonProperty("accessToken") String accessToken,
        @JsonProperty("expiresIn") Long expiresIn
) {

    public FxiaokeResponse<TokenData> asGenericResponse() {
        return new FxiaokeResponse<>(
                traceId,
                errorDescription,
                errorMessage,
                errorCode,
                new TokenData(accessToken, expiresIn));
    }

    public record TokenData(String accessToken, Long expiresIn) {
    }
}
