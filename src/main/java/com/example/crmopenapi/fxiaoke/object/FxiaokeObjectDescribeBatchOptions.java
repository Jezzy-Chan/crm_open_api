package com.example.crmopenapi.fxiaoke.object;

import java.time.Duration;

public record FxiaokeObjectDescribeBatchOptions(
        boolean includeNull,
        boolean includeDetail,
        Duration requestInterval
) {

    public FxiaokeObjectDescribeBatchOptions {
        requestInterval = requestInterval == null ? Duration.ofMillis(250) : requestInterval;
        if (requestInterval.isNegative()) {
            throw new IllegalArgumentException("requestInterval must not be negative");
        }
    }

    public static FxiaokeObjectDescribeBatchOptions defaults() {
        return new FxiaokeObjectDescribeBatchOptions(true, true, Duration.ofMillis(250));
    }

    public FxiaokeObjectDescribeOptions describeOptions() {
        return new FxiaokeObjectDescribeOptions(includeNull, includeDetail, false);
    }
}
