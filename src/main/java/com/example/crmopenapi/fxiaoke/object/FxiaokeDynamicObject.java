package com.example.crmopenapi.fxiaoke.object;

import java.util.Map;

public interface FxiaokeDynamicObject {

    String dataId();

    Map<String, Object> fields();

    default Map<String, Object> details() {
        return Map.of();
    }
}
