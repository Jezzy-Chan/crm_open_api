package com.example.crmopenapi.fxiaoke.approval;

import com.example.crmopenapi.fxiaoke.common.Texts;

import java.util.LinkedHashMap;
import java.util.Map;

public record FxiaokeRejectToNodeRequest(
        String taskId,
        String nodeId,
        String opinion
) {

    public FxiaokeRejectToNodeRequest {
        taskId = Texts.requireText(taskId, "taskId");
        nodeId = Texts.requireText(nodeId, "nodeId");
        opinion = Texts.trimToEmpty(opinion);
    }

    public Map<String, Object> toPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("taskId", taskId);
        payload.put("nodeId", nodeId);
        payload.put("opinion", opinion);
        return payload;
    }
}
