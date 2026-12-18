package com.rednote.application;

import com.rednote.application.interaction.InteractionAppService;
import com.rednote.application.interaction.InteractionAppService.CreateCommentCmd;
import com.rednote.application.interaction.InteractionAppService.ToggleLikeVO;
import com.rednote.common.BizException;
import com.rednote.common.ErrorCode;
import com.rednote.domain.interaction.InteractionRepository;
import com.rednote.domain.moderation.ContentFilter;
import com.rednote.domain.note.Note;
import com.rednote.domain.note.NoteRepository;
import com.rednote.domain.note.NoteStatus;
import com.rednote.domain.port.InfrastructurePorts.CachePort;
import com.rednote.domain.port.InfrastructurePorts.EventPublisherPort;
import com.rednote.domain.user.User;
import com.rednote.domain.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InteractionAppServiceTest {

    @Mock private NoteRepository noteRepository;
    @Mock private UserRepository userRepository;
    @Mock private InteractionRepository interactionRepository;
    @Mock private EventPublisherPort eventPublisher;
    @Mock private CachePort cachePort;

    private InteractionAppService service;

    @BeforeEach
    void setUp() {
        service = new InteractionAppService(
                noteRepository, userRepository, interactionRepository,
                eventPublisher, cachePort, new ContentFilter.SensitiveWordFilter()
        );
    }

    private Note publishedNote() {
        Note n = new Note();
        n.setId(101L);
        n.setAuthorId(2L);
        n.setTitle("减脂餐分享");
        n.setStatus(NoteStatus.PUBLISHED);
        n.setLikeCount(10);
        return n;
    }

    @Test
    void shouldHandleConcurrentDuplicateLikeIdempotently() {
        when(noteRepository.findById(101L)).thenReturn(Optional.of(publishedNote()));
        when(interactionRepository.existsLike(101L, 3L)).thenReturn(false);
        when(interactionRepository.insertLikeIgnoreDuplicate(101L, 3L)).thenReturn(false); // 模拟并发冲突

        ToggleLikeVO vo = service.toggleLike(3L, 101L);

        assertTrue(vo.liked());
        assertEquals(10, vo.likeCount());
        verify(noteRepository, never()).adjustLikeCount(any(), anyInt());
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    void shouldPublishNotificationEventOnNewLike() {
        when(noteRepository.findById(101L)).thenReturn(Optional.of(publishedNote()));
        when(interactionRepository.existsLike(101L, 3L)).thenReturn(false);
        when(interactionRepository.insertLikeIgnoreDuplicate(101L, 3L)).thenReturn(true);
        User liker = new User();
        liker.setId(3L);
        liker.setNickname("漫游家");
        when(userRepository.findById(3L)).thenReturn(Optional.of(liker));

        ToggleLikeVO vo = service.toggleLike(3L, 101L);

        assertTrue(vo.liked());
        assertEquals(11, vo.likeCount());
        verify(noteRepository).adjustLikeCount(101L, 1);
        verify(eventPublisher).publish(any());
    }

    @Test
    void shouldBlockSensitiveWordInComment() {
        when(noteRepository.findById(101L)).thenReturn(Optional.of(publishedNote()));
        BizException ex = assertThrows(BizException.class,
                () -> service.addComment(3L, 101L, new CreateCommentCmd("这里有赌博推广链接", 0L, null)));
        assertEquals(ErrorCode.SENSITIVE_WORD_HIT, ex.getErrorCode());
    }
}
