package com.rednote.application.notification;

import com.rednote.application.user.AuthAppService.UserBriefVO;
import com.rednote.common.BizException;
import com.rednote.common.ErrorCode;
import com.rednote.domain.moderation.ContentFilter;
import com.rednote.domain.notification.MessageRepository;
import com.rednote.domain.notification.MessageRepository.DirectMessage;
import com.rednote.domain.user.User;
import com.rednote.domain.user.UserRepository;
import com.rednote.domain.user.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class MessageAppService {

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ContentFilter.SensitiveWordFilter sensitiveWordFilter;

    public record SendMsgCmd(@NotBlank(message = "消息内容不能为空") @Size(max = 500) String content) {}

    public record ConversationVO(
            Long peerId, String peerNickname, String peerAvatar,
            String lastMessage, LocalDateTime lastTime, int unreadCount
    ) {}

    public List<ConversationVO> listConversations(Long userId) {
        List<DirectMessage> recent = messageRepository.findRecentForUser(userId, 200);
        Map<Long, DirectMessage> latestByPeer = new LinkedHashMap<>();
        Map<Long, Integer> unreadByPeer = new HashMap<>();

        for (DirectMessage m : recent) {
            Long peerId = m.getSenderId().equals(userId) ? m.getReceiverId() : m.getSenderId();
            latestByPeer.putIfAbsent(peerId, m);
            if (m.getReceiverId().equals(userId) && !m.isRead()) {
                unreadByPeer.merge(peerId, 1, Integer::sum);
            }
        }
        if (latestByPeer.isEmpty()) {
            return List.of();
        }
        Map<Long, User> userMap = userRepository.findMapByIds(latestByPeer.keySet());
        List<ConversationVO> result = new ArrayList<>();
        for (Map.Entry<Long, DirectMessage> e : latestByPeer.entrySet()) {
            User peer = userMap.get(e.getKey());
            DirectMessage last = e.getValue();
            result.add(new ConversationVO(
                    e.getKey(),
                    peer != null ? peer.getNickname() : "红书用户",
                    peer != null ? peer.getAvatarUrl() : "",
                    last.getContent(),
                    last.getCreatedAt(),
                    unreadByPeer.getOrDefault(e.getKey(), 0)
            ));
        }
        return result;
    }

    public List<UserBriefVO> listContacts(Long userId) {
        return userRepository.findAll(0, 30).stream()
                .filter(u -> !u.getId().equals(userId) && u.getRole() == UserRole.USER && u.isActive())
                .map(UserBriefVO::from)
                .toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public List<DirectMessage> listConversationMessages(Long userId, Long peerId) {
        messageRepository.markConversationRead(userId, peerId);
        return messageRepository.findConversation(userId, peerId, 100);
    }

    @Transactional(rollbackFor = Exception.class)
    public DirectMessage sendMessage(Long senderId, Long receiverId, SendMsgCmd cmd) {
        if (senderId.equals(receiverId)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "不能给自己发私信");
        }
        userRepository.findById(receiverId)
                .orElseThrow(() -> new BizException(ErrorCode.NOT_FOUND, "对方用户不存在"));
        Optional<String> violation = sensitiveWordFilter.check("", cmd.content());
        if (violation.isPresent()) {
            throw new BizException(ErrorCode.SENSITIVE_WORD_HIT, violation.get());
        }
        DirectMessage m = new DirectMessage();
        m.setSenderId(senderId);
        m.setReceiverId(receiverId);
        m.setContent(cmd.content().trim());
        m.setRead(false);
        m.setCreatedAt(LocalDateTime.now());
        return messageRepository.save(m);
    }
}
