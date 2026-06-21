package com.example.crmopenapi.fxiaoke.client;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

public record FxiaokeResponse<T>(
        @JsonProperty("traceId") String traceId,
        @JsonProperty("errorCode") Integer errorCode,
        @JsonProperty("errorDescription") String errorDescription,
        @JsonProperty("errorMessage") String errorMessage,
        @JsonAlias({"dataId", "data_id"})
        @JsonProperty("dataId") String dataId,
        @JsonAlias({"data", "result"})
        @JsonProperty("data") T data,
        @JsonAlias({"requestId", "request_id"})
        @JsonProperty("requestId") String requestId
) {

    @JsonIgnore
    public boolean success() {
        return errorCode == null || errorCode == 0;
    }

    @JsonIgnore
    public boolean tokenExpired() {
        return errorCode != null && String.valueOf(errorCode).startsWith("4000");
    }
}
