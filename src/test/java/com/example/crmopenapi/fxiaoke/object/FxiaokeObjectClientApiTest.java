package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.client.FxiaokeApiClient;
import com.example.crmopenapi.fxiaoke.client.FxiaokeResponse;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.ParameterizedTypeReference;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FxiaokeObjectClientApiTest {

    @Test
    void objectRefValidatesPresetAndCustomApiNames() {
        assertThat(FxiaokeObjectRef.preset(" ProductObj ").apiName()).isEqualTo("ProductObj");
        assertThat(FxiaokeObjectRef.custom(" Custom__c ").apiName()).isEqualTo("Custom__c");
        assertThatThrownBy(() -> FxiaokeObjectRef.custom("CustomObj"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("__c");
        assertThatThrownBy(() -> FxiaokeObjectRef.preset((FxiaokePresetObjectApiName) null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void mapObjectCodecRoundTripsMutationAndDetailWrappers() {
        FxiaokeMapObjectCodec codec = new FxiaokeMapObjectCodec();
        FxiaokeMapObject object = new FxiaokeMapObject("id-1", Map.of("name", "a"), Map.of("Detail__c", "row"));

        FxiaokeObjectMutation mutation = codec.toMutation(object);
        FxiaokeMapObject fromSnake = codec.fromDetail(Map.of(
                "object_data", Map.of("_id", "id-2", "name", "b"),
                "details", Map.of("DetailObj", List.of(Map.of("qty", 1)))));
        FxiaokeMapObject fromCamel = codec.fromDetail(Map.of("objectData", Map.of("objectDataId", "id-3")));

        assertThat(mutation.fields()).containsEntry("name", "a");
        assertThat(mutation.details()).containsEntry("Detail__c", "row");
        assertThat(fromSnake.dataId()).isEqualTo("id-2");
        assertThat(fromSnake.fields()).containsEntry("name", "b");
        assertThat(fromSnake.details()).containsKey("DetailObj");
        assertThat(fromCamel.dataId()).isEqualTo("id-3");
        assertThatThrownBy(() -> codec.toMutation(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void objectGatewayUsesFamilyPathsAndBuildsWriteResults() {
        FxiaokeApiClient apiClient = mock(FxiaokeApiClient.class);
        FxiaokeObjectGateway gateway = new FxiaokeObjectGateway(apiClient);
        FxiaokeResponse<Map<String, Object>> response =
                new FxiaokeResponse<>("trace", 0, null, null, "data-1", Map.of("ok", true), "req");

        when(apiClient.post(eq(FxiaokeObjectApiPaths.PRESET_CREATE), any(), any(ParameterizedTypeReference.class)))
                .thenReturn(response);

        FxiaokeObjectWriteResult result = gateway.create(
                FxiaokeObjectRef.preset(FxiaokePresetObjectApiName.PRODUCT),
                FxiaokeObjectMutation.of(Map.of("name", "a")),
                null);

        assertThat(result.dataId()).isEqualTo("data-1");
        assertThat(result.data()).containsEntry("ok", true);
        assertThat(result.objectRef().apiName()).isEqualTo(FxiaokePresetObjectApiName.PRODUCT.apiName());
    }

    @Test
    void objectGatewayQueryAndLifecycleDelegateToApiClient() {
        FxiaokeApiClient apiClient = mock(FxiaokeApiClient.class);
        FxiaokeObjectGateway gateway = new FxiaokeObjectGateway(apiClient);

        when(apiClient.postForData(eq(FxiaokeObjectApiPaths.CUSTOM_QUERY), any(), any(ParameterizedTypeReference.class)))
                .thenReturn(Map.of("dataList", java.util.List.of(Map.of("_id", "id-1")), "total", 1));

        FxiaokeQueryResult result = gateway.queryList(
                FxiaokeObjectRef.custom("Customer__c"),
                null,
                false,
                true);
        gateway.delete(FxiaokeObjectRef.custom("Customer__c"), "id-1");

        assertThat(result.records()).hasSize(1);
        verify(apiClient).post(eq(FxiaokeObjectApiPaths.CUSTOM_DELETE), any(), any(ParameterizedTypeReference.class));
    }

    @Test
    void objectGatewayCanHydrateQueryRecordsWithDetailData() {
        FxiaokeApiClient apiClient = mock(FxiaokeApiClient.class);
        FxiaokeObjectGateway gateway = new FxiaokeObjectGateway(apiClient);
        FxiaokeObjectRef ref = FxiaokeObjectRef.preset(FxiaokePresetObjectApiName.PRODUCT);

        when(apiClient.postForData(eq(FxiaokeObjectApiPaths.PRESET_QUERY), any(), any(ParameterizedTypeReference.class)))
                .thenReturn(Map.of("dataList", List.of(Map.of("_id", "id-1", "name", "list")), "total", 1));
        when(apiClient.postForData(eq(FxiaokeObjectApiPaths.PRESET_GET), any(), any(ParameterizedTypeReference.class)))
                .thenReturn(Map.of(
                        "object_data", Map.of("_id", "id-1", "name", "detail"),
                        "details", Map.of("DetailObj", List.of(Map.of("qty", 2)))));

        FxiaokeQueryResult result = gateway.queryList(
                ref,
                FxiaokeSearchQueryInfo.firstPage(10),
                false,
                true,
                true);

        assertThat(result.records()).hasSize(1);
        assertThat(result.records().get(0))
                .containsEntry("_id", "id-1")
                .containsEntry("name", "detail")
                .containsKey("details");
        verify(apiClient).postForData(eq(FxiaokeObjectApiPaths.PRESET_GET), any(), any(ParameterizedTypeReference.class));
    }

    @Test
    void objectTemplateUsesCodecAndGateway() {
        FxiaokeObjectGateway gateway = mock(FxiaokeObjectGateway.class);
        FxiaokeObjectCodec<FxiaokeMapObject> codec = new FxiaokeMapObjectCodec();
        FxiaokeObjectRef ref = FxiaokeObjectRef.custom("Customer__c");
        FxiaokeObjectTemplate<FxiaokeMapObject> template = new FxiaokeObjectTemplate<>(ref, gateway, codec);
        FxiaokeObjectWriteResult writeResult = new FxiaokeObjectWriteResult("id-1", Map.of(), ref);

        when(gateway.create(eq(ref), any(), any())).thenReturn(writeResult);
        when(gateway.getDetail(eq(ref), eq("id-1"), eq(false)))
                .thenReturn(Map.of("object_data", Map.of("_id", "id-1", "name", "a")));

        assertThat(template.add(new FxiaokeObjectAddRequest<>(FxiaokeMapObject.of(Map.of("name", "a")), null)))
                .isSameAs(writeResult);
        assertThat(template.get("id-1", false).dataId()).isEqualTo("id-1");
        assertThat(template.objectRef()).isEqualTo(ref);
    }

    @Test
    void objectClientFactoryResolvesClientsThroughApplicationPort() {
        FxiaokeObjectGateway gateway = mock(FxiaokeObjectGateway.class);
        FxiaokeObjectClients objectClients = new FxiaokeObjectClientFactory(gateway, new FxiaokeMapObjectCodec());
        FxiaokeObjectRef customRef = FxiaokeObjectRef.custom("Customer__c");

        assertThat(objectClients.byRef(customRef).objectRef()).isEqualTo(customRef);
        assertThat(objectClients.preset(FxiaokePresetObjectApiName.PRODUCT).objectRef())
                .isEqualTo(FxiaokeObjectRef.preset(FxiaokePresetObjectApiName.PRODUCT));
    }

    @Test
    void presetAndCustomClientsDelegateToGatewayWithExpectedObjectRefs() {
        FxiaokeObjectGateway gateway = mock(FxiaokeObjectGateway.class);
        FxiaokePresetObjectClient presetClient = new FxiaokePresetObjectClient(gateway);
        FxiaokeCustomObjectClient customClient = new FxiaokeCustomObjectClient(gateway);
        ArgumentCaptor<FxiaokeObjectRef> refCaptor = ArgumentCaptor.forClass(FxiaokeObjectRef.class);

        presetClient.updateProduct("id-1", Map.of("name", "a"), null);
        customClient.invalidate("Customer__c", "id-2");

        verify(gateway).update(refCaptor.capture(), eq("id-1"), any(), any());
        assertThat(refCaptor.getValue().family()).isEqualTo(FxiaokeObjectFamily.PRESET);
        verify(gateway).invalidate(refCaptor.capture(), eq("id-2"));
        assertThat(refCaptor.getValue().family()).isEqualTo(FxiaokeObjectFamily.CUSTOM);
    }

    @Test
    void presetObjectEnumCoversOfficialSidebarObjectsAndSupportsLookup() {
        assertThat(FxiaokePresetObjectApiName.values()).hasSizeGreaterThan(200);
        assertThat(FxiaokePresetObjectApiName.fromApiName(" LeadsObj "))
                .contains(FxiaokePresetObjectApiName.LEADS);
        assertThat(FxiaokePresetObjectApiName.fromApiName("UnknownObj")).isEmpty();
    }
}
