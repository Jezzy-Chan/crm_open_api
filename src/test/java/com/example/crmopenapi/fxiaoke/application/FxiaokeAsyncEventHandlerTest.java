package com.example.crmopenapi.fxiaoke.application;

import com.example.crmopenapi.fxiaoke.approval.FxiaokeApprovalActionRequest;
import com.example.crmopenapi.fxiaoke.approval.FxiaokeApprovalActionType;
import com.example.crmopenapi.fxiaoke.approval.FxiaokeApprovalClient;
import com.example.crmopenapi.fxiaoke.async.FxiaokeAsyncEvent;
import com.example.crmopenapi.fxiaoke.async.FxiaokeEventType;
import com.example.crmopenapi.fxiaoke.object.FxiaokeMapObject;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectClient;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectClients;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectRef;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectUpdateRequest;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FxiaokeAsyncEventHandlerTest {

    @Test
    void approvalEventIsMappedToApprovalActionCommand() {
        FxiaokeObjectClients objectClients = mock(FxiaokeObjectClients.class);
        FxiaokeApprovalClient approvalClient = mock(FxiaokeApprovalClient.class);
        FxiaokeAsyncEventHandler handler = new FxiaokeAsyncEventHandler(objectClients, approvalClient);
        FxiaokeAsyncEvent event = FxiaokeAsyncEvent.of(
                " trace-1 ",
                FxiaokeEventType.APPROVE_TASK,
                Map.of("taskId", " task-1 ", "comment", " ok "));
        ArgumentCaptor<FxiaokeApprovalActionRequest> captor =
                ArgumentCaptor.forClass(FxiaokeApprovalActionRequest.class);

        handler.handle(event);

        verify(approvalClient).executeAction(captor.capture());
        assertThat(captor.getValue().taskId()).isEqualTo("task-1");
        assertThat(captor.getValue().actionType()).isEqualTo(FxiaokeApprovalActionType.AGREE);
        assertThat(captor.getValue().opinion()).isEqualTo("ok");
    }

    @Test
    @SuppressWarnings("unchecked")
    void objectEventIsMappedToCleanObjectCommand() {
        FxiaokeObjectClients objectClients = mock(FxiaokeObjectClients.class);
        FxiaokeApprovalClient approvalClient = mock(FxiaokeApprovalClient.class);
        FxiaokeObjectClient<FxiaokeMapObject> objectClient = mock(FxiaokeObjectClient.class);
        FxiaokeAsyncEventHandler handler = new FxiaokeAsyncEventHandler(objectClients, approvalClient);
        FxiaokeObjectRef objectRef = FxiaokeObjectRef.custom(" Customer__c ");
        when(objectClients.byRef(objectRef)).thenReturn(objectClient);
        FxiaokeAsyncEvent event = FxiaokeAsyncEvent.object(
                "trace-1",
                FxiaokeEventType.UPDATE_OBJECT,
                objectRef,
                " data-1 ",
                Map.of(
                        "dataId", "ignored",
                        "objectApiName", "ignored",
                        "objectFamily", "ignored",
                        "name", "Alice",
                        "details", Map.of("Contact__c", Map.of("name", "Bob"))));
        ArgumentCaptor<FxiaokeObjectUpdateRequest<FxiaokeMapObject>> captor =
                ArgumentCaptor.forClass(FxiaokeObjectUpdateRequest.class);

        handler.handle(event);

        verify(objectClient).update(captor.capture());
        FxiaokeObjectUpdateRequest<FxiaokeMapObject> request = captor.getValue();
        assertThat(request.dataId()).isEqualTo("data-1");
        assertThat(request.body().dataId()).isEqualTo("data-1");
        assertThat(request.body().fields())
                .containsEntry("name", "Alice")
                .doesNotContainKeys("dataId", "objectApiName", "objectFamily", "details");
        assertThat(request.body().details()).containsKey("Contact__c");
    }
}
