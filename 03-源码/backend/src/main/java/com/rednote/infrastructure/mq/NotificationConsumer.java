package com.rednote.infrastructure.mq;

import com.rednote.domain.notification.NotificationRepository;
import com.rednote.domain.notification.NotificationRepository.DomainEvent;
import com.rednote.domain.notification.NotificationRepository.Notification;
import com.rednote.domain.port.InfrastructurePorts.CachePort;
import com.rednote.infrastructure.config.RabbitMqConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 站内信异步消费者：
 * 1. 非法/毒丸消息直接抛出 AmqpRejectAndDontRequeueException 路由死信队列；
 * 2. 数据库/依赖瞬时异常向 Spring AMQP 监听器重试拦截器抛出，按 1s -> 2s -> 4s 指数退避重试 3 次，
 *    重试耗尽后由 RejectAndDontRequeueRecoverer 拒绝并经 DLX 路由至 rednote.notify.dlq；
 * 3. 基于 event_id 唯一索引实现消费幂等去重，仅首次入库递增 Redis 未读红点数。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationConsumer {

    public static final String UNREAD_KEY_PREFIX = "rednote:notify:unread:";

    private final NotificationRepository notificationRepository;
    private final CachePort cachePort;

    @RabbitListener(queues = RabbitMqConfig.NOTIFY_QUEUE)
    public void onEvent(DomainEvent event) {
        if (event == null || event.getEventId() == null || event.getEventId().isBlank() || event.getReceiverId() == null) {
            log.error("站内信事件缺少必要字段，直接路由死信队列 event={}", event);
            throw new AmqpRejectAndDontRequeueException("非法的站内信事件载荷");
        }

        Notification n = new Notification();
        n.setEventId(event.getEventId());
        n.setReceiverId(event.getReceiverId());
        n.setSenderId(event.getSenderId());
        n.setType(event.getType());
        n.setTargetId(event.getTargetId());
        n.setContent(event.getContent());
        n.setRead(false);
        n.setCreatedAt(LocalDateTime.now());

        boolean inserted = notificationRepository.saveIdempotent(n);
        if (inserted) {
            cachePort.increment(UNREAD_KEY_PREFIX + event.getReceiverId(), 1L, 86400);
            log.info("异步站内信消费成功 eventId={} receiverId={}", event.getEventId(), event.getReceiverId());
        } else {
            log.info("检测到重复事件，幂等跳过 eventId={}", event.getEventId());
        }
    }
}
