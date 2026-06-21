package com.example.crmopenapi.fxiaoke.object;

import java.util.Map;

public interface FxiaokeObjectCodec<T> {

    FxiaokeObjectMutation toMutation(T source);

    T fromDetail(Map<String, Object> detail);
}
