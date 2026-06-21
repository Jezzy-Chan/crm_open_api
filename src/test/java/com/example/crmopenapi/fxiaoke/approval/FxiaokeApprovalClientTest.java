package com.example.crmopenapi.fxiaoke.approval;

import com.example.crmopenapi.fxiaoke.client.FxiaokeApiClient;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectGateway;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.ParameterizedTypeReference;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FxiaokeApprovalClientTest {

    @Test
    void actionRequestValidatesAndBuildsPayload() {
        FxiaokeApprovalActionRequest request = new FxiaokeApprovalActionRequest(
                " task-1 ",
                FxiaokeApprovalActionType.AGREE,
                " ok ");

        assertThat(request.toPayload())
                .containsEntry("taskId", "task-1")
                .containsEntry("actionType", FxiaokeApprovalActionType.AGREE.apiValue())
                .containsEntry("opinion", "ok");
        assertThatThrownBy(() -> new FxiaokeApprovalActionRequest(" ", FxiaokeApprovalActionType.AGREE, "ok"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FxiaokeApprovalActionRequest("task-1", null, "ok"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectToNodeRequestValidatesAndBuildsPayload() {
        FxiaokeRejectToNodeRequest request = new FxiaokeRejectToNodeRequest(" task-1 ", " node-1 ", null);

        assertThat(request.toPayload())
                .containsEntry("taskId", "task-1")
                .containsEntry("nodeId", "node-1")
                .containsEntry("opinion", "");
        assertThatThrownBy(() -> new FxiaokeRejectToNodeRequest(" ", "node", ""))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FxiaokeRejectToNodeRequest("task", " ", ""))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void defaultClientDelegatesQueryToObjectGateway() {
        FxiaokeObjectGateway gateway = mock(FxiaokeObjectGateway.class);
        FxiaokeApiClient apiClient = mock(FxiaokeApiClient.class);
        DefaultFxiaokeApprovalClient client = new DefaultFxiaokeApprovalClient(gateway, apiClient);

        when(gateway.getDetail(any(), eq("instance-1"), eq(true))).thenReturn(Map.of("id", "instance-1"));

        assertThat(client.queryInstance("instance-1", true)).containsEntry("id", "instance-1");
        verify(gateway).getDetail(any(), eq("instance-1"), eq(true));
    }

    @Test
    void defaultClientPostsActionPayloads() {
        FxiaokeObjectGateway gateway = mock(FxiaokeObjectGateway.class);
        FxiaokeApiClient apiClient = mock(FxiaokeApiClient.class);
        DefaultFxiaokeApprovalClient client = new DefaultFxiaokeApprovalClient(gateway, apiClient);
        ArgumentCaptor<Map<String, Object>> payloadCaptor = ArgumentCaptor.forClass(Map.class);

        client.executeAction(new FxiaokeApprovalActionRequest("task-1", FxiaokeApprovalActionType.REJECT, "no"));

        verify(apiClient).post(
                eq(FxiaokeApprovalApiPaths.ACTION),
                payloadCaptor.capture(),
                any(ParameterizedTypeReference.class));
        assertThat(payloadCaptor.getValue())
                .containsEntry("taskId", "task-1")
                .containsEntry("actionType", FxiaokeApprovalActionType.REJECT.apiValue())
                .containsEntry("opinion", "no");
    }

    @Test
    void defaultInterfaceMethodsCreateActionRequests() {
        java.util.List<FxiaokeApprovalActionRequest> captured = new java.util.ArrayList<>();
        FxiaokeApprovalClient client = new FxiaokeApprovalClient() {
            @Override
            public Map<String, Object> queryInstance(String instanceId, boolean includeNull) {
                return Map.of();
            }

            @Override
            public Map<String, Object> queryTask(String taskId, boolean includeNull) {
                return Map.of();
            }

            @Override
            public void executeAction(FxiaokeApprovalActionRequest request) {
                captured.add(request);
            }

            @Override
            public void rejectToNode(FxiaokeRejectToNodeRequest request) {
            }
        };

        client.agree("task-1", "ok");
        client.reject("task-2", "no");

        assertThat(captured).hasSize(2);
        assertThat(captured.get(0).actionType()).isEqualTo(FxiaokeApprovalActionType.AGREE);
        assertThat(captured.get(1).actionType()).isEqualTo(FxiaokeApprovalActionType.REJECT);
    }
}
