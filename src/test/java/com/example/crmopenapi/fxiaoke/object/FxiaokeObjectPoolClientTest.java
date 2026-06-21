package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.client.FxiaokeApiClient;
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

class FxiaokeObjectPoolClientTest {

    @Test
    void removeRequestUsesOfficialHighSeaPayloadShape() {
        FxiaokePoolRemoveRequest request = new FxiaokePoolRemoveRequest(
                FxiaokePoolObjectApiName.ACCOUNT,
                "pool-1",
                List.of("id-1"),
                "1000",
                false);

        Map<String, Object> data = asMap(request.toPayload().get("data"));

        assertThat(data)
                .containsEntry("owner", "1000")
                .containsEntry("objectPoolId", "pool-1")
                .containsEntry("apiName", "AccountObj")
                .containsEntry("isKeepOwner", false)
                .containsEntry("objectIDs", List.of("id-1"));
        assertThat(data).doesNotContainKey("objectIds");
        assertThatThrownBy(() -> new FxiaokePoolRemoveRequest(
                FxiaokePoolObjectApiName.ACCOUNT,
                "pool-1",
                List.of("id-1"),
                null,
                false)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void chooseAndReturnRequestsSupportLeadPoolShape() {
        FxiaokePoolChooseRequest choose = new FxiaokePoolChooseRequest(
                FxiaokePoolObjectApiName.LEADS,
                List.of("lead-1"));
        FxiaokePoolReturnRequest returnRequest = new FxiaokePoolReturnRequest(
                FxiaokePoolObjectApiName.LEADS,
                "pool-2",
                List.of("lead-1"),
                "other",
                "bad lead");

        assertThat(asMap(choose.toPayload().get("data")))
                .containsEntry("apiName", "LeadsObj")
                .containsEntry("objectIds", List.of("lead-1"));
        assertThat(asMap(returnRequest.toPayload().get("data")))
                .containsEntry("objectPoolId", "pool-2")
                .containsEntry("apiName", "LeadsObj")
                .containsEntry("objectIds", List.of("lead-1"))
                .containsEntry("backReason", "other")
                .containsEntry("backReason__o", "bad lead");
        assertThatThrownBy(() -> FxiaokePoolObjectApiName.from(FxiaokePresetObjectApiName.PRODUCT))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void poolClientDelegatesToOfficialActionPaths() {
        FxiaokeApiClient apiClient = mock(FxiaokeApiClient.class);
        FxiaokeObjectPoolClient client = new FxiaokeObjectPoolClient(apiClient);
        ArgumentCaptor<Map<String, Object>> payloadCaptor = ArgumentCaptor.forClass(Map.class);

        client.removeAccountFromHighSea("pool-1", List.of("account-1"), "1000", false);
        client.chooseLeads(List.of("lead-1"));
        client.returnLeadsToPool("pool-2", List.of("lead-1"), "0", null);

        verify(apiClient).post(eq(FxiaokeObjectApiPaths.PRESET_POOL_REMOVE), payloadCaptor.capture(),
                any(ParameterizedTypeReference.class));
        assertThat(asMap(payloadCaptor.getValue().get("data")))
                .containsEntry("apiName", "AccountObj")
                .containsEntry("objectIDs", List.of("account-1"));
        verify(apiClient).post(eq(FxiaokeObjectApiPaths.PRESET_POOL_CHOOSE), any(),
                any(ParameterizedTypeReference.class));
        verify(apiClient).post(eq(FxiaokeObjectApiPaths.PRESET_POOL_RETURN), any(),
                any(ParameterizedTypeReference.class));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        return (Map<String, Object>) value;
    }
}
