package com.rednote.application.note;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rednote.application.feed.FeedAppService;
import com.rednote.common.BizException;
import com.rednote.common.ErrorCode;
import com.rednote.common.PageResult;
import com.rednote.domain.moderation.ContentFilter;
import com.rednote.domain.moderation.ModerationRepository;
import com.rednote.domain.moderation.ModerationRepository.ReviewRecord;
import com.rednote.domain.note.Note;
import com.rednote.domain.note.NoteRepository;
import com.rednote.domain.note.NoteStatus;
import com.rednote.domain.note.Topic;
import com.rednote.domain.port.InfrastructurePorts.CachePort;
import com.rednote.domain.user.User;
import com.rednote.domain.user.UserRepository;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NoteAppService {

    private static final String DETAIL_CACHE_PREFIX = "rednote:note:detail:";
    private static final String DETAIL_LOCK_PREFIX = "rednote:lock:note:detail:";
    private static final String NULL_MARKER = "__NULL__";

    private final NoteRepository noteRepository;
    private final UserRepository userRepository;
    private final ModerationRepository moderationRepository;
    private final CachePort cachePort;
    private final ContentFilter.Chain contentFilterChain;
    private final ObjectMapper objectMapper;

    public record SaveNoteCmd(
            @NotBlank(message = "标题不能为空") @Size(min = 2, max = 60, message = "标题长度须为 2~60 字") String title,
            @NotBlank(message = "正文不能为空") String content,
            String coverUrl,
            List<String> imageUrls,
            @NotBlank(message = "频道不能为空") String channel,
            List<String> topics,
            boolean submitImmediately
    ) {}

    public record AppealCmd(@NotBlank(message = "请填写申诉理由") @Size(max = 200) String reason) {}

    public record NoteDetailVO(
            Long id, Long authorId, String authorName, String authorAvatar,
            String title, String content, String coverUrl, List<String> imageUrls,
            String channel, String status, String rejectReason,
            int viewCount, int likeCount, int favoriteCount, int commentCount,
            double hotScore, List<String> topics,
            LocalDateTime publishedAt, LocalDateTime createdAt,
            List<ReviewRecord> reviewHistory
    ) {}

    @Transactional(rollbackFor = Exception.class)
    public NoteDetailVO createNote(Long authorId, SaveNoteCmd cmd) {
        List<String> images = normalizeImages(cmd.coverUrl(), cmd.imageUrls());
        Note note = new Note();
        note.setAuthorId(authorId);
        note.setTitle(cmd.title().trim());
        note.setContent(cmd.content().trim());
        note.setImageUrls(images);
        note.setCoverUrl(images.get(0));
        note.setChannel(cmd.channel().trim());
        note.setStatus(NoteStatus.DRAFT);
        note.setCreatedAt(LocalDateTime.now());
        note.setUpdatedAt(LocalDateTime.now());

        Note saved = noteRepository.save(note);
        bindTopicsIfPresent(saved.getId(), cmd.topics());

        if (cmd.submitImmediately()) {
            submitForReviewInternal(saved, authorId);
        }
        return buildDetailVO(saved, true);
    }

    @Transactional(rollbackFor = Exception.class)
    public NoteDetailVO updateNote(Long authorId, Long noteId, SaveNoteCmd cmd) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new BizException(ErrorCode.NOTE_NOT_FOUND));
        if (!note.getAuthorId().equals(authorId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "只能编辑自己的笔记");
        }
        List<String> images = normalizeImages(cmd.coverUrl(), cmd.imageUrls());
        note.setTitle(cmd.title().trim());
        note.setContent(cmd.content().trim());
        note.setImageUrls(images);
        note.setCoverUrl(images.get(0));
        note.setChannel(cmd.channel().trim());
        note.setUpdatedAt(LocalDateTime.now());

        if (note.getStatus() == NoteStatus.REJECTED) {
            note.backToDraft();
        }
        if (cmd.submitImmediately()) {
            submitForReviewInternal(note, authorId);
        } else {
            if (!noteRepository.updateWithOptimisticLock(note)) {
                throw new BizException(ErrorCode.CONCURRENT_MODIFICATION);
            }
        }
        bindTopicsIfPresent(note.getId(), cmd.topics());
        evictNoteCaches(note.getId());
        return buildDetailVO(note, true);
    }

    @Transactional(rollbackFor = Exception.class)
    public NoteDetailVO submitNote(Long authorId, Long noteId) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new BizException(ErrorCode.NOTE_NOT_FOUND));
        if (!note.getAuthorId().equals(authorId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "只能提交自己的笔记");
        }
        submitForReviewInternal(note, authorId);
        evictNoteCaches(noteId);
        return buildDetailVO(note, true);
    }

    @Transactional(rollbackFor = Exception.class)
    public NoteDetailVO appealNote(Long authorId, Long noteId, AppealCmd cmd) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new BizException(ErrorCode.NOTE_NOT_FOUND));
        if (!note.getAuthorId().equals(authorId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "只能申诉自己的笔记");
        }
        NoteStatus from = note.getStatus();
        note.appeal(cmd.reason());
        if (!noteRepository.updateWithOptimisticLock(note)) {
            throw new BizException(ErrorCode.CONCURRENT_MODIFICATION);
        }
        recordTransition(noteId, authorId, "APPEAL", from, note.getStatus(), cmd.reason());
        evictNoteCaches(noteId);
        return buildDetailVO(note, true);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteNote(Long userId, boolean isAdmin, Long noteId) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new BizException(ErrorCode.NOTE_NOT_FOUND));
        if (!isAdmin && !note.getAuthorId().equals(userId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权删除他人笔记");
        }
        noteRepository.deleteById(noteId);
        evictNoteCaches(noteId);
    }

    public NoteDetailVO getNoteDetail(Long noteId, Long viewerId, boolean isAdmin) {
        Note note = loadNoteWithCacheProtection(noteId);
        if (!note.isVisibleTo(viewerId, isAdmin)) {
            throw new BizException(ErrorCode.DATA_SCOPE_DENIED, "该笔记尚未发布或已下架，暂无查看权限");
        }
        if (note.getStatus() == NoteStatus.PUBLISHED) {
            noteRepository.incrementViewCount(noteId);
            note.setViewCount(note.getViewCount() + 1);
            note.setHotScore(Math.round((note.getHotScore() + 0.1) * 10.0) / 10.0);
            cachePort.zIncrementScore(FeedAppService.HOT_NOTES_ZSET_KEY, String.valueOf(noteId), 0.1);
        }
        boolean includeHistory = isAdmin || (viewerId != null && viewerId.equals(note.getAuthorId()));
        return buildDetailVO(note, includeHistory);
    }

    /**
     * 笔记详情读路径缓存三问防护（对应运行视图图 6-3）：
     * 1. 空值占位符 __NULL__（TTL 60s）防缓存穿透
     * 2. 分布式互斥锁 rednote:lock:note:detail:{id} 防缓存击穿
     * 3. 随机 TTL（300s + 0~60s）防缓存雪崩
     */
    private Note loadNoteWithCacheProtection(Long noteId) {
        String cacheKey = DETAIL_CACHE_PREFIX + noteId;
        Optional<String> cached = cachePort.get(cacheKey);
        if (cached.isPresent()) {
            if (NULL_MARKER.equals(cached.get())) {
                throw new BizException(ErrorCode.NOTE_NOT_FOUND);
            }
            try {
                return objectMapper.readValue(cached.get(), Note.class);
            } catch (Exception e) {
                log.warn("解析笔记详情缓存失败 noteId={} err={}", noteId, e.getMessage());
            }
        }

        String lockKey = DETAIL_LOCK_PREFIX + noteId;
        boolean locked = cachePort.tryLock(lockKey, 3000L);
        try {
            if (locked) {
                Optional<String> secondRead = cachePort.get(cacheKey);
                if (secondRead.isPresent()) {
                    if (NULL_MARKER.equals(secondRead.get())) {
                        throw new BizException(ErrorCode.NOTE_NOT_FOUND);
                    }
                    try {
                        return objectMapper.readValue(secondRead.get(), Note.class);
                    } catch (Exception e) {
                        log.warn("二次解析笔记详情缓存失败 noteId={} err={}", noteId, e.getMessage());
                    }
                }
            }

            Optional<Note> dbNote = noteRepository.findById(noteId);
            if (dbNote.isEmpty()) {
                if (locked) {
                    cachePort.set(cacheKey, NULL_MARKER, 60L);
                }
                throw new BizException(ErrorCode.NOTE_NOT_FOUND);
            }
            Note found = dbNote.get();
            if (locked && found.getStatus() == NoteStatus.PUBLISHED) {
                try {
                    cachePort.setWithJitter(cacheKey, objectMapper.writeValueAsString(found), 300L, 60L);
                } catch (Exception e) {
                    log.warn("写入笔记详情缓存失败 noteId={} err={}", noteId, e.getMessage());
                }
            }
            return found;
        } finally {
            if (locked) {
                cachePort.unlock(lockKey);
            }
        }
    }

    public PageResult<Note> listMyNotes(Long authorId, String statusStr, int page, int size) {
        NoteStatus status = (statusStr == null || statusStr.isBlank()) ? null : NoteStatus.valueOf(statusStr);
        return noteRepository.findByAuthor(authorId, status, Math.max(page, 1), Math.min(Math.max(size, 1), 50));
    }

    private void submitForReviewInternal(Note note, Long operatorId) {
        NoteStatus from = note.getStatus();
        Optional<String> violation = contentFilterChain.execute(note.getTitle(), note.getContent());
        if (violation.isPresent()) {
            note.autoReject("机审拦截：" + violation.get());
            if (!noteRepository.updateWithOptimisticLock(note)) {
                throw new BizException(ErrorCode.CONCURRENT_MODIFICATION);
            }
            recordTransition(note.getId(), operatorId, "AUTO_REJECT", from, note.getStatus(), violation.get());
            log.info("笔记触发机审拦截 noteId={} reason={}", note.getId(), violation.get());
        } else {
            note.submitForReview();
            if (!noteRepository.updateWithOptimisticLock(note)) {
                throw new BizException(ErrorCode.CONCURRENT_MODIFICATION);
            }
            recordTransition(note.getId(), operatorId, "SUBMIT", from, note.getStatus(), "提交人工审核");
            log.info("笔记已提交人工审核 noteId={}", note.getId());
        }
    }

    private void recordTransition(Long noteId, Long operatorId, String action, NoteStatus from, NoteStatus to, String reason) {
        ReviewRecord rec = new ReviewRecord();
        rec.setNoteId(noteId);
        rec.setOperatorId(operatorId);
        rec.setAction(action);
        rec.setFromStatus(from.name());
        rec.setToStatus(to.name());
        rec.setReason(reason);
        rec.setCreatedAt(LocalDateTime.now());
        moderationRepository.saveRecord(rec);
    }

    private void bindTopicsIfPresent(Long noteId, List<String> topicNames) {
        if (topicNames == null || topicNames.isEmpty()) {
            return;
        }
        List<Long> ids = new ArrayList<>();
        for (String raw : topicNames) {
            if (raw != null && !raw.isBlank()) {
                String cleaned = raw.trim().replace("#", "");
                if (!cleaned.isEmpty()) {
                    Topic topic = noteRepository.findOrCreateTopic(cleaned);
                    ids.add(topic.getId());
                }
            }
        }
        if (!ids.isEmpty()) {
            noteRepository.bindTopics(noteId, ids);
        }
    }

    private List<String> normalizeImages(String coverUrl, List<String> imageUrls) {
        List<String> list = new ArrayList<>();
        if (imageUrls != null) {
            for (String u : imageUrls) {
                if (u != null && !u.isBlank()) {
                    list.add(u.trim());
                }
            }
        }
        if (list.isEmpty() && coverUrl != null && !coverUrl.isBlank()) {
            list.add(coverUrl.trim());
        }
        if (list.isEmpty()) {
            list.add("https://images.unsplash.com/photo-1517248135467-4c7edcad34c4?w=800&auto=format&fit=crop");
        }
        return list;
    }

    private void evictNoteCaches(Long noteId) {
        cachePort.delete(DETAIL_CACHE_PREFIX + noteId);
        cachePort.deleteByPrefix("rednote:feed:");
        cachePort.zRemove(FeedAppService.HOT_NOTES_ZSET_KEY, String.valueOf(noteId));
    }

    private NoteDetailVO buildDetailVO(Note note, boolean includeHistory) {
        User author = userRepository.findById(note.getAuthorId()).orElse(null);
        List<String> topics = noteRepository.findTopicsByNoteId(note.getId()).stream().map(Topic::getName).toList();
        List<ReviewRecord> history = includeHistory ? moderationRepository.findRecordsByNoteId(note.getId()) : List.of();
        return new NoteDetailVO(
                note.getId(), note.getAuthorId(),
                author != null ? author.getNickname() : "红书用户",
                author != null ? author.getAvatarUrl() : "",
                note.getTitle(), note.getContent(), note.getCoverUrl(), note.getImageUrls(),
                note.getChannel(), note.getStatus().name(), note.getRejectReason(),
                note.getViewCount(), note.getLikeCount(), note.getFavoriteCount(), note.getCommentCount(),
                note.getHotScore(), topics, note.getPublishedAt(), note.getCreatedAt(), history
        );
    }
}
