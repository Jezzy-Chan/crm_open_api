package com.example.fxiaoke.model;

import com.example.fxiaoke.exception.FxiaokeAPIException;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

public record FxiaokeResponse<T>(
        @JsonProperty("traceId") String traceId,
        @JsonProperty("errorDescription") String errorDescription,
        @JsonProperty("errorMessage") String errorMessage,
        @JsonProperty("errorCode") Integer errorCode,
        @JsonProperty("data") T data
) {

    @JsonIgnore
    public boolean success() {
        return errorCode != null && errorCode == 0;
    }

    public T requireSuccess(String operationName) {
        /*
         * 关键准则：
         * 只使用 errorCode 判断业务是否成功。errorDescription/errorMessage 只作为异常上下文，
         * 绝不参与成功或失败的业务分支判断，避免不同语言、不同租户文案变化导致误判。
         */
        if (!success()) {
            throw new FxiaokeAPIException(errorCode, traceId, errorDescription, errorMessage);
        }
        return data;
    }
}
