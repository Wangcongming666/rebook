package com.rednote.application.interaction;

import com.rednote.application.feed.FeedAppService;
import com.rednote.common.BizException;
import com.rednote.common.ErrorCode;
import com.rednote.domain.interaction.InteractionRepository;
import com.rednote.domain.interaction.InteractionRepository.Comment;
import com.rednote.domain.interaction.InteractionRepository.FavoriteFolder;
import com.rednote.domain.interaction.InteractionRepository.Report;
import com.rednote.domain.moderation.ContentFilter;
import com.rednote.domain.note.Note;
import com.rednote.domain.note.NoteRepository;
import com.rednote.domain.note.NoteStatus;
import com.rednote.domain.notification.NotificationRepository.DomainEvent;
import com.rednote.domain.notification.NotificationRepository.NotifyType;
import com.rednote.domain.port.InfrastructurePorts.CachePort;
import com.rednote.domain.port.InfrastructurePorts.EventPublisherPort;
import com.rednote.domain.user.User;
import com.rednote.domain.user.UserRepository;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class InteractionAppService {

    private final NoteRepository noteRepository;
    private final UserRepository userRepository;
    private final InteractionRepository interactionRepository;
    private final EventPublisherPort eventPublisher;
    private final CachePort cachePort;
    private final ContentFilter.SensitiveWordFilter sensitiveWordFilter;

    public record ToggleLikeVO(boolean liked, int likeCount) {}
    public record ToggleFavoriteVO(boolean favorited, int favoriteCount, Long folderId) {}
    public record CreateFolderCmd(@NotBlank(message = "收藏夹名称不能为空") @Size(max = 30) String name, boolean isPublic) {}
    public record CreateCommentCmd(@NotBlank(message = "评论内容不能为空") @Size(max = 500) String content,
                                   Long parentId, Long replyToUserId) {}
    public record CreateReportCmd(@NotBlank(message = "请选择举报类别") String category,
                                  @Size(max = 300) String detail) {}

    public record CommentVO(Long id, Long noteId, Long userId, String userNickname, String userAvatar,
                            Long parentId, Long replyToUserId, String replyToNickname,
                            String content, int likeCount, LocalDateTime createdAt, List<CommentVO> replies) {}

    @Transactional(rollbackFor = Exception.class)
    public ToggleLikeVO toggleLike(Long userId, Long noteId) {
        Note note = requirePublishedNote(noteId);
        if (interactionRepository.existsLike(noteId, userId)) {
            if (interactionRepository.deleteLike(noteId, userId)) {
                noteRepository.adjustLikeCount(noteId, -1);
                cachePort.zIncrementScore(FeedAppService.HOT_NOTES_ZSET_KEY, String.valueOf(noteId), -3.0);
                evictDetail(noteId);
                return new ToggleLikeVO(false, Math.max(0, note.getLikeCount() - 1));
            }
            return new ToggleLikeVO(false, note.getLikeCount());
        } else {
            boolean inserted = interactionRepository.insertLikeIgnoreDuplicate(noteId, userId);
            if (inserted) {
                noteRepository.adjustLikeCount(noteId, 1);
                cachePort.zIncrementScore(FeedAppService.HOT_NOTES_ZSET_KEY, String.valueOf(noteId), 3.0);
                evictDetail(noteId);
                publishIfNotSelf(note.getAuthorId(), userId, "interaction.like", NotifyType.LIKE,
                        noteId, resolveNickname(userId) + " 赞了你的笔记《" + note.getTitle() + "》");
                return new ToggleLikeVO(true, note.getLikeCount() + 1);
            }
            // 并发重复点赞幂等返回
            return new ToggleLikeVO(true, note.getLikeCount());
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public ToggleFavoriteVO toggleFavorite(Long userId, Long noteId, Long folderId) {
        Note note = requirePublishedNote(noteId);
        if (interactionRepository.existsFavorite(noteId, userId)) {
            if (interactionRepository.deleteFavorite(noteId, userId)) {
                noteRepository.adjustFavoriteCount(noteId, -1);
                cachePort.zIncrementScore(FeedAppService.HOT_NOTES_ZSET_KEY, String.valueOf(noteId), -5.0);
                evictDetail(noteId);
                return new ToggleFavoriteVO(false, Math.max(0, note.getFavoriteCount() - 1), null);
            }
            return new ToggleFavoriteVO(false, note.getFavoriteCount(), null);
        } else {
            Long targetFolderId = folderId != null ? folderId : interactionRepository.findOrCreateDefaultFolder(userId).getId();
            boolean inserted = interactionRepository.insertFavoriteIgnoreDuplicate(noteId, userId, targetFolderId);
            if (inserted) {
                noteRepository.adjustFavoriteCount(noteId, 1);
                cachePort.zIncrementScore(FeedAppService.HOT_NOTES_ZSET_KEY, String.valueOf(noteId), 5.0);
                evictDetail(noteId);
                publishIfNotSelf(note.getAuthorId(), userId, "interaction.favorite", NotifyType.FAVORITE,
                        noteId, resolveNickname(userId) + " 收藏了你的笔记《" + note.getTitle() + "》");
                return new ToggleFavoriteVO(true, note.getFavoriteCount() + 1, targetFolderId);
            }
            return new ToggleFavoriteVO(true, note.getFavoriteCount(), targetFolderId);
        }
    }

    public List<FavoriteFolder> listFolders(Long userId) {
        List<FavoriteFolder> folders = interactionRepository.findFoldersByUser(userId);
        if (folders.isEmpty()) {
            return List.of(interactionRepository.findOrCreateDefaultFolder(userId));
        }
        return folders;
    }

    @Transactional(rollbackFor = Exception.class)
    public FavoriteFolder createFolder(Long userId, CreateFolderCmd cmd) {
        return interactionRepository.createFolder(userId, cmd.name().trim(), cmd.isPublic());
    }

    @Transactional(rollbackFor = Exception.class)
    public CommentVO addComment(Long userId, Long noteId, CreateCommentCmd cmd) {
        Note note = requirePublishedNote(noteId);
        Optional<String> violation = sensitiveWordFilter.check("", cmd.content());
        if (violation.isPresent()) {
            throw new BizException(ErrorCode.SENSITIVE_WORD_HIT, violation.get());
        }
        Comment comment = new Comment();
        comment.setNoteId(noteId);
        comment.setUserId(userId);
        comment.setParentId(cmd.parentId() != null ? cmd.parentId() : 0L);
        comment.setReplyToUserId(cmd.replyToUserId());
        comment.setContent(cmd.content().trim());
        comment.setLikeCount(0);
        comment.setStatus(1);
        comment.setCreatedAt(LocalDateTime.now());

        Comment saved = interactionRepository.saveComment(comment);
        noteRepository.adjustCommentCount(noteId, 1);
        cachePort.zIncrementScore(FeedAppService.HOT_NOTES_ZSET_KEY, String.valueOf(noteId), 4.0);
        evictDetail(noteId);

        Long notifyTarget = cmd.replyToUserId() != null ? cmd.replyToUserId() : note.getAuthorId();
        publishIfNotSelf(notifyTarget, userId, "interaction.comment", NotifyType.COMMENT,
                noteId, resolveNickname(userId) + " 评论了你：「" + abbreviate(saved.getContent(), 30) + "」");

        User u = userRepository.findById(userId).orElse(null);
        return new CommentVO(saved.getId(), saved.getNoteId(), userId,
                u != null ? u.getNickname() : "红书用户", u != null ? u.getAvatarUrl() : "",
                saved.getParentId(), saved.getReplyToUserId(),
                saved.getReplyToUserId() != null ? resolveNickname(saved.getReplyToUserId()) : null,
                saved.getContent(), 0, saved.getCreatedAt(), List.of());
    }

    public List<CommentVO> listComments(Long noteId) {
        List<Comment> all = interactionRepository.findCommentsByNoteId(noteId);
        if (all.isEmpty()) {
            return List.of();
        }
        Set<Long> uids = new HashSet<>();
        for (Comment c : all) {
            uids.add(c.getUserId());
            if (c.getReplyToUserId() != null) {
                uids.add(c.getReplyToUserId());
            }
        }
        Map<Long, User> userMap = userRepository.findMapByIds(uids);
        Map<Long, List<CommentVO>> childrenMap = new HashMap<>();
        for (Comment c : all) {
            if (c.getParentId() != null && c.getParentId() > 0) {
                User u = userMap.get(c.getUserId());
                User rt = c.getReplyToUserId() != null ? userMap.get(c.getReplyToUserId()) : null;
                childrenMap.computeIfAbsent(c.getParentId(), k -> new ArrayList<>())
                        .add(new CommentVO(c.getId(), c.getNoteId(), c.getUserId(),
                                u != null ? u.getNickname() : "红书用户", u != null ? u.getAvatarUrl() : "",
                                c.getParentId(), c.getReplyToUserId(), rt != null ? rt.getNickname() : null,
                                c.getContent(), c.getLikeCount(), c.getCreatedAt(), List.of()));
            }
        }
        return all.stream()
                .filter(c -> c.getParentId() == null || c.getParentId() == 0)
                .map(c -> {
                    User u = userMap.get(c.getUserId());
                    return new CommentVO(c.getId(), c.getNoteId(), c.getUserId(),
                            u != null ? u.getNickname() : "红书用户", u != null ? u.getAvatarUrl() : "",
                            0L, null, null, c.getContent(), c.getLikeCount(), c.getCreatedAt(),
                            childrenMap.getOrDefault(c.getId(), List.of()));
                })
                .collect(Collectors.toList());
    }

    @Transactional(rollbackFor = Exception.class)
    public Report submitReport(Long userId, Long noteId, CreateReportCmd cmd) {
        requirePublishedNote(noteId);
        Report report = new Report();
        report.setNoteId(noteId);
        report.setReporterId(userId);
        report.setCategory(cmd.category().trim());
        report.setDetail(cmd.detail() != null ? cmd.detail().trim() : "");
        report.setStatus("PENDING");
        report.setCreatedAt(LocalDateTime.now());
        log.info("收到违规举报 noteId={} reporterId={} category={}", noteId, userId, report.getCategory());
        return interactionRepository.saveReport(report);
    }

    private Note requirePublishedNote(Long noteId) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new BizException(ErrorCode.NOTE_NOT_FOUND));
        if (note.getStatus() != NoteStatus.PUBLISHED) {
            throw new BizException(ErrorCode.CONFLICT, "仅已发布笔记支持互动操作");
        }
        return note;
    }

    private void publishIfNotSelf(Long receiverId, Long senderId, String routingKey,
                                  NotifyType type, Long targetId, String content) {
        if (receiverId != null && !receiverId.equals(senderId)) {
            eventPublisher.publish(new DomainEvent(
                    UUID.randomUUID().toString(), routingKey, receiverId, senderId, type, targetId, content
            ));
        }
    }

    private String resolveNickname(Long userId) {
        return userRepository.findById(userId).map(User::getNickname).orElse("红书用户");
    }

    private void evictDetail(Long noteId) {
        cachePort.delete("rednote:note:detail:" + noteId);
        cachePort.deleteByPrefix("rednote:feed:");
    }

    private String abbreviate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }
}
