package com.example.crmopenapi.fxiaoke.object;

public record FxiaokeObjectQueryRequest(
        FxiaokeSearchQueryInfo queryInfo,
        boolean includeNull,
        boolean findExplicitTotalNum,
        boolean includeDetails
) {

    public FxiaokeObjectQueryRequest(FxiaokeSearchQueryInfo queryInfo,
                                     boolean includeNull,
                                     boolean findExplicitTotalNum) {
        this(queryInfo, includeNull, findExplicitTotalNum, true);
    }

    public static FxiaokeObjectQueryRequest firstPage(int limit) {
        return new FxiaokeObjectQueryRequest(FxiaokeSearchQueryInfo.firstPage(limit), false, true, true);
    }

    public FxiaokeObjectQueryRequest withoutDetails() {
        return new FxiaokeObjectQueryRequest(queryInfo, includeNull, findExplicitTotalNum, false);
    }
}
