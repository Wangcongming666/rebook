package com.rednote.application.notification;

import com.rednote.common.PageResult;
import com.rednote.domain.notification.NotificationRepository;
import com.rednote.domain.notification.NotificationRepository.Notification;
import com.rednote.domain.port.InfrastructurePorts.CachePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationAppService {

    private static final String UNREAD_KEY_PREFIX = "rednote:notify:unread:";

    private final NotificationRepository notificationRepository;
    private final CachePort cachePort;

    public PageResult<Notification> listMyNotifications(Long userId, int page, int size) {
        return notificationRepository.findByReceiver(userId, Math.max(page, 1), Math.min(Math.max(size, 1), 50));
    }

    public long getUnreadCount(Long userId) {
        String key = UNREAD_KEY_PREFIX + userId;
        return cachePort.get(key)
                .map(val -> {
                    try {
                        return Math.max(0L, Long.parseLong(val));
                    } catch (NumberFormatException e) {
                        return notificationRepository.countUnread(userId);
                    }
                })
                .orElseGet(() -> {
                    long count = notificationRepository.countUnread(userId);
                    cachePort.set(key, String.valueOf(count), 86400);
                    return count;
                });
    }

    @Transactional(rollbackFor = Exception.class)
    public void markRead(Long userId, Long notificationId) {
        notificationRepository.markRead(userId, notificationId);
        cachePort.delete(UNREAD_KEY_PREFIX + userId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void markAllRead(Long userId) {
        notificationRepository.markAllRead(userId);
        cachePort.set(UNREAD_KEY_PREFIX + userId, "0", 86400);
    }
}
