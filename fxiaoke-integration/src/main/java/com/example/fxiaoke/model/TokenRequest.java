package com.example.fxiaoke.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public record TokenRequest(
        @JsonProperty("appId") String appId,
        @JsonProperty("appSecret") String appSecret,
        @JsonProperty("permanentCode") String permanentCode,
        @JsonProperty("grantType") String grantType
) {
}
