package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.client.FxiaokeApiClient;
import com.example.crmopenapi.fxiaoke.tenant.FxiaokeTenantCredential;
import com.example.crmopenapi.fxiaoke.tenant.FxiaokeTenantCredentialResolver;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FxiaokeObjectDescribeClientTest {

    @Test
    void describeClientDelegatesToOfficialObjectDescribePath() {
        FxiaokeApiClient apiClient = mock(FxiaokeApiClient.class);
        FxiaokeObjectDescribeClient client = new FxiaokeObjectDescribeClient(apiClient);
        when(apiClient.postForData(eq(FxiaokeObjectApiPaths.OBJECT_DESCRIBE), any(), any(ParameterizedTypeReference.class)))
                .thenReturn(Map.of(
                        "describe", Map.of(
                                "api_name", "ProductObj",
                                "fields", Map.of("name", Map.of(
                                        "api_name", "name",
                                        "label", "Name",
                                        "type", "text",
                                        "is_required", true,
                                        "is_active", true,
                                        "define_type", "package")))));

        FxiaokeObjectDescribe describe = client.describe(
                FxiaokeObjectRef.preset(FxiaokePresetObjectApiName.PRODUCT),
                FxiaokeObjectDescribeOptions.withConvertUserId());

        assertThat(describe.apiName()).isEqualTo("ProductObj");
        assertThat(describe.requiredCreateFields())
                .extracting(FxiaokeObjectFieldDescribe::apiName)
                .containsExactly("name");
        verify(apiClient).postForData(eq(FxiaokeObjectApiPaths.OBJECT_DESCRIBE), any(),
                any(ParameterizedTypeReference.class));
    }

    @Test
    void listObjectsParsesOfficialObjectListShape() {
        FxiaokeApiClient apiClient = mock(FxiaokeApiClient.class);
        FxiaokeObjectDescribeClient client = new FxiaokeObjectDescribeClient(apiClient);
        when(apiClient.postForData(eq(FxiaokeObjectApiPaths.OBJECT_LIST), any(), any(ParameterizedTypeReference.class)))
                .thenReturn(Map.of("objects", List.of(Map.of(
                        "describeApiName", "AccountObj",
                        "describeDisplayName", "Account",
                        "defineType", "package",
                        "isActive", true))));

        List<FxiaokeObjectSummary> objects = client.listObjects(true);

        assertThat(objects).hasSize(1);
        assertThat(objects.get(0).apiName()).isEqualTo("AccountObj");
        assertThat(objects.get(0).active()).isTrue();
    }

    @Test
    void createFieldValidatorReportsMissingRequiredFieldsWithoutDefaults() {
        FxiaokeObjectDescribeClient describeClient = mock(FxiaokeObjectDescribeClient.class);
        FxiaokeCreateFieldValidator validator = new FxiaokeCreateFieldValidator(describeClient);
        FxiaokeObjectRef objectRef = FxiaokeObjectRef.preset(FxiaokePresetObjectApiName.PRODUCT);
        when(describeClient.describe(eq(objectRef), any()))
                .thenReturn(new FxiaokeObjectDescribe(
                        "ProductObj",
                        "Product",
                        Map.of(
                                "name", new FxiaokeObjectFieldDescribe(
                                        "name", "Name", "text", true, true, "package", null, Map.of()),
                                "code", new FxiaokeObjectFieldDescribe(
                                        "code", "Code", "text", true, true, "package", "auto", Map.of())),
                        Map.of("describe", Map.of("api_name", "ProductObj"))));

        FxiaokeCreateFieldValidationResult result = validator.validate(objectRef, FxiaokeObjectMutation.of(Map.of()));

        assertThat(result.valid()).isFalse();
        assertThat(result.missingFieldApiNames()).containsExactly("name");
        assertThatThrownBy(() -> validator.validateOrThrow(objectRef, FxiaokeObjectMutation.of(Map.of())))
                .isInstanceOf(FxiaokeCreateFieldValidationException.class)
                .hasMessageContaining("name");
    }

    @Test
    void mutationFieldValidatorRejectsMissingUnknownAndInactiveFields() {
        FxiaokeObjectDescribeClient describeClient = mock(FxiaokeObjectDescribeClient.class);
        FxiaokeMutationFieldValidator validator = new FxiaokeMutationFieldValidator(describeClient);
        FxiaokeObjectRef objectRef = FxiaokeObjectRef.preset(FxiaokePresetObjectApiName.PRODUCT);
        when(describeClient.describe(eq(objectRef), any()))
                .thenReturn(new FxiaokeObjectDescribe(
                        "ProductObj",
                        "Product",
                        Map.of(
                                "name", new FxiaokeObjectFieldDescribe(
                                        "name", "Name", "text", true, true, "package", null, Map.of()),
                                "disabled_field", new FxiaokeObjectFieldDescribe(
                                        "disabled_field", "Disabled", "text", false, false, "package", null, Map.of())),
                        Map.of("describe", Map.of("api_name", "ProductObj"))));

        FxiaokeMutationFieldValidationResult createResult = validator.validateCreate(
                objectRef,
                FxiaokeObjectMutation.of(Map.of("disabled_field", "x", "ghost", "y")));
        FxiaokeMutationFieldValidationResult updateResult = validator.validateUpdate(
                objectRef,
                FxiaokeObjectMutation.of(Map.of("disabled_field", "x")));

        assertThat(createResult.valid()).isFalse();
        assertThat(createResult.missingFieldApiNames()).containsExactly("name");
        assertThat(createResult.unknownFields()).containsExactly("ghost");
        assertThat(createResult.inactiveFieldApiNames()).containsExactly("disabled_field");
        assertThat(updateResult.missingFieldApiNames()).isEmpty();
        assertThat(updateResult.inactiveFieldApiNames()).containsExactly("disabled_field");
    }

    @Test
    void mutationFieldValidatorRejectsUnknownAndDisabledOptionValues() {
        FxiaokeObjectDescribeClient describeClient = mock(FxiaokeObjectDescribeClient.class);
        FxiaokeMutationFieldValidator validator = new FxiaokeMutationFieldValidator(describeClient);
        FxiaokeObjectRef objectRef = FxiaokeObjectRef.preset(FxiaokePresetObjectApiName.PRODUCT);
        FxiaokeObjectDescribe describe = new FxiaokeObjectDescribe(
                "ProductObj",
                "Product",
                Map.of(
                        "status", FxiaokeObjectFieldDescribe.from("status", Map.of(
                                "api_name", "status",
                                "label", "Status",
                                "type", "select_one",
                                "is_active", true,
                                "options", List.of(
                                        Map.of("label", "Enabled", "value", "enabled"),
                                        Map.of("label", "Disabled", "value", "disabled", "not_usable", true)))),
                        "tags", FxiaokeObjectFieldDescribe.from("tags", Map.of(
                                "api_name", "tags",
                                "label", "Tags",
                                "type", "select_many",
                                "is_active", true,
                                "options", List.of(
                                        Map.of("label", "A", "value", "a"),
                                        Map.of("label", "B", "value", "b"))))),
                Map.of("describe", Map.of("api_name", "ProductObj")));
        when(describeClient.describe(eq(objectRef), any())).thenReturn(describe);

        FxiaokeMutationFieldValidationResult invalid = validator.validateUpdate(
                objectRef,
                FxiaokeObjectMutation.of(Map.of(
                        "status", "disabled",
                        "tags", List.of("a", "missing"))));
        FxiaokeMutationFieldValidationResult valid = validator.validateUpdate(
                objectRef,
                FxiaokeObjectMutation.of(Map.of(
                        "status", "enabled",
                        "tags", new String[]{"a", "b"})));

        assertThat(invalid.valid()).isFalse();
        assertThat(invalid.optionViolations()).hasSize(2);
        assertThat(invalid.optionViolationSummaries())
                .anySatisfy(summary -> assertThat(summary).contains("status", "disabled", "enabled"))
                .anySatisfy(summary -> assertThat(summary).contains("tags", "missing", "a", "b"));
        assertThat(valid.valid()).isTrue();
        assertThatThrownBy(() -> validator.validateUpdateOrThrow(
                objectRef,
                FxiaokeObjectMutation.of(Map.of("status", "missing"))))
                .isInstanceOf(FxiaokeMutationFieldValidationException.class)
                .hasMessageContaining("optionViolations");
    }

    @Test
    void mutationFieldValidatorValidatesDetailObjectRowsWithoutRequiredCreateFields() {
        FxiaokeObjectDescribeClient describeClient = mock(FxiaokeObjectDescribeClient.class);
        FxiaokeMutationFieldValidator validator = new FxiaokeMutationFieldValidator(describeClient);
        FxiaokeObjectRef objectRef = FxiaokeObjectRef.preset(FxiaokePresetObjectApiName.PRODUCT);
        FxiaokeObjectRef detailRef = FxiaokeObjectRef.custom("DetailObj__c");
        when(describeClient.describe(eq(objectRef), any()))
                .thenReturn(new FxiaokeObjectDescribe(
                        "ProductObj",
                        "Product",
                        Map.of("name", new FxiaokeObjectFieldDescribe(
                                "name", "Name", "text", false, true, "package", null, Map.of())),
                        Map.of("describe", Map.of("api_name", "ProductObj"))));
        when(describeClient.describe(eq(detailRef), any()))
                .thenReturn(new FxiaokeObjectDescribe(
                        "DetailObj__c",
                        "Detail",
                        Map.of(
                                "required_by_describe", new FxiaokeObjectFieldDescribe(
                                        "required_by_describe", "Required", "text", true, true, "package", null, Map.of()),
                                "kind", FxiaokeObjectFieldDescribe.from("kind", Map.of(
                                        "api_name", "kind",
                                        "label", "Kind",
                                        "type", "select_one",
                                        "is_active", true,
                                        "options", List.of(Map.of("label", "A", "value", "a")))),
                                "disabled_field", new FxiaokeObjectFieldDescribe(
                                        "disabled_field", "Disabled", "text", false, false, "package", null, Map.of())),
                        Map.of("describe", Map.of("api_name", "DetailObj__c"))));

        FxiaokeMutationFieldValidationResult result = validator.validateCreate(
                objectRef,
                        FxiaokeObjectMutation.of(
                        Map.of("name", "Product"),
                        Map.of("DetailObj__c", List.of(Map.of(
                                "kind", "bad",
                                "disabled_field", "x",
                                "ghost", "y"), Map.of(
                                "kind", "a")))));

        assertThat(result.valid()).isFalse();
        assertThat(result.missingFieldApiNames()).isEmpty();
        assertThat(result.detailResults()).hasSize(2);
        assertThat(result.detailViolationSummaries().get(0))
                .contains("DetailObj__c[0]", "unknown=[ghost]", "inactive=[disabled_field]", "kind");
        assertThat(result.detailViolationSummaries().get(0))
                .doesNotContain("required_by_describe");
        verify(describeClient, times(1)).describe(eq(detailRef), any());
    }

    @Test
    void presetDescribeServiceRefreshesOnlyEnabledPresetObjects() {
        FxiaokeObjectDescribeClient describeClient = mock(FxiaokeObjectDescribeClient.class);
        FxiaokeLegacyObjectDescribeClient legacyClient = mock(FxiaokeLegacyObjectDescribeClient.class);
        FxiaokePresetObjectDescribeService service = new FxiaokePresetObjectDescribeService(
                describeClient,
                legacyClient,
                tenantResolver("tenant-a"));
        FxiaokeObjectDescribeCredential credential = new FxiaokeObjectDescribeCredential("token", "corp", "user");
        when(legacyClient.listObjects(eq(credential), eq(true))).thenReturn(List.of(
                new FxiaokeObjectSummary("ProductObj", "Product", "package", true, Map.of()),
                new FxiaokeObjectSummary("TenantOnly__c", "TenantOnly", "custom", true, Map.of())));
        when(legacyClient.describe(eq(credential), eq("ProductObj"), any()))
                .thenReturn(new FxiaokeObjectDescribe(
                        "ProductObj",
                        "Product",
                        Map.of(),
                        Map.of("describe", Map.of("api_name", "ProductObj"))));

        Map<FxiaokePresetObjectApiName, FxiaokeObjectDescribe> describes = service.refreshEnabledPresetDescribes(
                credential,
                new FxiaokeObjectDescribeBatchOptions(true, true, java.time.Duration.ZERO));

        assertThat(describes).containsOnlyKeys(FxiaokePresetObjectApiName.PRODUCT);
        verify(legacyClient).describe(eq(credential), eq("ProductObj"), any());
    }

    @Test
    void presetDescribeServiceCachesTokenDescribesPerTenantAndOptions() {
        FxiaokeObjectDescribeClient describeClient = mock(FxiaokeObjectDescribeClient.class);
        FxiaokeLegacyObjectDescribeClient legacyClient = mock(FxiaokeLegacyObjectDescribeClient.class);
        AtomicReference<String> tenantKey = new AtomicReference<>("tenant-a");
        FxiaokePresetObjectDescribeService service = new FxiaokePresetObjectDescribeService(
                describeClient,
                legacyClient,
                tenantResolver(tenantKey));
        FxiaokeObjectDescribe tenantADefault = describeWithDisplayName("Tenant A default");
        FxiaokeObjectDescribe tenantAConverted = describeWithDisplayName("Tenant A converted");
        FxiaokeObjectDescribe tenantBDefault = describeWithDisplayName("Tenant B default");
        when(describeClient.describe(eq(FxiaokeObjectRef.preset(FxiaokePresetObjectApiName.PRODUCT)), any()))
                .thenReturn(tenantADefault, tenantAConverted, tenantBDefault);

        FxiaokeObjectDescribe first = service.describe(FxiaokePresetObjectApiName.PRODUCT);
        FxiaokeObjectDescribe cached = service.describe(FxiaokePresetObjectApiName.PRODUCT);
        FxiaokeObjectDescribe converted = service.describe(
                FxiaokePresetObjectApiName.PRODUCT,
                FxiaokeObjectDescribeOptions.withConvertUserId());
        tenantKey.set("tenant-b");
        FxiaokeObjectDescribe otherTenant = service.describe(FxiaokePresetObjectApiName.PRODUCT);

        assertThat(first.displayName()).isEqualTo("Tenant A default");
        assertThat(cached).isSameAs(first);
        assertThat(converted.displayName()).isEqualTo("Tenant A converted");
        assertThat(otherTenant.displayName()).isEqualTo("Tenant B default");
        verify(describeClient, times(3))
                .describe(eq(FxiaokeObjectRef.preset(FxiaokePresetObjectApiName.PRODUCT)), any());
    }

    private FxiaokeTenantCredentialResolver tenantResolver(String tenantKey) {
        return tenantResolver(new AtomicReference<>(tenantKey));
    }

    private FxiaokeTenantCredentialResolver tenantResolver(AtomicReference<String> tenantKey) {
        return new FxiaokeTenantCredentialResolver() {
            @Override
            public FxiaokeTenantCredential resolve(String ignored) {
                return credential();
            }

            @Override
            public FxiaokeTenantCredential resolveCurrent() {
                return credential();
            }

            private FxiaokeTenantCredential credential() {
                return new FxiaokeTenantCredential(tenantKey.get(), "app", "secret", "code", "user");
            }
        };
    }

    private FxiaokeObjectDescribe describeWithDisplayName(String displayName) {
        return new FxiaokeObjectDescribe(
                "ProductObj",
                displayName,
                Map.of(),
                Map.of("describe", Map.of("api_name", "ProductObj")));
    }
}
