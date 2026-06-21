package com.example.crmopenapi.logging;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

final class OperationResultSummary {

    private OperationResultSummary() {
    }

    static String summarize(Object result) {
        if (result == null) {
            return "null";
        }
        if (result instanceof Optional<?> optional) {
            return "Optional[present=" + optional.isPresent() + "]";
        }
        if (result instanceof Collection<?> collection) {
            return result.getClass().getSimpleName() + "[size=" + collection.size() + "]";
        }
        if (result instanceof Map<?, ?> map) {
            return result.getClass().getSimpleName() + "[size=" + map.size() + "]";
        }
        if (result instanceof Boolean || result instanceof Number || result.getClass().isEnum()) {
            return result.getClass().getSimpleName();
        }
        return result.getClass().getSimpleName();
    }
}
