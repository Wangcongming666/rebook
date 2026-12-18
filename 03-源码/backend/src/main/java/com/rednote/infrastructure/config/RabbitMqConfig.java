package com.rednote.infrastructure.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ Topic Exchange + 死信队列（DLX）拓扑声明（对应运行视图 R5）
 */
@Configuration
public class RabbitMqConfig {

    public static final String EVENTS_EXCHANGE = "rednote.events.exchange";
    public static final String NOTIFY_QUEUE = "rednote.notify.queue";
    public static final String DLX_EXCHANGE = "rednote.dlx.exchange";
    public static final String NOTIFY_DLQ = "rednote.notify.dlq";

    @Bean
    public TopicExchange eventsExchange() {
        return ExchangeBuilder.topicExchange(EVENTS_EXCHANGE).durable(true).build();
    }

    @Bean
    public DirectExchange dlxExchange() {
        return ExchangeBuilder.directExchange(DLX_EXCHANGE).durable(true).build();
    }

    @Bean
    public Queue notifyQueue() {
        return QueueBuilder.durable(NOTIFY_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "notify.dlq")
                .build();
    }

    @Bean
    public Queue notifyDlq() {
        return QueueBuilder.durable(NOTIFY_DLQ).build();
    }

    @Bean
    public Binding interactionBinding() {
        return BindingBuilder.bind(notifyQueue()).to(eventsExchange()).with("interaction.*");
    }

    @Bean
    public Binding reviewBinding() {
        return BindingBuilder.bind(notifyQueue()).to(eventsExchange()).with("review.*");
    }

    @Bean
    public Binding dlqBinding() {
        return BindingBuilder.bind(notifyDlq()).to(dlxExchange()).with("notify.dlq");
    }

    @Bean
    public MessageConverter jacksonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /**
     * 指数退避重试耗尽后，通过 RejectAndDontRequeueRecoverer 抛出 AmqpRejectAndDontRequeueException，
     * 使消息不再重回原队列而是经 DLX（rednote.dlx.exchange）路由至死信队列 rednote.notify.dlq。
     */
    @Bean
    public MessageRecoverer messageRecoverer() {
        return new RejectAndDontRequeueRecoverer();
    }
}
