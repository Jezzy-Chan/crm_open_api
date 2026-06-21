package com.example.crmopenapi.fxiaoke.approval;

import com.example.crmopenapi.fxiaoke.common.Texts;

import java.util.LinkedHashMap;
import java.util.Map;

public record FxiaokeApprovalActionRequest(
        String taskId,
        FxiaokeApprovalActionType actionType,
        String opinion
) {

    public FxiaokeApprovalActionRequest {
        taskId = Texts.requireText(taskId, "taskId");
        if (actionType == null) {
            throw new IllegalArgumentException("actionType must not be null");
        }
        opinion = Texts.trimToEmpty(opinion);
    }

    public Map<String, Object> toPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("taskId", taskId);
        payload.put("actionType", actionType.apiValue());
        payload.put("opinion", opinion);
        return payload;
    }
}
