package com.example.crmopenapi.fxiaoke.async;

import com.example.crmopenapi.fxiaoke.config.FxiaokeRabbitProperties;
import com.example.crmopenapi.fxiaoke.object.FxiaokeObjectRef;
import com.example.crmopenapi.fxiaoke.tenant.FxiaokeTenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class FxiaokeAsyncEventPublisherTest {

    @AfterEach
    void clearTenantContext() {
        FxiaokeTenantContext.clear();
    }

    @Test
    void asyncEventAppliesDefaultsAndCopiesPayload() {
        Map<String, Object> payload = new java.util.LinkedHashMap<>();
        payload.put("name", "a");
        FxiaokeAsyncEvent event = FxiaokeAsyncEvent.object(
                " trace-1 ",
                FxiaokeEventType.CREATE_OBJECT,
                FxiaokeObjectRef.custom("Customer__c"),
                " data-1 ",
                payload);
        payload.put("name", "changed");

        assertThat(event.eventId()).isNotBlank();
        assertThat(event.traceId()).isEqualTo("trace-1");
        assertThat(event.dataId()).isEqualTo("data-1");
        assertThat(event.tenantKey()).isNotBlank();
        assertThat(event.objectRef().apiName()).isEqualTo("Customer__c");
        assertThat(event.payload()).containsEntry("name", "a");
        assertThat(event.nextAttempt().attempt()).isEqualTo(1);
        assertThatThrownBy(() -> FxiaokeAsyncEvent.of("trace", null, Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void factoriesUseCurrentTenantButConstructorDoesNotReadThreadLocal() {
        FxiaokeTenantContext.setTenantKey(" tenant-a ");

        FxiaokeAsyncEvent eventFromFactory = FxiaokeAsyncEvent.of(
                "trace-1",
                FxiaokeEventType.APPROVE_TASK,
                Map.of("taskId", "task-1"));
        FxiaokeAsyncEvent directEvent = new FxiaokeAsyncEvent(
                null,
                "trace-2",
                null,
                FxiaokeEventType.APPROVE_TASK,
                null,
                null,
                null,
                Map.of("taskId", "task-2"),
                0,
                null);

        assertThat(eventFromFactory.tenantKey()).isEqualTo("tenant-a");
        assertThat(directEvent.tenantKey()).isEqualTo(FxiaokeTenantContext.DEFAULT_TENANT_KEY);
    }

    @Test
    void publisherSetsPersistentHeaders() throws Exception {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        FxiaokeRabbitProperties properties = new FxiaokeRabbitProperties();
        FxiaokeEventPublisher publisher = new FxiaokeEventPublisher(rabbitTemplate, properties);
        FxiaokeAsyncEvent event = FxiaokeAsyncEvent.of(
                "trace-1",
                FxiaokeEventType.APPROVE_TASK,
                Map.of("taskId", "task-1"));
        ArgumentCaptor<MessagePostProcessor> processorCaptor = ArgumentCaptor.forClass(MessagePostProcessor.class);

        publisher.publish(event);

        verify(rabbitTemplate).convertAndSend(
                eq(properties.getExchangeName()),
                eq(properties.getRoutingKey()),
                eq(event),
                processorCaptor.capture());
        Message message = new Message(new byte[0], new MessageProperties());
        Message processed = processorCaptor.getValue().postProcessMessage(message);
        assertThat(processed.getMessageProperties().getMessageId()).isEqualTo(event.eventId());
        assertThat(processed.getMessageProperties().getDeliveryMode()).isEqualTo(MessageDeliveryMode.PERSISTENT);
        assertThat(processed.getMessageProperties().getHeaders())
                .containsEntry("traceId", "trace-1")
                .containsEntry("eventType", FxiaokeEventType.APPROVE_TASK.name());
    }

    @Test
    void publisherRejectsNullEvent() {
        FxiaokeEventPublisher publisher = new FxiaokeEventPublisher(mock(RabbitTemplate.class), new FxiaokeRabbitProperties());

        assertThatThrownBy(() -> publisher.publish(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> publisher.publishToRetry(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> publisher.publishToDlq(null, null)).isInstanceOf(NullPointerException.class);
    }
}
