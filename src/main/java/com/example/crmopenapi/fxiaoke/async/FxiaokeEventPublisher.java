package com.example.crmopenapi.fxiaoke.async;

import com.example.crmopenapi.fxiaoke.config.FxiaokeRabbitProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class FxiaokeEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(FxiaokeEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final FxiaokeRabbitProperties properties;

    public FxiaokeEventPublisher(RabbitTemplate rabbitTemplate, FxiaokeRabbitProperties properties) {
        this.rabbitTemplate = rabbitTemplate;
        this.properties = properties;
    }

    public void publish(FxiaokeAsyncEvent event) {
        Objects.requireNonNull(event, "event must not be null");
        log.info("fxiaoke async event publish traceId={} eventId={} eventType={} attempt={}",
                event.traceId(), event.eventId(), event.eventType(), event.attempt());
        rabbitTemplate.convertAndSend(
                properties.getExchangeName(),
                properties.getRoutingKey(),
                event,
                messagePostProcessor(event));
    }

    public void publishToRetry(FxiaokeAsyncEvent event) {
        Objects.requireNonNull(event, "event must not be null");
        log.warn("fxiaoke async event publish retry traceId={} eventId={} eventType={} attempt={}",
                event.traceId(), event.eventId(), event.eventType(), event.attempt());
        rabbitTemplate.convertAndSend(
                properties.getRetryExchangeName(),
                properties.getRetryRoutingKey(),
                event,
                messagePostProcessor(event));
    }

    public void publishToDlq(FxiaokeAsyncEvent event, Throwable cause) {
        Objects.requireNonNull(event, "event must not be null");
        log.error("fxiaoke async event publish dlq traceId={} eventId={} eventType={} attempt={} cause={}",
                event.traceId(),
                event.eventId(),
                event.eventType(),
                event.attempt(),
                cause == null ? null : cause.toString());
        rabbitTemplate.convertAndSend(
                properties.getDlqExchangeName(),
                properties.getDlqRoutingKey(),
                event,
                messagePostProcessor(event));
    }

    private MessagePostProcessor messagePostProcessor(FxiaokeAsyncEvent event) {
        return (Message message) -> {
            message.getMessageProperties().setMessageId(event.eventId());
            message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
            message.getMessageProperties().setHeader("traceId", event.traceId());
            message.getMessageProperties().setHeader("tenantKey", event.tenantKey());
            message.getMessageProperties().setHeader("eventType", event.eventType().name());
            message.getMessageProperties().setHeader("attempt", event.attempt());
            return message;
        };
    }
}
