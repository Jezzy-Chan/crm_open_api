package com.example.crmopenapi.fxiaoke.token;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;

record FxiaokeTokenResponse(
        @JsonProperty("errorCode") Integer errorCode,
        @JsonProperty("errorMessage") String errorMessage,
        @JsonAlias({"access_token"})
        @JsonProperty("accessToken") String accessToken,
        @JsonProperty("appId") String appId,
        @JsonProperty("ea") String ea,
        @JsonAlias({"open_user_id"})
        @JsonProperty("openUserId") String openUserId,
        @JsonAlias({"expiresIn", "expires_in"})
        @JsonProperty("expiresIn") Long expiresIn
) {

    boolean success() {
        return errorCode == null || errorCode == 0;
    }
}
