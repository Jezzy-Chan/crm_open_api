package com.example.crmopenapi.fxiaoke.approval;

import java.util.Map;

public interface FxiaokeApprovalClient {

    Map<String, Object> queryInstance(String instanceId, boolean includeNull);

    Map<String, Object> queryTask(String taskId, boolean includeNull);

    void executeAction(FxiaokeApprovalActionRequest request);

    void rejectToNode(FxiaokeRejectToNodeRequest request);

    default void agree(String taskId, String opinion) {
        executeAction(new FxiaokeApprovalActionRequest(taskId, FxiaokeApprovalActionType.AGREE, opinion));
    }

    default void reject(String taskId, String opinion) {
        executeAction(new FxiaokeApprovalActionRequest(taskId, FxiaokeApprovalActionType.REJECT, opinion));
    }
}
