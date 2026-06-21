package com.example.crmopenapi.fxiaoke.object;

public record FxiaokeUpdateOptions(
        boolean triggerWorkFlow,
        boolean triggerApprovalFlow,
        boolean skipDataStatusValidate,
        FxiaokeOptionInfo optionInfo
) {

    public FxiaokeUpdateOptions(boolean triggerWorkFlow,
                                boolean triggerApprovalFlow,
                                boolean skipDataStatusValidate) {
        this(triggerWorkFlow, triggerApprovalFlow, skipDataStatusValidate, FxiaokeOptionInfo.defaults());
    }

    public FxiaokeUpdateOptions {
        optionInfo = optionInfo == null ? FxiaokeOptionInfo.defaults() : optionInfo;
    }

    public static FxiaokeUpdateOptions defaults() {
        return new FxiaokeUpdateOptions(true, true, false, FxiaokeOptionInfo.defaults());
    }
}
