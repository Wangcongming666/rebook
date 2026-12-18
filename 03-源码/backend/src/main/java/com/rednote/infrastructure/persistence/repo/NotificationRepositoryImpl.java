package com.rednote.infrastructure.persistence.repo;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rednote.common.PageResult;
import com.rednote.domain.notification.NotificationRepository;
import com.rednote.infrastructure.persistence.mapper.NotificationMapper;
import com.rednote.infrastructure.persistence.po.NotificationPO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NotificationRepositoryImpl implements NotificationRepository {

    private final NotificationMapper notificationMapper;

    @Override
    public boolean saveIdempotent(Notification n) {
        try {
            NotificationPO po = new NotificationPO();
            po.setEventId(n.getEventId());
            po.setReceiverId(n.getReceiverId());
            po.setSenderId(n.getSenderId());
            po.setType(n.getType().name());
            po.setTargetId(n.getTargetId());
            po.setContent(n.getContent());
            po.setIsRead(n.isRead() ? 1 : 0);
            po.setCreatedAt(n.getCreatedAt());
            return notificationMapper.insert(po) > 0;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    @Override
    public PageResult<Notification> findByReceiver(Long receiverId, int page, int size) {
        Page<NotificationPO> res = notificationMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<NotificationPO>()
                        .eq(NotificationPO::getReceiverId, receiverId)
                        .orderByDesc(NotificationPO::getCreatedAt));
        return PageResult.of(res.getRecords().stream().map(this::toDomain).toList(), res.getTotal(), page, size);
    }

    @Override
    public long countUnread(Long receiverId) {
        return notificationMapper.selectCount(new LambdaQueryWrapper<NotificationPO>()
                .eq(NotificationPO::getReceiverId, receiverId)
                .eq(NotificationPO::getIsRead, 0));
    }

    @Override
    public void markRead(Long receiverId, Long notificationId) {
        notificationMapper.update(null, new LambdaUpdateWrapper<NotificationPO>()
                .eq(NotificationPO::getId, notificationId)
                .eq(NotificationPO::getReceiverId, receiverId)
                .set(NotificationPO::getIsRead, 1));
    }

    @Override
    public void markAllRead(Long receiverId) {
        notificationMapper.update(null, new LambdaUpdateWrapper<NotificationPO>()
                .eq(NotificationPO::getReceiverId, receiverId)
                .eq(NotificationPO::getIsRead, 0)
                .set(NotificationPO::getIsRead, 1));
    }

    private Notification toDomain(NotificationPO po) {
        Notification n = new Notification();
        n.setId(po.getId());
        n.setEventId(po.getEventId());
        n.setReceiverId(po.getReceiverId());
        n.setSenderId(po.getSenderId());
        n.setType(NotifyType.valueOf(po.getType()));
        n.setTargetId(po.getTargetId());
        n.setContent(po.getContent());
        n.setRead(po.getIsRead() != null && po.getIsRead() == 1);
        n.setCreatedAt(po.getCreatedAt());
        return n;
    }
}
