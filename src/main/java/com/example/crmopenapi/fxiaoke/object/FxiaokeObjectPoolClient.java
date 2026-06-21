package com.example.crmopenapi.fxiaoke.object;

import com.example.crmopenapi.fxiaoke.client.FxiaokeApiClient;
import com.example.crmopenapi.fxiaoke.client.FxiaokeResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;

@Component
public class FxiaokeObjectPoolClient {

    private static final Logger log = LoggerFactory.getLogger(FxiaokeObjectPoolClient.class);

    private static final ParameterizedTypeReference<FxiaokeResponse<Map<String, Object>>> MAP_RESPONSE =
            new ParameterizedTypeReference<>() {
            };

    private final FxiaokeApiClient apiClient;

    public FxiaokeObjectPoolClient(FxiaokeApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public void remove(FxiaokePoolRemoveRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        apiClient.post(FxiaokeObjectApiPaths.PRESET_POOL_REMOVE, request.toPayload(), MAP_RESPONSE);
        log.info("fxiaoke object pool remove success apiName={} objectPoolId={} count={}",
                request.apiName().apiName(), request.objectPoolId(), request.objectIds().size());
    }

    public void choose(FxiaokePoolChooseRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        apiClient.post(FxiaokeObjectApiPaths.PRESET_POOL_CHOOSE, request.toPayload(), MAP_RESPONSE);
        log.info("fxiaoke object pool choose success apiName={} count={}",
                request.apiName().apiName(), request.objectIds().size());
    }

    public void returnToPool(FxiaokePoolReturnRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        apiClient.post(FxiaokeObjectApiPaths.PRESET_POOL_RETURN, request.toPayload(), MAP_RESPONSE);
        log.info("fxiaoke object pool return success apiName={} objectPoolId={} count={}",
                request.apiName().apiName(), request.objectPoolId(), request.objectIds().size());
    }

    public void removeAccountFromHighSea(String objectPoolId,
                                         Collection<String> objectIds,
                                         String owner,
                                         boolean keepOwner) {
        remove(new FxiaokePoolRemoveRequest(
                FxiaokePoolObjectApiName.ACCOUNT,
                objectPoolId,
                objectIds,
                owner,
                keepOwner));
    }

    public void returnAccountToHighSea(String objectPoolId,
                                       Collection<String> objectIds,
                                       String backReason,
                                       String backReasonOther) {
        returnToPool(new FxiaokePoolReturnRequest(
                FxiaokePoolObjectApiName.ACCOUNT,
                objectPoolId,
                objectIds,
                backReason,
                backReasonOther));
    }

    public void chooseLeads(Collection<String> objectIds) {
        choose(new FxiaokePoolChooseRequest(FxiaokePoolObjectApiName.LEADS, objectIds));
    }

    public void returnLeadsToPool(String objectPoolId,
                                  Collection<String> objectIds,
                                  String backReason,
                                  String backReasonOther) {
        returnToPool(new FxiaokePoolReturnRequest(
                FxiaokePoolObjectApiName.LEADS,
                objectPoolId,
                objectIds,
                backReason,
                backReasonOther));
    }
}
