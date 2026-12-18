package com.rednote.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.rednote.application.feed.FeedAppService;
import com.rednote.application.note.NoteAppService;
import com.rednote.common.BizException;
import com.rednote.common.ErrorCode;
import com.rednote.common.PageResult;
import com.rednote.domain.interaction.InteractionRepository;
import com.rednote.domain.moderation.ContentFilter;
import com.rednote.domain.moderation.ModerationRepository;
import com.rednote.domain.note.Note;
import com.rednote.domain.note.NoteRepository;
import com.rednote.domain.note.NoteStatus;
import com.rednote.domain.port.InfrastructurePorts.CachePort;
import com.rednote.domain.user.User;
import com.rednote.domain.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FeedAndNoteCacheTest {

    @Mock private NoteRepository noteRepository;
    @Mock private UserRepository userRepository;
    @Mock private InteractionRepository interactionRepository;
    @Mock private ModerationRepository moderationRepository;
    @Mock private CachePort cachePort;

    private ObjectMapper objectMapper;
    private FeedAppService feedAppService;
    private NoteAppService noteAppService;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        feedAppService = new FeedAppService(noteRepository, userRepository, interactionRepository, cachePort, objectMapper);
        noteAppService = new NoteAppService(
                noteRepository, userRepository, moderationRepository, cachePort,
                new ContentFilter.Chain(List.of()), objectMapper
        );
    }

    private Note buildPublishedNote(Long id, double hotScore) {
        Note n = new Note();
        n.setId(id);
        n.setAuthorId(2L);
        n.setTitle("测试笔记-" + id);
        n.setContent("正文内容");
        n.setCoverUrl("https://example.com/a.jpg");
        n.setImageUrls(List.of("https://example.com/a.jpg"));
        n.setChannel("旅行");
        n.setStatus(NoteStatus.PUBLISHED);
        n.setHotScore(hotScore);
        return n;
    }

    @Test
    void shouldServeDiscoverFeedFromHotZSetWhenPageCacheMisses() {
        Note n1 = buildPublishedNote(10L, 95.0);
        Note n2 = buildPublishedNote(20L, 80.0);
        User author = new User();
        author.setId(2L);
        author.setNickname("旅行家");

        when(cachePort.get("rednote:feed:discover:推荐:all:1:16")).thenReturn(Optional.empty());
        when(cachePort.zRevRange(FeedAppService.HOT_NOTES_ZSET_KEY, 0, 15)).thenReturn(List.of("10", "20"));
        when(noteRepository.findPublishedByIds(List.of(10L, 20L))).thenReturn(List.of(n2, n1));
        when(noteRepository.countByStatus(NoteStatus.PUBLISHED)).thenReturn(2L);
        when(userRepository.findMapByIds(Set.of(2L))).thenReturn(Map.of(2L, author));

        var res = feedAppService.queryDiscoverFeed(null, null, null, 1, 16, null);

        assertEquals(2, res.getRecords().size());
        assertEquals(10L, res.getRecords().get(0).id());
        assertEquals(20L, res.getRecords().get(1).id());
        verify(cachePort).setWithJitter(eq("rednote:feed:discover:推荐:all:1:16"), anyString(), eq(60L), eq(25L));
        verify(noteRepository, never()).findPublishedFeed(any(), any(), any(), anyInt(), anyInt());
    }

    @Test
    void shouldUseMutexLockAndSeedZSetOnFeedCacheMiss() {
        Note n1 = buildPublishedNote(11L, 55.0);
        User author = new User();
        author.setId(2L);
        author.setNickname("美食家");

        when(cachePort.get("rednote:feed:discover:推荐:all:1:16")).thenReturn(Optional.empty());
        when(cachePort.zRevRange(FeedAppService.HOT_NOTES_ZSET_KEY, 0, 15)).thenReturn(List.of());
        when(cachePort.tryLock("rednote:lock:feed:discover:推荐:all:1:16", 3000L)).thenReturn(true);
        when(noteRepository.findPublishedFeed(null, null, null, 1, 16))
                .thenReturn(PageResult.of(List.of(n1), 1L, 1, 16));
        when(noteRepository.findPublishedFeed(null, null, null, 1, 100))
                .thenReturn(PageResult.of(List.of(n1), 1L, 1, 100));
        when(userRepository.findMapByIds(Set.of(2L))).thenReturn(Map.of(2L, author));

        var res = feedAppService.queryDiscoverFeed(null, null, null, 1, 16, null);

        assertEquals(1, res.getRecords().size());
        verify(cachePort).tryLock("rednote:lock:feed:discover:推荐:all:1:16", 3000L);
        verify(cachePort).zAdd(FeedAppService.HOT_NOTES_ZSET_KEY, "11", 55.0);
        verify(cachePort).unlock("rednote:lock:feed:discover:推荐:all:1:16");
    }

    @Test
    void shouldFallbackToDbWhenHotZSetIsPartiallyPopulated() {
        Note n1 = buildPublishedNote(10L, 95.0);
        Note n2 = buildPublishedNote(20L, 80.0);
        Note n3 = buildPublishedNote(30L, 70.0);
        User author = new User();
        author.setId(2L);
        author.setNickname("旅行家");

        when(cachePort.get("rednote:feed:discover:推荐:all:1:16")).thenReturn(Optional.empty());
        // 模拟热榜 ZSet 中只有 2 条残缺数据，而数据库共有 3 条已发布笔记
        when(cachePort.zRevRange(FeedAppService.HOT_NOTES_ZSET_KEY, 0, 15)).thenReturn(List.of("10", "20"));
        when(noteRepository.findPublishedByIds(List.of(10L, 20L))).thenReturn(List.of(n1, n2));
        when(noteRepository.countByStatus(NoteStatus.PUBLISHED)).thenReturn(3L);
        when(cachePort.tryLock("rednote:lock:feed:discover:推荐:all:1:16", 3000L)).thenReturn(true);
        when(noteRepository.findPublishedFeed(null, null, null, 1, 16))
                .thenReturn(PageResult.of(List.of(n1, n2, n3), 3L, 1, 16));
        when(noteRepository.findPublishedFeed(null, null, null, 1, 100))
                .thenReturn(PageResult.of(List.of(n1, n2, n3), 3L, 1, 100));
        when(userRepository.findMapByIds(Set.of(2L))).thenReturn(Map.of(2L, author));

        var res = feedAppService.queryDiscoverFeed(null, null, null, 1, 16, null);

        assertEquals(3, res.getRecords().size());
        verify(cachePort).zAdd(FeedAppService.HOT_NOTES_ZSET_KEY, "30", 70.0);
    }

    @Test
    void shouldCacheNullPlaceholderForNonExistentNoteAgainstPenetration() {
        when(cachePort.get("rednote:note:detail:999")).thenReturn(Optional.empty());
        when(cachePort.tryLock("rednote:lock:note:detail:999", 3000L)).thenReturn(true);
        when(noteRepository.findById(999L)).thenReturn(Optional.empty());

        BizException ex = assertThrows(BizException.class,
                () -> noteAppService.getNoteDetail(999L, null, false));

        assertEquals(ErrorCode.NOTE_NOT_FOUND, ex.getErrorCode());
        verify(cachePort).set("rednote:note:detail:999", "__NULL__", 60L);
        verify(cachePort).unlock("rednote:lock:note:detail:999");
    }

    @Test
    void shouldUseMutexLockAndCachePublishedNoteDetail() {
        Note n = buildPublishedNote(33L, 42.0);
        User author = new User();
        author.setId(2L);
        author.setNickname("摄影师");

        when(cachePort.get("rednote:note:detail:33")).thenReturn(Optional.empty());
        when(cachePort.tryLock("rednote:lock:note:detail:33", 3000L)).thenReturn(true);
        when(noteRepository.findById(33L)).thenReturn(Optional.of(n));
        when(userRepository.findById(2L)).thenReturn(Optional.of(author));
        when(noteRepository.findTopicsByNoteId(33L)).thenReturn(List.of());

        var vo = noteAppService.getNoteDetail(33L, null, false);

        assertEquals(33L, vo.id());
        assertEquals(1, vo.viewCount());
        verify(cachePort).setWithJitter(eq("rednote:note:detail:33"), anyString(), eq(300L), eq(60L));
        verify(cachePort).zIncrementScore(FeedAppService.HOT_NOTES_ZSET_KEY, "33", 0.1);
        verify(cachePort).unlock("rednote:lock:note:detail:33");
    }
}
