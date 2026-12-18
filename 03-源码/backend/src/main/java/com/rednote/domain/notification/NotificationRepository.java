package com.rednote.domain.notification;

import com.rednote.common.PageResult;

import java.time.LocalDateTime;

/**
 * 站内通知领域模型、异步事件载体与仓储接口
 */
public interface NotificationRepository {

    enum NotifyType {
        LIKE, FAVORITE, COMMENT, FOLLOW, REVIEW_APPROVED, REVIEW_REJECTED, TAKEDOWN
    }

    class Notification {
        private Long id;
        private String eventId;
        private Long receiverId;
        private Long senderId;
        private NotifyType type;
        private Long targetId;
        private String content;
        private boolean isRead;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getEventId() { return eventId; }
        public void setEventId(String eventId) { this.eventId = eventId; }
        public Long getReceiverId() { return receiverId; }
        public void setReceiverId(Long receiverId) { this.receiverId = receiverId; }
        public Long getSenderId() { return senderId; }
        public void setSenderId(Long senderId) { this.senderId = senderId; }
        public NotifyType getType() { return type; }
        public void setType(NotifyType type) { this.type = type; }
        public Long getTargetId() { return targetId; }
        public void setTargetId(Long targetId) { this.targetId = targetId; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public boolean isRead() { return isRead; }
        public void setRead(boolean read) { isRead = read; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    class DomainEvent {
        private String eventId;
        private String routingKey;
        private Long receiverId;
        private Long senderId;
        private NotifyType type;
        private Long targetId;
        private String content;

        public DomainEvent() {}

        public DomainEvent(String eventId, String routingKey, Long receiverId, Long senderId,
                           NotifyType type, Long targetId, String content) {
            this.eventId = eventId;
            this.routingKey = routingKey;
            this.receiverId = receiverId;
            this.senderId = senderId;
            this.type = type;
            this.targetId = targetId;
            this.content = content;
        }

        public String getEventId() { return eventId; }
        public void setEventId(String eventId) { this.eventId = eventId; }
        public String getRoutingKey() { return routingKey; }
        public void setRoutingKey(String routingKey) { this.routingKey = routingKey; }
        public Long getReceiverId() { return receiverId; }
        public void setReceiverId(Long receiverId) { this.receiverId = receiverId; }
        public Long getSenderId() { return senderId; }
        public void setSenderId(Long senderId) { this.senderId = senderId; }
        public NotifyType getType() { return type; }
        public void setType(NotifyType type) { this.type = type; }
        public Long getTargetId() { return targetId; }
        public void setTargetId(Long targetId) { this.targetId = targetId; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
    }

    boolean saveIdempotent(Notification notification);
    PageResult<Notification> findByReceiver(Long receiverId, int page, int size);
    long countUnread(Long receiverId);
    void markRead(Long receiverId, Long notificationId);
    void markAllRead(Long receiverId);
}
