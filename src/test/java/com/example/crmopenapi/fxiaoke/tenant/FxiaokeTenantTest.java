package com.example.crmopenapi.fxiaoke.tenant;

import com.example.crmopenapi.fxiaoke.config.FxiaokeOpenApiProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FxiaokeTenantTest {

    @AfterEach
    void clearTenantContext() {
        FxiaokeTenantContext.clear();
    }

    @Test
    void tenantContextDefaultsAndClearsThreadLocalValue() {
        assertThat(FxiaokeTenantContext.currentTenantKey()).isEqualTo(FxiaokeTenantContext.DEFAULT_TENANT_KEY);

        FxiaokeTenantContext.setTenantKey(" tenant-a ");

        assertThat(FxiaokeTenantContext.currentTenantKey()).isEqualTo("tenant-a");
        FxiaokeTenantContext.clear();
        assertThat(FxiaokeTenantContext.currentTenantKey()).isEqualTo(FxiaokeTenantContext.DEFAULT_TENANT_KEY);
    }

    @Test
    void credentialTrimsAndValidatesRequiredFields() {
        FxiaokeTenantCredential credential = new FxiaokeTenantCredential(
                " tenant ",
                " app ",
                " secret ",
                " code ",
                " user ");

        assertThat(credential.tenantKey()).isEqualTo("tenant");
        assertThat(credential.appId()).isEqualTo("app");
        assertThat(credential.appSecret()).isEqualTo("secret");
        assertThat(credential.permanentCode()).isEqualTo("code");
        assertThat(credential.fsUserId()).isEqualTo("user");
        assertThatThrownBy(() -> new FxiaokeTenantCredential("t", " ", "secret", "code", "user"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void propertyBasedResolverBuildsCredentialFromProperties() {
        FxiaokeOpenApiProperties properties = new FxiaokeOpenApiProperties();
        properties.setAppId("app");
        properties.setAppSecret("secret");
        properties.setPermanentCode("code");
        properties.setFsUserId("user");
        PropertyBasedFxiaokeTenantCredentialResolver resolver =
                new PropertyBasedFxiaokeTenantCredentialResolver(properties);

        FxiaokeTenantCredential credential = resolver.resolve("tenant-a");

        assertThat(credential.tenantKey()).isEqualTo("tenant-a");
        assertThat(credential.appId()).isEqualTo("app");
        assertThat(resolver.activeCredentials()).hasSize(1);
    }
}
