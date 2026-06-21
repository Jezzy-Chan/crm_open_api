package com.example.crmopenapi.fxiaoke.object;

public enum FxiaokeProcessObjectApiName {
    APPROVAL_TASK("ApprovalTaskObj"),
    PROCESS_INSTANCE("ProcessInstanceObj"),
    PROCESS_TASK("ProcessTaskObj");

    private final String apiName;

    FxiaokeProcessObjectApiName(String apiName) {
        this.apiName = apiName;
    }

    public String apiName() {
        return apiName;
    }
}
