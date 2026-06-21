package com.example.crmopenapi.fxiaoke.tenant;

import com.example.crmopenapi.fxiaoke.config.FxiaokeOpenApiProperties;
import org.springframework.stereotype.Component;

@Component
public class PropertyBasedFxiaokeTenantCredentialResolver implements FxiaokeTenantCredentialResolver {

    private final FxiaokeOpenApiProperties properties;

    public PropertyBasedFxiaokeTenantCredentialResolver(FxiaokeOpenApiProperties properties) {
        this.properties = properties;
    }

    @Override
    public FxiaokeTenantCredential resolve(String tenantKey) {
        return new FxiaokeTenantCredential(
                tenantKey,
                properties.getAppId(),
                properties.getAppSecret(),
                properties.getPermanentCode(),
                properties.getFsUserId());
    }
}
