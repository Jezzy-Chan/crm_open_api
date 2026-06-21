package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.client.FxiaokeApiClient;
import com.example.crmopenapi.fxiaoke.client.FxiaokeResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class FxiaokeObjectGateway {

    private static final Logger log = LoggerFactory.getLogger(FxiaokeObjectGateway.class);

    private static final ParameterizedTypeReference<FxiaokeResponse<Map<String, Object>>> MAP_RESPONSE =
            new ParameterizedTypeReference<>() {
            };

    private final FxiaokeApiClient apiClient;

    public FxiaokeObjectGateway(FxiaokeApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public FxiaokeObjectWriteResult create(FxiaokeObjectRef objectRef,
                                           FxiaokeObjectMutation mutation,
                                           FxiaokeCreateOptions options) {
        FxiaokeResponse<Map<String, Object>> response = apiClient.post(
                objectRef.family().createPath(),
                FxiaokeObjectPayloadFactory.create(objectRef.apiName(), mutation, options),
                MAP_RESPONSE);
        log.info("fxiaoke object create success family={} objectApiName={} dataId={}",
                objectRef.family(), objectRef.apiName(), response.dataId());
        return new FxiaokeObjectWriteResult(response.dataId(), response.data(), objectRef);
    }

    public FxiaokeObjectWriteResult update(FxiaokeObjectRef objectRef,
                                           String dataId,
                                           FxiaokeObjectMutation mutation,
                                           FxiaokeUpdateOptions options) {
        FxiaokeResponse<Map<String, Object>> response = apiClient.post(
                objectRef.family().updatePath(),
                FxiaokeObjectPayloadFactory.update(objectRef.apiName(), dataId, mutation, options),
                MAP_RESPONSE);
        log.info("fxiaoke object update success family={} objectApiName={} dataId={}",
                objectRef.family(), objectRef.apiName(), dataId);
        return new FxiaokeObjectWriteResult(dataId, response.data(), objectRef);
    }

    public Map<String, Object> getDetail(FxiaokeObjectRef objectRef,
                                         String dataId,
                                         boolean includeNull) {
        Map<String, Object> data = apiClient.postForData(
                objectRef.family().getPath(),
                FxiaokeObjectPayloadFactory.get(objectRef.apiName(), dataId, includeNull),
                MAP_RESPONSE);
        log.info("fxiaoke object get detail success family={} objectApiName={} dataId={}",
                objectRef.family(), objectRef.apiName(), dataId);
        return data;
    }

    public FxiaokeQueryResult queryList(FxiaokeObjectRef objectRef,
                                        FxiaokeSearchQueryInfo queryInfo,
                                        boolean includeNull,
                                        boolean findExplicitTotalNum) {
        return queryList(objectRef, queryInfo, includeNull, findExplicitTotalNum, false);
    }

    public FxiaokeQueryResult queryList(FxiaokeObjectRef objectRef,
                                        FxiaokeSearchQueryInfo queryInfo,
                                        boolean includeNull,
                                        boolean findExplicitTotalNum,
                                        boolean includeDetails) {
        FxiaokeSearchQueryInfo safeQueryInfo = queryInfo == null ? FxiaokeSearchQueryInfo.firstPage(100) : queryInfo;
        Map<String, Object> data = apiClient.postForData(
                objectRef.family().queryPath(),
                FxiaokeObjectPayloadFactory.query(objectRef.apiName(), safeQueryInfo, includeNull, findExplicitTotalNum),
                MAP_RESPONSE);
        log.info("fxiaoke object query list success family={} objectApiName={} limit={}",
                objectRef.family(), objectRef.apiName(), safeQueryInfo.limit());
        FxiaokeQueryResult result = FxiaokeQueryResult.from(data);
        if (!includeDetails || result.records().isEmpty()) {
            return result;
        }
        return new FxiaokeQueryResult(
                hydrateRecordsWithDetails(objectRef, result.records(), includeNull),
                result.total(),
                result.rawData());
    }

    public void invalidate(FxiaokeObjectRef objectRef, String dataId) {
        apiClient.post(
                objectRef.family().invalidPath(),
                FxiaokeObjectPayloadFactory.invalid(objectRef.apiName(), dataId),
                MAP_RESPONSE);
        log.info("fxiaoke object invalidate success family={} objectApiName={} dataId={}",
                objectRef.family(), objectRef.apiName(), dataId);
    }

    public void delete(FxiaokeObjectRef objectRef, String dataId) {
        delete(objectRef, List.of(dataId));
    }

    public void recover(FxiaokeObjectRef objectRef, String dataId) {
        recover(objectRef, List.of(dataId));
    }

    public void delete(FxiaokeObjectRef objectRef, Collection<String> dataIds) {
        apiClient.post(
                objectRef.family().deletePath(),
                FxiaokeObjectPayloadFactory.delete(objectRef.apiName(), dataIds),
                MAP_RESPONSE);
        log.info("fxiaoke object delete success family={} objectApiName={} dataIds={}",
                objectRef.family(), objectRef.apiName(), dataIds);
    }

    public void recover(FxiaokeObjectRef objectRef, Collection<String> dataIds) {
        apiClient.post(
                objectRef.family().recoverPath(),
                FxiaokeObjectPayloadFactory.recover(objectRef.apiName(), dataIds),
                MAP_RESPONSE);
        log.info("fxiaoke object recover success family={} objectApiName={} dataIds={}",
                objectRef.family(), objectRef.apiName(), dataIds);
    }

    public void changeOwner(FxiaokeObjectRef objectRef, Collection<FxiaokeOwnerChange> changes) {
        if (objectRef.family().changeOwnerPath() == null) {
            throw new IllegalArgumentException("change owner is not configured for object family " + objectRef.family());
        }
        apiClient.post(
                objectRef.family().changeOwnerPath(),
                FxiaokeObjectPayloadFactory.changeOwner(objectRef.apiName(), changes),
                MAP_RESPONSE);
        log.info("fxiaoke object change owner success family={} objectApiName={} rows={}",
                objectRef.family(), objectRef.apiName(), changes == null ? 0 : changes.size());
    }

    public void restore(FxiaokeObjectRef objectRef, String dataId) {
        recover(objectRef, dataId);
    }

    private List<Map<String, Object>> hydrateRecordsWithDetails(FxiaokeObjectRef objectRef,
                                                                List<Map<String, Object>> records,
                                                                boolean includeNull) {
        return records.stream()
                .map(record -> hydrateRecordWithDetails(objectRef, record, includeNull))
                .toList();
    }

    private Map<String, Object> hydrateRecordWithDetails(FxiaokeObjectRef objectRef,
                                                         Map<String, Object> record,
                                                         boolean includeNull) {
        String dataId = recordDataId(record);
        if (dataId == null) {
            return record;
        }

        Map<String, Object> detail = getDetail(objectRef, dataId, includeNull);
        if (detail == null || detail.isEmpty()) {
            return record;
        }

        Map<String, Object> hydrated = new LinkedHashMap<>(record);
        hydrated.putAll(unwrapObjectData(detail));
        Object details = detail.get("details");
        if (details != null) {
            hydrated.put("details", details);
        }
        return hydrated;
    }

    private String recordDataId(Map<String, Object> record) {
        Object direct = firstPresent(record, "_id", "objectDataId");
        if (direct != null) {
            return String.valueOf(direct);
        }
        Object objectData = firstPresent(record, "object_data", "objectData");
        if (objectData instanceof Map<?, ?> map) {
            Object nested = firstPresent(map, "_id", "objectDataId");
            return nested == null ? null : String.valueOf(nested);
        }
        return null;
    }

    private Map<String, Object> unwrapObjectData(Map<String, Object> detail) {
        Object objectData = firstPresent(detail, "object_data", "objectData");
        if (objectData instanceof Map<?, ?> map) {
            Map<String, Object> fields = new LinkedHashMap<>();
            map.forEach((key, value) -> fields.put(String.valueOf(key), value));
            return fields;
        }
        return detail;
    }

    private Object firstPresent(Map<?, ?> data, String... keys) {
        for (String key : keys) {
            if (data.containsKey(key)) {
                return data.get(key);
            }
        }
        return null;
    }
}
