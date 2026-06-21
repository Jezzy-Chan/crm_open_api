package com.example.crmopenapi.fxiaoke.object;

public record FxiaokeObjectDescribeOptions(
        boolean includeNull,
        boolean includeDetail,
        boolean convertUserId
) {

    public static FxiaokeObjectDescribeOptions defaults() {
        return new FxiaokeObjectDescribeOptions(true, true, false);
    }

    public static FxiaokeObjectDescribeOptions withConvertUserId() {
        return new FxiaokeObjectDescribeOptions(true, true, true);
    }
}
