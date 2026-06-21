package com.example.crmopenapi.fxiaoke.object;

import java.util.LinkedHashMap;
import java.util.Map;

public record FxiaokeOptionInfo(
        boolean skipFuncValidate,
        boolean duplicateSearch,
        boolean useValidationRule
) {

    public static FxiaokeOptionInfo defaults() {
        return new FxiaokeOptionInfo(false, true, true);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> optionInfo = new LinkedHashMap<>();
        optionInfo.put("skipFuncValidate", skipFuncValidate);
        optionInfo.put("isDuplicateSearch", duplicateSearch);
        optionInfo.put("useValidationRule", useValidationRule);
        return optionInfo;
    }
}
