package com.example.crmopenapi.fxiaoke.tenant;

import com.example.crmopenapi.fxiaoke.common.Texts;

public final class FxiaokeTenantContext {

    public static final String DEFAULT_TENANT_KEY = "default";

    private static final ThreadLocal<String> TENANT_KEY = new ThreadLocal<>();

    private FxiaokeTenantContext() {
    }

    public static void setTenantKey(String tenantKey) {
        TENANT_KEY.set(Texts.trimToDefault(tenantKey, DEFAULT_TENANT_KEY));
    }

    public static String currentTenantKey() {
        String tenantKey = TENANT_KEY.get();
        return Texts.trimToDefault(tenantKey, DEFAULT_TENANT_KEY);
    }

    public static void clear() {
        TENANT_KEY.remove();
    }
}
