package com.rednote.infrastructure.persistence.repo;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.rednote.domain.notification.MessageRepository;
import com.rednote.infrastructure.persistence.mapper.DirectMessageMapper;
import com.rednote.infrastructure.persistence.po.DirectMessagePO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class MessageRepositoryImpl implements MessageRepository {

    private final DirectMessageMapper mapper;

    @Override
    public DirectMessage save(DirectMessage m) {
        DirectMessagePO po = new DirectMessagePO();
        po.setSenderId(m.getSenderId());
        po.setReceiverId(m.getReceiverId());
        po.setContent(m.getContent());
        po.setIsRead(m.isRead() ? 1 : 0);
        po.setCreatedAt(m.getCreatedAt());
        mapper.insert(po);
        m.setId(po.getId());
        return m;
    }

    @Override
    public List<DirectMessage> findRecentForUser(Long userId, int limit) {
        return mapper.selectList(new LambdaQueryWrapper<DirectMessagePO>()
                        .and(w -> w.eq(DirectMessagePO::getSenderId, userId)
                                .or().eq(DirectMessagePO::getReceiverId, userId))
                        .orderByDesc(DirectMessagePO::getCreatedAt)
                        .last("LIMIT " + limit))
                .stream().map(this::toDomain).toList();
    }

    @Override
    public List<DirectMessage> findConversation(Long userId, Long peerId, int limit) {
        return mapper.selectList(new LambdaQueryWrapper<DirectMessagePO>()
                        .and(w -> w.and(a -> a.eq(DirectMessagePO::getSenderId, userId).eq(DirectMessagePO::getReceiverId, peerId))
                                .or(b -> b.eq(DirectMessagePO::getSenderId, peerId).eq(DirectMessagePO::getReceiverId, userId)))
                        .orderByAsc(DirectMessagePO::getCreatedAt)
                        .last("LIMIT " + limit))
                .stream().map(this::toDomain).toList();
    }

    @Override
    public void markConversationRead(Long receiverId, Long senderId) {
        mapper.update(null, new LambdaUpdateWrapper<DirectMessagePO>()
                .eq(DirectMessagePO::getReceiverId, receiverId)
                .eq(DirectMessagePO::getSenderId, senderId)
                .eq(DirectMessagePO::getIsRead, 0)
                .set(DirectMessagePO::getIsRead, 1));
    }

    private DirectMessage toDomain(DirectMessagePO po) {
        DirectMessage m = new DirectMessage();
        m.setId(po.getId());
        m.setSenderId(po.getSenderId());
        m.setReceiverId(po.getReceiverId());
        m.setContent(po.getContent());
        m.setRead(po.getIsRead() != null && po.getIsRead() == 1);
        m.setCreatedAt(po.getCreatedAt());
        return m;
    }
}
