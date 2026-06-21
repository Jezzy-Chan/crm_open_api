package com.example.crmopenapi.fxiaoke.application;

import com.example.crmopenapi.fxiaoke.approval.FxiaokeApprovalActionRequest;
import com.example.crmopenapi.fxiaoke.approval.FxiaokeApprovalActionType;
import com.example.crmopenapi.fxiaoke.approval.FxiaokeApprovalClient;
import com.example.crmopenapi.fxiaoke.approval.FxiaokeRejectToNodeRequest;
import com.example.crmopenapi.fxiaoke.async.FxiaokeAsyncEvent;
import com.example.crmopenapi.fxiaoke.async.FxiaokeAsyncPayload;
import com.example.crmopenapi.fxiaoke.object.FxiaokeMapObject;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectAddRequest;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectClient;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectClients;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectUpdateRequest;
import com.example.crmopenapi.fxiaoke.object.FxiaokePresetObjectApiName;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@Component
public class FxiaokeAsyncEventHandler {

    private final FxiaokeObjectClients objectClients;
    private final FxiaokeApprovalClient approvalClient;

    public FxiaokeAsyncEventHandler(FxiaokeObjectClients objectClients,
                                    FxiaokeApprovalClient approvalClient) {
        this.objectClients = objectClients;
        this.approvalClient = approvalClient;
    }

    public void handle(FxiaokeAsyncEvent event) {
        Objects.requireNonNull(event, "event must not be null");
        FxiaokeAsyncPayload payload = FxiaokeAsyncPayload.from(event.payload());
        switch (event.eventType()) {
            case CREATE_OBJECT -> createObject(event, payload);
            case UPDATE_OBJECT -> updateObject(event, payload);
            case INVALID_OBJECT -> objectClient(event).invalid(payload.requiredDataId(event.dataId()));
            case RECOVER_OBJECT -> objectClient(event).recover(payload.requiredDataId(event.dataId()));
            case DELETE_OBJECT -> objectClient(event).delete(payload.requiredDataId(event.dataId()));
            case CREATE_PRODUCT -> createProduct(payload);
            case APPROVE_TASK -> approveTask(payload);
            case REJECT_TASK -> rejectTask(payload);
            case REJECT_TASK_TO_NODE -> rejectTaskToNode(payload);
            default -> throw new IllegalArgumentException("Unsupported fxiaoke event type: " + event.eventType());
        }
    }

    private void createProduct(FxiaokeAsyncPayload payload) {
        String name = payload.requiredString("name");
        String code = payload.requiredString("code");
        Map<String, Object> fields = new LinkedHashMap<>(payload.objectFields());
        fields.put("name", name);
        fields.put("code", code);
        objectClients.preset(FxiaokePresetObjectApiName.PRODUCT)
                .add(new FxiaokeObjectAddRequest<>(new FxiaokeMapObject(null, fields, payload.details()), null));
    }

    private void createObject(FxiaokeAsyncEvent event, FxiaokeAsyncPayload payload) {
        objectClient(event).add(new FxiaokeObjectAddRequest<>(
                new FxiaokeMapObject(null, payload.objectFields(), payload.details()),
                null));
    }

    private void updateObject(FxiaokeAsyncEvent event, FxiaokeAsyncPayload payload) {
        String dataId = payload.requiredDataId(event.dataId());
        objectClient(event).update(new FxiaokeObjectUpdateRequest<>(
                dataId,
                new FxiaokeMapObject(dataId, payload.objectFields(), payload.details()),
                null));
    }

    private void approveTask(FxiaokeAsyncPayload payload) {
        approvalClient.executeAction(new FxiaokeApprovalActionRequest(
                payload.requiredString("taskId"),
                FxiaokeApprovalActionType.AGREE,
                payload.optionalString("opinion", "comment")));
    }

    private void rejectTask(FxiaokeAsyncPayload payload) {
        approvalClient.executeAction(new FxiaokeApprovalActionRequest(
                payload.requiredString("taskId"),
                FxiaokeApprovalActionType.REJECT,
                payload.optionalString("opinion", "comment")));
    }

    private void rejectTaskToNode(FxiaokeAsyncPayload payload) {
        approvalClient.rejectToNode(new FxiaokeRejectToNodeRequest(
                payload.requiredString("taskId"),
                payload.requiredString("nodeId"),
                payload.optionalString("opinion", "comment")));
    }

    private FxiaokeObjectClient<FxiaokeMapObject> objectClient(FxiaokeAsyncEvent event) {
        return objectClients.byRef(event.objectRef());
    }
}
