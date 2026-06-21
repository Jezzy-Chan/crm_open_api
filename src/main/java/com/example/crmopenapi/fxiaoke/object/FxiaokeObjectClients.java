package com.example.crmopenapi.fxiaoke.object;

public interface FxiaokeObjectClients {

    FxiaokeObjectClient<FxiaokeMapObject> byRef(FxiaokeObjectRef objectRef);

    FxiaokeObjectClient<FxiaokeMapObject> preset(FxiaokePresetObjectApiName apiName);
}
