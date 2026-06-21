package com.example.crmopenapi.fxiaoke.tenant;

import java.util.stream.Stream;

public interface FxiaokeTenantCredentialResolver {

    FxiaokeTenantCredential resolve(String tenantKey);

    default FxiaokeTenantCredential resolveCurrent() {
        return resolve(FxiaokeTenantContext.currentTenantKey());
    }

    default Stream<FxiaokeTenantCredential> activeCredentials() {
        return Stream.of(resolve(FxiaokeTenantContext.DEFAULT_TENANT_KEY));
    }
}
