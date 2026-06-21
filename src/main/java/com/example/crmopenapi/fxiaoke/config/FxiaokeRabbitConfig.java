package com.example.crmopenapi.fxiaoke.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FxiaokeRabbitConfig {

    @Bean
    DirectExchange fxiaokeExchange(FxiaokeRabbitProperties properties) {
        return new DirectExchange(properties.getExchangeName(), true, false);
    }

    @Bean
    Queue fxiaokeQueue(FxiaokeRabbitProperties properties) {
        return QueueBuilder.durable(properties.getQueueName())
                .withArgument("x-dead-letter-exchange", properties.getDlqExchangeName())
                .withArgument("x-dead-letter-routing-key", properties.getDlqRoutingKey())
                .build();
    }

    @Bean
    Binding fxiaokeBinding(DirectExchange fxiaokeExchange,
                           Queue fxiaokeQueue,
                           FxiaokeRabbitProperties properties) {
        return BindingBuilder.bind(fxiaokeQueue)
                .to(fxiaokeExchange)
                .with(properties.getRoutingKey());
    }

    @Bean
    DirectExchange fxiaokeRetryExchange(FxiaokeRabbitProperties properties) {
        return new DirectExchange(properties.getRetryExchangeName(), true, false);
    }

    @Bean
    Queue fxiaokeRetryQueue(FxiaokeRabbitProperties properties) {
        return QueueBuilder.durable(properties.getRetryQueueName())
                /*
                 * Retry queue uses RabbitMQ TTL + DLX. Messages wait in the retry queue for
                 * retryDelay, then dead-letter back to the main exchange without sleeping a
                 * consumer thread or holding an unacked delivery.
                 */
                .withArgument("x-message-ttl", Math.toIntExact(properties.getRetryDelay().toMillis()))
                .withArgument("x-dead-letter-exchange", properties.getExchangeName())
                .withArgument("x-dead-letter-routing-key", properties.getRoutingKey())
                .build();
    }

    @Bean
    Binding fxiaokeRetryBinding(DirectExchange fxiaokeRetryExchange,
                                Queue fxiaokeRetryQueue,
                                FxiaokeRabbitProperties properties) {
        return BindingBuilder.bind(fxiaokeRetryQueue)
                .to(fxiaokeRetryExchange)
                .with(properties.getRetryRoutingKey());
    }

    @Bean
    DirectExchange fxiaokeDlqExchange(FxiaokeRabbitProperties properties) {
        return new DirectExchange(properties.getDlqExchangeName(), true, false);
    }

    @Bean
    Queue fxiaokeDlq(FxiaokeRabbitProperties properties) {
        return QueueBuilder.durable(properties.getDlqQueueName()).build();
    }

    @Bean
    Binding fxiaokeDlqBinding(DirectExchange fxiaokeDlqExchange,
                              Queue fxiaokeDlq,
                              FxiaokeRabbitProperties properties) {
        return BindingBuilder.bind(fxiaokeDlq)
                .to(fxiaokeDlqExchange)
                .with(properties.getDlqRoutingKey());
    }

    @Bean
    MessageConverter fxiaokeMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
