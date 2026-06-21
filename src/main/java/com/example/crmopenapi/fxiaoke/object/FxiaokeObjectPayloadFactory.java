package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.common.Texts;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class FxiaokeObjectPayloadFactory {

    private static final String DATA = "data";
    private static final String OBJECT_DATA = "object_data";
    private static final String DATA_OBJECT_API_NAME = "dataObjectApiName";

    private FxiaokeObjectPayloadFactory() {
    }

    public static Map<String, Object> create(String objectApiName,
                                             Map<String, Object> fields,
                                             FxiaokeCreateOptions options) {
        return create(objectApiName, FxiaokeObjectMutation.of(fields), options);
    }

    public static Map<String, Object> create(String objectApiName,
                                             FxiaokeObjectMutation mutation,
                                             FxiaokeCreateOptions options) {
        objectApiName = requireObjectApiName(objectApiName);
        FxiaokeCreateOptions safeOptions = options == null ? FxiaokeCreateOptions.defaults() : options;
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("triggerWorkFlow", safeOptions.triggerWorkFlow());
        request.put("triggerApprovalFlow", safeOptions.triggerApprovalFlow());
        request.put("hasSpecifyTime", safeOptions.hasSpecifyTime());
        request.put("hasSpecifyCreatedBy", safeOptions.hasSpecifyCreatedBy());
        request.put("includeDetailIds", safeOptions.includeDetailIds());
        request.put(DATA, objectDataWrapper(objectApiName, mutation, safeOptions.optionInfo()));
        return request;
    }

    public static Map<String, Object> update(String objectApiName,
                                             String dataId,
                                             Map<String, Object> fields,
                                             FxiaokeUpdateOptions options) {
        return update(objectApiName, dataId, FxiaokeObjectMutation.of(fields), options);
    }

    public static Map<String, Object> update(String objectApiName,
                                             String dataId,
                                             FxiaokeObjectMutation mutation,
                                             FxiaokeUpdateOptions options) {
        objectApiName = requireObjectApiName(objectApiName);
        dataId = Texts.requireText(dataId, "dataId");

        FxiaokeObjectMutation safeMutation = mutation == null ? FxiaokeObjectMutation.of(Map.of()) : mutation;
        FxiaokeUpdateOptions safeOptions = options == null ? FxiaokeUpdateOptions.defaults() : options;
        Map<String, Object> objectData = objectData(objectApiName, safeMutation.fields());
        objectData.put("_id", dataId);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put(OBJECT_DATA, objectData);
        putDetailsIfPresent(data, safeMutation);
        data.put("optionInfo", safeOptions.optionInfo().toMap());
        if (safeOptions.skipDataStatusValidate()) {
            data.put("skipDataStatusValidate", true);
        }

        Map<String, Object> request = new LinkedHashMap<>();
        request.put("triggerWorkFlow", safeOptions.triggerWorkFlow());
        request.put("triggerApprovalFlow", safeOptions.triggerApprovalFlow());
        request.put(DATA, data);
        return request;
    }

    public static Map<String, Object> get(String objectApiName, String dataId, boolean includeNull) {
        objectApiName = requireObjectApiName(objectApiName);
        dataId = Texts.requireText(dataId, "dataId");

        Map<String, Object> data = new LinkedHashMap<>();
        data.put(DATA_OBJECT_API_NAME, objectApiName);
        data.put("objectDataId", dataId);

        Map<String, Object> request = new LinkedHashMap<>();
        request.put("includeNull", includeNull);
        request.put(DATA, data);
        return request;
    }

    public static Map<String, Object> query(String objectApiName,
                                            FxiaokeSearchQueryInfo queryInfo,
                                            boolean includeNull,
                                            boolean findExplicitTotalNum) {
        objectApiName = requireObjectApiName(objectApiName);
        FxiaokeSearchQueryInfo safeQueryInfo = queryInfo == null ? FxiaokeSearchQueryInfo.firstPage(100) : queryInfo;

        Map<String, Object> data = new LinkedHashMap<>();
        data.put(DATA_OBJECT_API_NAME, objectApiName);
        data.put("search_query_info", safeQueryInfo.toMap());

        Map<String, Object> request = new LinkedHashMap<>();
        request.put("returnTotalNum", findExplicitTotalNum);
        request.put("includeNull", includeNull);
        request.put(DATA, data);
        return request;
    }

    public static Map<String, Object> lifecycle(String objectApiName, String dataId) {
        return invalid(objectApiName, dataId);
    }

    public static Map<String, Object> invalid(String objectApiName, String dataId) {
        objectApiName = requireObjectApiName(objectApiName);
        dataId = Texts.requireText(dataId, "dataId");

        Map<String, Object> data = new LinkedHashMap<>();
        data.put(DATA_OBJECT_API_NAME, objectApiName);
        data.put("object_data_id", dataId);

        Map<String, Object> request = new LinkedHashMap<>();
        request.put(DATA, data);
        return request;
    }

    public static Map<String, Object> delete(String objectApiName, Collection<String> dataIds) {
        return idListLifecycle(objectApiName, dataIds);
    }

    public static Map<String, Object> recover(String objectApiName, Collection<String> dataIds) {
        return idListLifecycle(objectApiName, dataIds);
    }

    public static Map<String, Object> changeOwner(String objectApiName, Collection<FxiaokeOwnerChange> changes) {
        objectApiName = requireObjectApiName(objectApiName);
        List<Map<String, Object>> dataRows = safeOwnerChanges(changes);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put(DATA_OBJECT_API_NAME, objectApiName);
        data.put("Data", dataRows);

        Map<String, Object> request = new LinkedHashMap<>();
        request.put(DATA, data);
        return request;
    }

    private static Map<String, Object> idListLifecycle(String objectApiName, Collection<String> dataIds) {
        objectApiName = requireObjectApiName(objectApiName);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put(DATA_OBJECT_API_NAME, objectApiName);
        data.put("idList", safeDataIds(dataIds));

        Map<String, Object> request = new LinkedHashMap<>();
        request.put(DATA, data);
        return request;
    }

    private static Map<String, Object> objectDataWrapper(String objectApiName,
                                                         FxiaokeObjectMutation mutation,
                                                         FxiaokeOptionInfo optionInfo) {
        FxiaokeObjectMutation safeMutation = mutation == null ? FxiaokeObjectMutation.of(Map.of()) : mutation;
        Map<String, Object> data = new LinkedHashMap<>();
        data.put(OBJECT_DATA, objectData(objectApiName, safeMutation.fields()));
        putDetailsIfPresent(data, safeMutation);
        data.put("optionInfo", (optionInfo == null ? FxiaokeOptionInfo.defaults() : optionInfo).toMap());
        return data;
    }

    private static Map<String, Object> objectData(String objectApiName, Map<String, Object> fields) {
        Map<String, Object> objectData = new LinkedHashMap<>();
        if (fields != null) {
            objectData.putAll(fields);
        }
        objectData.put(DATA_OBJECT_API_NAME, objectApiName);
        return objectData;
    }

    private static void putDetailsIfPresent(Map<String, Object> data, FxiaokeObjectMutation mutation) {
        if (mutation != null && mutation.details() != null && !mutation.details().isEmpty()) {
            /*
             * Official create/update payloads reserve data.details for detail objects.
             * Keep the value shape open because tenants may use one-to-one or one-to-many detail rows;
             * callers pass detail object apiName -> row/list-of-rows exactly as the tenant schema requires.
             */
            data.put("details", mutation.details());
        }
    }

    private static String requireObjectApiName(String objectApiName) {
        return Texts.requireText(objectApiName, "objectApiName");
    }

    private static List<String> safeDataIds(Collection<String> dataIds) {
        if (dataIds == null || dataIds.isEmpty()) {
            throw new IllegalArgumentException("dataIds must not be empty");
        }
        return dataIds.stream()
                .map(dataId -> Texts.requireText(dataId, "dataId"))
                .toList();
    }

    private static List<Map<String, Object>> safeOwnerChanges(Collection<FxiaokeOwnerChange> changes) {
        if (changes == null || changes.isEmpty()) {
            throw new IllegalArgumentException("owner changes must not be empty");
        }
        return changes.stream().map(FxiaokeOwnerChange::toMap).toList();
    }
}
