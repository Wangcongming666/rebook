package com.rednote.domain.notification;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 1对1 私信聊天领域实体与仓储接口（纯 Java，零框架依赖）
 */
public interface MessageRepository {

    class DirectMessage {
        private Long id;
        private Long senderId;
        private Long receiverId;
        private String content;
        private boolean isRead;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getSenderId() { return senderId; }
        public void setSenderId(Long senderId) { this.senderId = senderId; }
        public Long getReceiverId() { return receiverId; }
        public void setReceiverId(Long receiverId) { this.receiverId = receiverId; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public boolean isRead() { return isRead; }
        public void setRead(boolean read) { isRead = read; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    DirectMessage save(DirectMessage message);
    List<DirectMessage> findRecentForUser(Long userId, int limit);
    List<DirectMessage> findConversation(Long userId, Long peerId, int limit);
    void markConversationRead(Long receiverId, Long senderId);
}
