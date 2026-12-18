package com.rednote.infrastructure.mq;

import com.rednote.domain.notification.NotificationRepository.DomainEvent;
import com.rednote.domain.port.InfrastructurePorts.EventPublisherPort;
import com.rednote.infrastructure.config.RabbitMqConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * RabbitMQ 领域事件发布器（异常降级不阻断核心主流程）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RabbitEventPublisher implements EventPublisherPort {

    private final RabbitTemplate rabbitTemplate;

    @Override
    public void publish(DomainEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitMqConfig.EVENTS_EXCHANGE, event.getRoutingKey(), event);
            log.info("MQ 事件已发布 eventId={} routingKey={} receiverId={}",
                    event.getEventId(), event.getRoutingKey(), event.getReceiverId());
        } catch (Exception e) {
            log.error("MQ 发布降级（主业务不受影响）eventId={} routingKey={} err={}",
                    event.getEventId(), event.getRoutingKey(), e.getMessage());
        }
    }
}
