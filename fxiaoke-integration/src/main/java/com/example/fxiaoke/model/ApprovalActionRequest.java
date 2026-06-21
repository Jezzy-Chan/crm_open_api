package com.example.fxiaoke.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ApprovalActionRequest(
        @JsonProperty("actionType") String actionType,
        @JsonProperty("taskId") String taskId,
        @JsonProperty("opinion") String opinion
) {

    public static ApprovalActionRequest agree(String taskId, String opinion) {
        return new ApprovalActionRequest("agree", taskId, opinion);
    }

    public static ApprovalActionRequest reject(String taskId, String opinion) {
        return new ApprovalActionRequest("reject", taskId, opinion);
    }
}
