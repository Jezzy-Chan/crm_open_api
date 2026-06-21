package com.example.crmopenapi.fxiaoke.object;

public record FxiaokeCreateOptions(
        boolean triggerWorkFlow,
        boolean triggerApprovalFlow,
        boolean hasSpecifyTime,
        boolean hasSpecifyCreatedBy,
        boolean includeDetailIds,
        FxiaokeOptionInfo optionInfo
) {

    public FxiaokeCreateOptions {
        optionInfo = optionInfo == null ? FxiaokeOptionInfo.defaults() : optionInfo;
    }

    public static FxiaokeCreateOptions defaults() {
        return new FxiaokeCreateOptions(true, true, false, false, true, FxiaokeOptionInfo.defaults());
    }
}
