package com.rednote.controller;

import com.rednote.application.notification.NotificationAppService;
import com.rednote.common.PageResult;
import com.rednote.common.Result;
import com.rednote.common.SecurityContextHolderUtil;
import com.rednote.domain.notification.NotificationRepository.Notification;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationAppService notificationAppService;

    @GetMapping
    public Result<PageResult<Notification>> list(@RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return Result.ok(notificationAppService.listMyNotifications(SecurityContextHolderUtil.currentUserId(), page, size));
    }

    @GetMapping("/unread-count")
    public Result<Map<String, Long>> unreadCount() {
        return Result.ok(Map.of("count", notificationAppService.getUnreadCount(SecurityContextHolderUtil.currentUserId())));
    }

    @PutMapping("/{id}/read")
    public Result<Void> markRead(@PathVariable Long id) {
        notificationAppService.markRead(SecurityContextHolderUtil.currentUserId(), id);
        return Result.ok();
    }

    @PutMapping("/read-all")
    public Result<Void> markAllRead() {
        notificationAppService.markAllRead(SecurityContextHolderUtil.currentUserId());
        return Result.ok();
    }
}
