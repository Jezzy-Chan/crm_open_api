package com.example.crmopenapi.fxiaoke.object;

import java.util.Objects;

public enum FxiaokePoolObjectApiName {
    ACCOUNT(FxiaokePresetObjectApiName.ACCOUNT),
    LEADS(FxiaokePresetObjectApiName.LEADS);

    private final FxiaokePresetObjectApiName presetObjectApiName;

    FxiaokePoolObjectApiName(FxiaokePresetObjectApiName presetObjectApiName) {
        this.presetObjectApiName = presetObjectApiName;
    }

    public String apiName() {
        return presetObjectApiName.apiName();
    }

    public FxiaokePresetObjectApiName presetObjectApiName() {
        return presetObjectApiName;
    }

    public static FxiaokePoolObjectApiName from(FxiaokePresetObjectApiName presetObjectApiName) {
        Objects.requireNonNull(presetObjectApiName, "presetObjectApiName must not be null");
        if (presetObjectApiName == FxiaokePresetObjectApiName.ACCOUNT) {
            return ACCOUNT;
        }
        if (presetObjectApiName == FxiaokePresetObjectApiName.LEADS) {
            return LEADS;
        }
        throw new IllegalArgumentException("pool operation only supports AccountObj and LeadsObj");
    }
}
