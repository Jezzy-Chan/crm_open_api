package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.Texts;

import java.util.LinkedHashMap;
import java.util.Map;

public final class FxiaokeObjectDescribePayloadFactory {

    private FxiaokeObjectDescribePayloadFactory() {
    }

    public static Map<String, Object> describe(String objectApiName, FxiaokeObjectDescribeOptions options) {
        String safeObjectApiName = Texts.requireText(objectApiName, "objectApiName");
        FxiaokeObjectDescribeOptions safeOptions = options == null
                ? FxiaokeObjectDescribeOptions.defaults()
                : options;

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("apiName", safeObjectApiName);

        Map<String, Object> request = new LinkedHashMap<>();
        request.put("includeNull", safeOptions.includeNull());
        request.put("includeDetail", safeOptions.includeDetail());
        if (safeOptions.convertUserId()) {
            request.put("convertUserId", true);
        }
        request.put("data", data);
        return request;
    }

    public static Map<String, Object> list(boolean includeNull) {
        return Map.of("includeNull", includeNull);
    }

    public static Map<String, Object> legacyDescribe(FxiaokeObjectDescribeCredential credential,
                                                     String objectApiName,
                                                     FxiaokeObjectDescribeOptions options) {
        String safeObjectApiName = Texts.requireText(objectApiName, "objectApiName");
        FxiaokeObjectDescribeOptions safeOptions = options == null
                ? FxiaokeObjectDescribeOptions.defaults()
                : options;

        Map<String, Object> request = legacyBase(credential);
        request.put("includeNull", safeOptions.includeNull());
        request.put("includeDetail", safeOptions.includeDetail());
        request.put("apiName", safeObjectApiName);
        return request;
    }

    public static Map<String, Object> legacyList(FxiaokeObjectDescribeCredential credential, boolean includeNull) {
        Map<String, Object> request = legacyBase(credential);
        request.put("includeNull", includeNull);
        return request;
    }

    private static Map<String, Object> legacyBase(FxiaokeObjectDescribeCredential credential) {
        if (credential == null) {
            throw new IllegalArgumentException("credential must not be null");
        }
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("corpAccessToken", credential.corpAccessToken());
        request.put("corpId", credential.corpId());
        request.put("currentOpenUserId", credential.currentOpenUserId());
        return request;
    }
}
