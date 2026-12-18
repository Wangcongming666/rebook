package com.rednote.infrastructure.mq;

import com.rednote.domain.notification.NotificationRepository;
import com.rednote.domain.notification.NotificationRepository.DomainEvent;
import com.rednote.domain.notification.NotificationRepository.NotifyType;
import com.rednote.domain.port.InfrastructurePorts.CachePort;
import com.rednote.infrastructure.config.RabbitMqConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationConsumerTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private CachePort cachePort;

    private NotificationConsumer consumer;

    @BeforeEach
    void setUp() {
        consumer = new NotificationConsumer(notificationRepository, cachePort);
    }

    @Test
    void shouldSaveNotificationAndIncrementUnreadOnFirstDelivery() {
        DomainEvent event = new DomainEvent(
                "evt-001", "interaction.like", 10L, 20L, NotifyType.LIKE, 100L, "用户点赞了你的笔记"
        );
        when(notificationRepository.saveIdempotent(any())).thenReturn(true);

        consumer.onEvent(event);

        verify(notificationRepository).saveIdempotent(any());
        verify(cachePort).increment(NotificationConsumer.UNREAD_KEY_PREFIX + "10", 1L, 86400);
    }

    @Test
    void shouldSkipUnreadIncrementOnDuplicateEventId() {
        DomainEvent event = new DomainEvent(
                "evt-dup-001", "interaction.like", 10L, 20L, NotifyType.LIKE, 100L, "重复投递测试"
        );
        when(notificationRepository.saveIdempotent(any())).thenReturn(false);

        consumer.onEvent(event);

        verify(notificationRepository).saveIdempotent(any());
        verify(cachePort, never()).increment(anyString(), anyLong(), anyLong());
    }

    @Test
    void shouldPropagateTransientFailureForSpringAmqpExponentialRetry() {
        DomainEvent event = new DomainEvent(
                "evt-retry-001", "review.approve", 10L, 1L, NotifyType.REVIEW_APPROVED, 100L, "审核通过"
        );
        when(notificationRepository.saveIdempotent(any())).thenThrow(new IllegalStateException("MySQL transient timeout"));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> consumer.onEvent(event));
        assertTrue(ex.getMessage().contains("transient"));
        verify(cachePort, never()).increment(anyString(), anyLong(), anyLong());
    }

    @Test
    void shouldRejectPoisonPayloadDirectlyToDlq() {
        DomainEvent invalid = new DomainEvent("", "interaction.like", null, 20L, NotifyType.LIKE, 100L, "缺少字段");

        assertThrows(AmqpRejectAndDontRequeueException.class, () -> consumer.onEvent(invalid));
        verify(notificationRepository, never()).saveIdempotent(any());
    }

    @Test
    void shouldConfigureDlxTopologyAndRejectRecoverer() {
        RabbitMqConfig cfg = new RabbitMqConfig();
        Queue notifyQueue = cfg.notifyQueue();
        assertEquals(RabbitMqConfig.DLX_EXCHANGE, notifyQueue.getArguments().get("x-dead-letter-exchange"));
        assertEquals("notify.dlq", notifyQueue.getArguments().get("x-dead-letter-routing-key"));
        assertInstanceOf(RejectAndDontRequeueRecoverer.class, cfg.messageRecoverer());
    }
}
