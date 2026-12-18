package com.rednote.application.feed;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rednote.common.PageResult;
import com.rednote.domain.interaction.InteractionRepository;
import com.rednote.domain.note.Note;
import com.rednote.domain.note.NoteRepository;
import com.rednote.domain.note.NoteStatus;
import com.rednote.domain.note.Topic;
import com.rednote.domain.port.InfrastructurePorts.CachePort;
import com.rednote.domain.user.User;
import com.rednote.domain.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 发现流、关注流与热榜服务：
 * - 发现流采用 Redis Cache-Aside + 互斥锁防击穿 + 随机 TTL 防雪崩
 * - 默认推荐热榜基于 Redis ZSet（rednote:hot:notes）维护实时热度排行
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FeedAppService {

    public static final String HOT_NOTES_ZSET_KEY = "rednote:hot:notes";
    private static final String FEED_CACHE_PREFIX = "rednote:feed:discover:";
    private static final String FEED_LOCK_PREFIX = "rednote:lock:feed:discover:";
    private static final String HOT_TOPICS_CACHE_PREFIX = "rednote:feed:topics:hot:";
    private static final long FEED_BASE_TTL_SECONDS = 60L;
    private static final long FEED_JITTER_SECONDS = 25L;
    private static final long LOCK_TTL_MILLIS = 3000L;

    private final NoteRepository noteRepository;
    private final UserRepository userRepository;
    private final InteractionRepository interactionRepository;
    private final CachePort cachePort;
    private final ObjectMapper objectMapper;

    public record NoteCardVO(
            Long id, Long authorId, String authorName, String authorAvatar,
            String title, String coverUrl, List<String> imageUrls, String channel,
            int viewCount, int likeCount, int favoriteCount, int commentCount,
            double hotScore, boolean liked, boolean favorited,
            LocalDateTime publishedAt
    ) {}

    public PageResult<NoteCardVO> queryDiscoverFeed(String channel, String keyword, Long topicId,
                                                    int page, int size, Long viewerId) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 50);

        // 带关键词的即时搜索不走公共列表缓存，避免缓存键碎片化
        if (keyword != null && !keyword.isBlank()) {
            PageResult<Note> searchPage = noteRepository.findPublishedFeed(channel, keyword, topicId, safePage, safeSize);
            return enrichCards(searchPage, viewerId);
        }

        String normalizedChannel = (channel == null || channel.isBlank() || "全部".equals(channel)) ? "推荐" : channel.trim();
        boolean isDefaultHotFeed = "推荐".equals(normalizedChannel) && topicId == null;
        String cacheKey = FEED_CACHE_PREFIX + normalizedChannel + ":" + (topicId != null ? topicId : "all") + ":" + safePage + ":" + safeSize;

        // 1. 尝试命中发现流分页缓存
        PageResult<Note> cachedPage = readCachedNotePage(cacheKey);
        if (cachedPage != null) {
            return enrichCards(cachedPage, viewerId);
        }

        // 2. 默认推荐流优先尝试命中 Redis 热榜 ZSet
        if (isDefaultHotFeed) {
            PageResult<Note> zsetPage = queryFromHotZSet(safePage, safeSize);
            if (zsetPage != null) {
                writeCachedNotePage(cacheKey, zsetPage);
                return enrichCards(zsetPage, viewerId);
            }
        }

        // 3. 缓存未命中时使用 Redis 互斥锁防缓存击穿，回源 MySQL 并回填缓存与热榜 ZSet
        String lockKey = FEED_LOCK_PREFIX + normalizedChannel + ":" + (topicId != null ? topicId : "all") + ":" + safePage + ":" + safeSize;
        boolean locked = cachePort.tryLock(lockKey, LOCK_TTL_MILLIS);
        try {
            if (locked) {
                PageResult<Note> doubleCheck = readCachedNotePage(cacheKey);
                if (doubleCheck != null) {
                    return enrichCards(doubleCheck, viewerId);
                }
            }
            PageResult<Note> dbPage = noteRepository.findPublishedFeed(channel, null, topicId, safePage, safeSize);
            if (locked) {
                writeCachedNotePage(cacheKey, dbPage);
                if (isDefaultHotFeed) {
                    // 冷启动回填热榜 ZSet 时同步足够多的已发布笔记，避免小分页请求（如 size=2）导致热榜残缺
                    PageResult<Note> warmPage = (safePage == 1 && safeSize >= 50)
                            ? dbPage
                            : noteRepository.findPublishedFeed(null, null, null, 1, 100);
                    syncHotRankingZSet(warmPage.getRecords());
                }
            }
            return enrichCards(dbPage, viewerId);
        } finally {
            if (locked) {
                cachePort.unlock(lockKey);
            }
        }
    }

    public PageResult<NoteCardVO> queryFollowingFeed(Long viewerId, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 50);
        List<Long> followeeIds = userRepository.findFolloweeIds(viewerId);
        if (followeeIds.isEmpty()) {
            return PageResult.of(List.of(), 0, safePage, safeSize);
        }
        PageResult<Note> notePage = noteRepository.findPublishedByAuthorIds(followeeIds, safePage, safeSize);
        return enrichCards(notePage, viewerId);
    }

    public List<Topic> getHotTopics(int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 30);
        String cacheKey = HOT_TOPICS_CACHE_PREFIX + safeLimit;
        Optional<String> cached = cachePort.get(cacheKey);
        if (cached.isPresent()) {
            try {
                return objectMapper.readValue(cached.get(), new TypeReference<>() {});
            } catch (Exception e) {
                log.warn("解析热门话题缓存失败 key={} err={}", cacheKey, e.getMessage());
            }
        }
        List<Topic> topics = noteRepository.findHotTopics(safeLimit);
        try {
            cachePort.setWithJitter(cacheKey, objectMapper.writeValueAsString(topics), 120L, 30L);
        } catch (Exception e) {
            log.warn("写入热门话题缓存失败 key={} err={}", cacheKey, e.getMessage());
        }
        return topics;
    }

    private PageResult<Note> queryFromHotZSet(int page, int size) {
        long start = (long) (page - 1) * size;
        long end = start + size - 1;
        List<String> idStrs = cachePort.zRevRange(HOT_NOTES_ZSET_KEY, start, end);
        if (idStrs == null || idStrs.isEmpty()) {
            return null;
        }
        List<Long> orderedIds = new ArrayList<>(idStrs.size());
        for (String idStr : idStrs) {
            try {
                orderedIds.add(Long.parseLong(idStr));
            } catch (NumberFormatException ignored) {
                // ignore malformed member
            }
        }
        if (orderedIds.isEmpty()) {
            return null;
        }
        List<Note> found = noteRepository.findPublishedByIds(orderedIds);
        if (found.isEmpty()) {
            return null;
        }
        Map<Long, Note> byId = found.stream().collect(Collectors.toMap(Note::getId, Function.identity(), (a, b) -> a));
        List<Note> orderedNotes = orderedIds.stream()
                .map(byId::get)
                .filter(n -> n != null && n.getStatus() == NoteStatus.PUBLISHED)
                .toList();
        if (orderedNotes.isEmpty()) {
            return null;
        }
        long total = noteRepository.countByStatus(NoteStatus.PUBLISHED);
        int expectedCount = (int) Math.min(size, Math.max(0L, total - start));
        if (orderedNotes.size() < expectedCount) {
            return null;
        }
        return PageResult.of(orderedNotes, total, page, size);
    }

    private void syncHotRankingZSet(List<Note> notes) {
        if (notes == null || notes.isEmpty()) {
            return;
        }
        for (Note n : notes) {
            if (n.getId() != null && n.getStatus() == NoteStatus.PUBLISHED) {
                cachePort.zAdd(HOT_NOTES_ZSET_KEY, String.valueOf(n.getId()), n.getHotScore());
            }
        }
    }

    private PageResult<Note> readCachedNotePage(String cacheKey) {
        Optional<String> raw = cachePort.get(cacheKey);
        if (raw.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.readValue(raw.get(), new TypeReference<>() {});
        } catch (Exception e) {
            log.warn("解析发现流缓存失败 key={} err={}", cacheKey, e.getMessage());
            return null;
        }
    }

    private void writeCachedNotePage(String cacheKey, PageResult<Note> page) {
        try {
            cachePort.setWithJitter(cacheKey, objectMapper.writeValueAsString(page), FEED_BASE_TTL_SECONDS, FEED_JITTER_SECONDS);
        } catch (Exception e) {
            log.warn("写入发现流缓存失败 key={} err={}", cacheKey, e.getMessage());
        }
    }

    private PageResult<NoteCardVO> enrichCards(PageResult<Note> notePage, Long viewerId) {
        List<Note> notes = notePage.getRecords();
        if (notes == null || notes.isEmpty()) {
            return PageResult.of(List.of(), notePage.getTotal(), notePage.getPage(), notePage.getSize());
        }
        Set<Long> authorIds = notes.stream().map(Note::getAuthorId).collect(Collectors.toSet());
        Set<Long> noteIds = notes.stream().map(Note::getId).collect(Collectors.toSet());
        Map<Long, User> userMap = userRepository.findMapByIds(authorIds);
        Set<Long> likedIds = viewerId != null ? interactionRepository.findLikedNoteIds(viewerId, noteIds) : Collections.emptySet();
        Set<Long> favIds = viewerId != null ? interactionRepository.findFavoritedNoteIds(viewerId, noteIds) : Collections.emptySet();

        List<NoteCardVO> cards = notes.stream().map(n -> {
            User author = userMap.get(n.getAuthorId());
            return new NoteCardVO(
                    n.getId(), n.getAuthorId(),
                    author != null ? author.getNickname() : "红书用户",
                    author != null ? author.getAvatarUrl() : "",
                    n.getTitle(), n.getCoverUrl(), n.getImageUrls(), n.getChannel(),
                    n.getViewCount(), n.getLikeCount(), n.getFavoriteCount(), n.getCommentCount(),
                    n.getHotScore(), likedIds.contains(n.getId()), favIds.contains(n.getId()),
                    n.getPublishedAt()
            );
        }).toList();
        return PageResult.of(cards, notePage.getTotal(), notePage.getPage(), notePage.getSize());
    }
}
