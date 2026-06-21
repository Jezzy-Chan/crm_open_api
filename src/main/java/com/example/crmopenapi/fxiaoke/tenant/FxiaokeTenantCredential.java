package com.example.crmopenapi.fxiaoke.tenant;

import com.example.crmopenapi.fxiaoke.common.Texts;

public record FxiaokeTenantCredential(
        String tenantKey,
        String appId,
        String appSecret,
        String permanentCode,
        String fsUserId
) {

    public FxiaokeTenantCredential {
        tenantKey = Texts.trimToDefault(tenantKey, FxiaokeTenantContext.DEFAULT_TENANT_KEY);
        appId = Texts.requireText(appId, "appId");
        appSecret = Texts.requireText(appSecret, "appSecret");
        permanentCode = Texts.requireText(permanentCode, "permanentCode");
        fsUserId = Texts.requireText(fsUserId, "fsUserId");
    }
}
