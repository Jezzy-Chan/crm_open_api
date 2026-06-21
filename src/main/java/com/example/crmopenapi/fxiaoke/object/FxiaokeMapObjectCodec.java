package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.ImmutableCopies;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class FxiaokeMapObjectCodec implements FxiaokeObjectCodec<FxiaokeMapObject> {

    @Override
    public FxiaokeObjectMutation toMutation(FxiaokeMapObject source) {
        if (source == null) {
            throw new IllegalArgumentException("source object must not be null");
        }
        return new FxiaokeObjectMutation(source.fields(), source.details());
    }

    @Override
    public FxiaokeMapObject fromDetail(Map<String, Object> detail) {
        Map<String, Object> fields = unwrapObjectData(detail);
        Object id = fields.getOrDefault("_id", fields.get("objectDataId"));
        return new FxiaokeMapObject(id == null ? null : String.valueOf(id), fields, unwrapDetails(detail));
    }

    private Map<String, Object> unwrapObjectData(Map<String, Object> detail) {
        if (detail == null) {
            return Map.of();
        }
        Object objectData = detail.get("object_data");
        if (objectData instanceof Map<?, ?> map) {
            return ImmutableCopies.stringObjectMap(map);
        }
        Object camelObjectData = detail.get("objectData");
        if (camelObjectData instanceof Map<?, ?> map) {
            return ImmutableCopies.stringObjectMap(map);
        }
        return ImmutableCopies.stringObjectMap(detail);
    }

    private Map<String, Object> unwrapDetails(Map<String, Object> detail) {
        if (detail == null) {
            return Map.of();
        }
        Object details = detail.get("details");
        if (details instanceof Map<?, ?> map) {
            return ImmutableCopies.stringObjectMap(map);
        }
        return Map.of();
    }
}
