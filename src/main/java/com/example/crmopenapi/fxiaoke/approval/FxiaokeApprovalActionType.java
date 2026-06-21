package com.example.crmopenapi.fxiaoke.approval;

public enum FxiaokeApprovalActionType {
    AGREE("agree"),
    REJECT("reject");

    private final String apiValue;

    FxiaokeApprovalActionType(String apiValue) {
        this.apiValue = apiValue;
    }

    public String apiValue() {
        return apiValue;
    }
}
