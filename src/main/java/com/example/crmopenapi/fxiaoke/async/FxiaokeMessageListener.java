package com.example.crmopenapi.fxiaoke.async;

import com.example.crmopenapi.fxiaoke.application.FxiaokeAsyncEventHandler;
import com.example.crmopenapi.fxiaoke.client.FxiaokeApiException;
import com.example.crmopenapi.fxiaoke.client.FxiaokeHttpStatusException;
import com.example.crmopenapi.fxiaoke.config.FxiaokeRabbitProperties;
import com.example.crmopenapi.fxiaoke.tenant.FxiaokeTenantContext;
import com.example.crmopenapi.fxiaoke.token.FxiaokeTokenException;
import com.rabbitmq.client.Channel;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import java.io.IOException;

@Component
public class FxiaokeMessageListener {

    private static final Logger log = LoggerFactory.getLogger(FxiaokeMessageListener.class);

    private final FxiaokeAsyncEventHandler eventHandler;
    private final FxiaokeEventPublisher eventPublisher;
    private final FxiaokeRabbitProperties properties;

    public FxiaokeMessageListener(FxiaokeAsyncEventHandler eventHandler,
                                  FxiaokeEventPublisher eventPublisher,
                                  FxiaokeRabbitProperties properties) {
        this.eventHandler = eventHandler;
        this.eventPublisher = eventPublisher;
        this.properties = properties;
    }

    @RabbitListener(queues = "${fxiaoke.rabbit.queue-name:fxiaoke.openapi.queue}", ackMode = "MANUAL")
    public void onMessage(FxiaokeAsyncEvent event, Message message, Channel channel) throws IOException {
        FxiaokeTenantContext.setTenantKey(event.tenantKey());
        MDC.put("traceId", event.traceId());
        MDC.put("tenantKey", event.tenantKey());
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        try {
            log.info("fxiaoke async event consume begin traceId={} eventId={} eventType={} attempt={}",
                    event.traceId(), event.eventId(), event.eventType(), event.attempt());

            eventHandler.handle(event);
            channel.basicAck(deliveryTag, false);
            log.info("fxiaoke async event consume success traceId={} eventId={} eventType={}",
                    event.traceId(), event.eventId(), event.eventType());
        } catch (FxiaokeApiException ex) {
            /*
             * Business failures are deterministic for the current command, so retrying them
             * would usually amplify bad requests. Route them to DLQ for operator handling.
             */
            log.warn("fxiaoke async business failure routing to dlq traceId={} eventId={} errorCode={} message={}",
                    event.traceId(), event.eventId(), ex.getErrorCode(), ex.getErrorMessage());
            routeToDlqAndAck(event, channel, deliveryTag, ex);
        } catch (FxiaokeHttpStatusException ex) {
            if (ex.isRetryable()) {
                handleSystemFailure(event, channel, deliveryTag, ex);
            } else {
                routeToDlqAndAck(event, channel, deliveryTag, ex);
            }
        } catch (RequestNotPermitted | RestClientException | FxiaokeTokenException ex) {
            handleSystemFailure(event, channel, deliveryTag, ex);
        } catch (Exception ex) {
            /*
             * Unknown failures are treated as poison-message candidates. DLQ keeps the main
             * queue moving while preserving traceId/eventId for compensation or manual review.
             */
            routeToDlqAndAck(event, channel, deliveryTag, ex);
        } finally {
            MDC.remove("traceId");
            MDC.remove("tenantKey");
            FxiaokeTenantContext.clear();
        }
    }

    private void handleSystemFailure(FxiaokeAsyncEvent event,
                                     Channel channel,
                                     long deliveryTag,
                                     Exception ex) throws IOException {
        try {
            if (event.attempt() < properties.getMaxAttempts()) {
                FxiaokeAsyncEvent retryEvent = event.nextAttempt();
                eventPublisher.publishToRetry(retryEvent);
            } else {
                eventPublisher.publishToDlq(event, ex);
            }
            channel.basicAck(deliveryTag, false);
        } catch (Exception publishFailure) {
            /*
             * If retry/DLQ publication fails, do not ack the original message. Requeueing may
             * duplicate consumption briefly, but it prevents silent message loss.
             */
            log.error("fxiaoke async failure routing failed traceId={} eventId={} cause={}",
                    event.traceId(), event.eventId(), publishFailure.toString(), publishFailure);
            channel.basicNack(deliveryTag, false, true);
        }
    }

    private void routeToDlqAndAck(FxiaokeAsyncEvent event,
                                  Channel channel,
                                  long deliveryTag,
                                  Exception ex) throws IOException {
        try {
            eventPublisher.publishToDlq(event, ex);
            channel.basicAck(deliveryTag, false);
        } catch (Exception publishFailure) {
            log.error("fxiaoke async dlq routing failed traceId={} eventId={} cause={}",
                    event.traceId(), event.eventId(), publishFailure.toString(), publishFailure);
            channel.basicNack(deliveryTag, false, true);
        }
    }
}
