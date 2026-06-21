package com.example.crmopenapi.fxiaoke.object;

import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class FxiaokeObjectClientFactory implements FxiaokeObjectClients {

    private final FxiaokeObjectGateway objectGateway;
    private final FxiaokeMapObjectCodec mapObjectCodec;

    public FxiaokeObjectClientFactory(FxiaokeObjectGateway objectGateway,
                                      FxiaokeMapObjectCodec mapObjectCodec) {
        this.objectGateway = objectGateway;
        this.mapObjectCodec = mapObjectCodec;
    }

    @Override
    public FxiaokeObjectClient<FxiaokeMapObject> byRef(FxiaokeObjectRef objectRef) {
        Objects.requireNonNull(objectRef, "objectRef must not be null");
        if (objectRef.family() == FxiaokeObjectFamily.CUSTOM) {
            return custom(objectRef.apiName());
        }
        return preset(objectRef.apiName());
    }

    @Override
    public FxiaokeObjectClient<FxiaokeMapObject> preset(FxiaokePresetObjectApiName apiName) {
        return typed(FxiaokeObjectRef.preset(apiName), mapObjectCodec);
    }

    public FxiaokeObjectClient<FxiaokeMapObject> preset(String apiName) {
        return typed(FxiaokeObjectRef.preset(apiName), mapObjectCodec);
    }

    public FxiaokeObjectClient<FxiaokeMapObject> custom(String apiName) {
        return typed(FxiaokeObjectRef.custom(apiName), mapObjectCodec);
    }

    public <T> FxiaokeObjectClient<T> typed(FxiaokeObjectRef objectRef, FxiaokeObjectCodec<T> codec) {
        Objects.requireNonNull(objectRef, "objectRef must not be null");
        Objects.requireNonNull(codec, "codec must not be null");
        /*
         * Java erases T at runtime, so the template never tries to infer field mappings from T.
         * A codec is required at the boundary: it makes dynamic Field_xxx values explicit and keeps
         * one generic HTTP pipeline reusable for hundreds of tenant-specific objects.
         */
        return new FxiaokeObjectTemplate<>(objectRef, objectGateway, codec);
    }
}
