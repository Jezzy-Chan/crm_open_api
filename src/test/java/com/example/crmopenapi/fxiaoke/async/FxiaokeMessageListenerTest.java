package com.example.crmopenapi.fxiaoke.async;

import com.example.crmopenapi.fxiaoke.application.FxiaokeAsyncEventHandler;
import com.example.crmopenapi.fxiaoke.client.FxiaokeApiException;
import com.example.crmopenapi.fxiaoke.config.FxiaokeRabbitProperties;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.io.IOException;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

class FxiaokeMessageListenerTest {

    @Test
    void businessFailureIsRoutedToDlqThenAcked() throws IOException {
        FxiaokeAsyncEventHandler eventHandler = mock(FxiaokeAsyncEventHandler.class);
        FxiaokeEventPublisher eventPublisher = mock(FxiaokeEventPublisher.class);
        Channel channel = mock(Channel.class);
        FxiaokeMessageListener listener = new FxiaokeMessageListener(
                eventHandler,
                eventPublisher,
                new FxiaokeRabbitProperties());
        FxiaokeAsyncEvent event = FxiaokeAsyncEvent.of(
                "trace-1",
                FxiaokeEventType.APPROVE_TASK,
                Map.of("taskId", "task-1"));

        doThrow(new FxiaokeApiException(1001, "bad request", "trace-1", "third-1", false))
                .when(eventHandler)
                .handle(any(FxiaokeAsyncEvent.class));

        listener.onMessage(event, message(42L), channel);

        verify(eventPublisher).publishToDlq(any(FxiaokeAsyncEvent.class), any(FxiaokeApiException.class));
        verify(channel).basicAck(42L, false);
        verifyNoMoreInteractions(channel);
    }

    @Test
    void dlqPublishFailureNacksOriginalMessage() throws IOException {
        FxiaokeAsyncEventHandler eventHandler = mock(FxiaokeAsyncEventHandler.class);
        FxiaokeEventPublisher eventPublisher = mock(FxiaokeEventPublisher.class);
        Channel channel = mock(Channel.class);
        FxiaokeMessageListener listener = new FxiaokeMessageListener(
                eventHandler,
                eventPublisher,
                new FxiaokeRabbitProperties());
        FxiaokeAsyncEvent event = FxiaokeAsyncEvent.of(
                "trace-1",
                FxiaokeEventType.APPROVE_TASK,
                Map.of("taskId", "task-1"));

        doThrow(new FxiaokeApiException(1001, "bad request", "trace-1", "third-1", false))
                .when(eventHandler)
                .handle(any(FxiaokeAsyncEvent.class));
        doThrow(new IllegalStateException("rabbit unavailable"))
                .when(eventPublisher)
                .publishToDlq(any(FxiaokeAsyncEvent.class), any(FxiaokeApiException.class));

        listener.onMessage(event, message(43L), channel);

        verify(channel).basicNack(43L, false, true);
        verifyNoMoreInteractions(channel);
    }

    private Message message(long deliveryTag) {
        MessageProperties properties = new MessageProperties();
        properties.setDeliveryTag(deliveryTag);
        return new Message(new byte[0], properties);
    }
}
