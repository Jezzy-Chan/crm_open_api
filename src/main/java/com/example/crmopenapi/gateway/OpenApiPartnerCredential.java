package com.example.crmopenapi.gateway;

import com.example.crmopenapi.fxiaoke.common.Texts;

public record OpenApiPartnerCredential(String appKey, String appSecret, String tenantId) {

    public OpenApiPartnerCredential {
        appKey = Texts.trimToNull(appKey);
        appSecret = Texts.trimToNull(appSecret);
        tenantId = Texts.trimToNull(tenantId);
        if (appKey == null) {
            throw new IllegalArgumentException("appKey must not be blank");
        }
        if (appSecret == null) {
            throw new IllegalArgumentException("appSecret must not be blank");
        }
        if (tenantId == null) {
            tenantId = appKey;
        }
    }
}
