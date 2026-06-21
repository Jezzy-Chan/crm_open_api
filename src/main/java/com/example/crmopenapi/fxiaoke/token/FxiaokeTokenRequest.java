package com.example.crmopenapi.fxiaoke.token;

import com.fasterxml.jackson.annotation.JsonProperty;

record FxiaokeTokenRequest(
        @JsonProperty("appId") String appId,
        @JsonProperty("appSecret") String appSecret,
        @JsonProperty("permanentCode") String permanentCode,
        @JsonProperty("grantType") String grantType
) {
}
