package com.example.crmopenapi.fxiaoke.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "fxiaoke.rabbit")
public class FxiaokeRabbitProperties {

    private static final Duration MAX_RABBIT_TTL = Duration.ofMillis(Integer.MAX_VALUE);

    @NotBlank
    private String exchangeName = "fxiaoke.openapi.exchange";
    @NotBlank
    private String queueName = "fxiaoke.openapi.queue";
    @NotBlank
    private String routingKey = "fxiaoke.openapi.request";

    @NotBlank
    private String retryExchangeName = "fxiaoke.openapi.retry.exchange";
    @NotBlank
    private String retryQueueName = "fxiaoke.openapi.retry.queue";
    @NotBlank
    private String retryRoutingKey = "fxiaoke.openapi.retry";
    @NotNull
    private Duration retryDelay = Duration.ofMinutes(5);
    @Min(1)
    private int maxAttempts = 5;

    @NotBlank
    private String dlqExchangeName = "fxiaoke.openapi.dlq.exchange";
    @NotBlank
    private String dlqQueueName = "fxiaoke.openapi.dlq";
    @NotBlank
    private String dlqRoutingKey = "fxiaoke.openapi.dlq";

    public String getExchangeName() {
        return exchangeName;
    }

    public void setExchangeName(String exchangeName) {
        this.exchangeName = exchangeName;
    }

    public String getQueueName() {
        return queueName;
    }

    public void setQueueName(String queueName) {
        this.queueName = queueName;
    }

    public String getRoutingKey() {
        return routingKey;
    }

    public void setRoutingKey(String routingKey) {
        this.routingKey = routingKey;
    }

    public String getRetryExchangeName() {
        return retryExchangeName;
    }

    public void setRetryExchangeName(String retryExchangeName) {
        this.retryExchangeName = retryExchangeName;
    }

    public String getRetryQueueName() {
        return retryQueueName;
    }

    public void setRetryQueueName(String retryQueueName) {
        this.retryQueueName = retryQueueName;
    }

    public String getRetryRoutingKey() {
        return retryRoutingKey;
    }

    public void setRetryRoutingKey(String retryRoutingKey) {
        this.retryRoutingKey = retryRoutingKey;
    }

    public Duration getRetryDelay() {
        return retryDelay;
    }

    public void setRetryDelay(Duration retryDelay) {
        this.retryDelay = retryDelay;
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public void setMaxAttempts(int maxAttempts) {
        this.maxAttempts = maxAttempts;
    }

    public String getDlqExchangeName() {
        return dlqExchangeName;
    }

    public void setDlqExchangeName(String dlqExchangeName) {
        this.dlqExchangeName = dlqExchangeName;
    }

    public String getDlqQueueName() {
        return dlqQueueName;
    }

    public void setDlqQueueName(String dlqQueueName) {
        this.dlqQueueName = dlqQueueName;
    }

    public String getDlqRoutingKey() {
        return dlqRoutingKey;
    }

    public void setDlqRoutingKey(String dlqRoutingKey) {
        this.dlqRoutingKey = dlqRoutingKey;
    }

    @AssertTrue(message = "retryDelay must be positive and no greater than RabbitMQ millisecond TTL limit")
    public boolean isRetryDelayValid() {
        return retryDelay != null
                && !retryDelay.isZero()
                && !retryDelay.isNegative()
                && retryDelay.compareTo(MAX_RABBIT_TTL) <= 0;
    }
}
