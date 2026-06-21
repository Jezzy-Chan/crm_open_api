package com.example.crmopenapi.fxiaoke.approval;

import com.example.crmopenapi.fxiaoke.client.FxiaokeApiClient;
import com.example.crmopenapi.fxiaoke.client.FxiaokeResponse;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectGateway;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectRef;
import com.example.crmopenapi.fxiaoke.object.FxiaokeProcessObjectApiName;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class DefaultFxiaokeApprovalClient implements FxiaokeApprovalClient {

    private static final Logger log = LoggerFactory.getLogger(DefaultFxiaokeApprovalClient.class);

    private static final ParameterizedTypeReference<FxiaokeResponse<Map<String, Object>>> MAP_RESPONSE =
            new ParameterizedTypeReference<>() {
            };

    private final FxiaokeObjectGateway objectGateway;
    private final FxiaokeApiClient apiClient;

    public DefaultFxiaokeApprovalClient(FxiaokeObjectGateway objectGateway,
                                        FxiaokeApiClient apiClient) {
        this.objectGateway = objectGateway;
        this.apiClient = apiClient;
    }

    @Override
    public Map<String, Object> queryInstance(String instanceId, boolean includeNull) {
        return objectGateway.getDetail(
                FxiaokeObjectRef.preset(FxiaokeProcessObjectApiName.PROCESS_INSTANCE.apiName()),
                instanceId,
                includeNull);
    }

    @Override
    public Map<String, Object> queryTask(String taskId, boolean includeNull) {
        return objectGateway.getDetail(
                FxiaokeObjectRef.preset(FxiaokeProcessObjectApiName.APPROVAL_TASK.apiName()),
                taskId,
                includeNull);
    }

    @Override
    public void executeAction(FxiaokeApprovalActionRequest request) {
        apiClient.post(FxiaokeApprovalApiPaths.ACTION, request.toPayload(), MAP_RESPONSE);
        log.info("fxiaoke approval action executed taskId={} actionType={}",
                request.taskId(), request.actionType().apiValue());
    }

    @Override
    public void rejectToNode(FxiaokeRejectToNodeRequest request) {
        /*
         * Reject-to-node is deliberately isolated from the normal agree/reject path because
         * tenants often have node-level validation and version differences. Keeping its endpoint
         * and payload in one ACL method prevents workflow parameters from leaking upstream.
         */
        apiClient.post(FxiaokeApprovalApiPaths.REJECT_TO_NODE, request.toPayload(), MAP_RESPONSE);
        log.info("fxiaoke approval reject to node executed taskId={} nodeId={}",
                request.taskId(), request.nodeId());
    }
}
