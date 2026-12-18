package com.rednote.application;

import com.rednote.application.moderation.ModerationAppService;
import com.rednote.application.moderation.ModerationAppService.HandleReportCmd;
import com.rednote.application.moderation.ModerationAppService.ReviewDecisionCmd;
import com.rednote.common.BizException;
import com.rednote.common.ErrorCode;
import com.rednote.domain.interaction.InteractionRepository;
import com.rednote.domain.interaction.InteractionRepository.Report;
import com.rednote.domain.moderation.ModerationRepository;
import com.rednote.domain.note.Note;
import com.rednote.domain.note.NoteRepository;
import com.rednote.domain.note.NoteStatus;
import com.rednote.domain.port.InfrastructurePorts.CachePort;
import com.rednote.domain.port.InfrastructurePorts.EventPublisherPort;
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
class ModerationAppServiceTest {

    @Mock private NoteRepository noteRepository;
    @Mock private ModerationRepository moderationRepository;
    @Mock private InteractionRepository interactionRepository;
    @Mock private EventPublisherPort eventPublisher;
    @Mock private CachePort cachePort;

    private ModerationAppService service;

    @BeforeEach
    void setUp() {
        service = new ModerationAppService(
                noteRepository, moderationRepository, interactionRepository, eventPublisher, cachePort
        );
    }

    @Test
    void shouldApprovePendingNoteAndPublishEvent() {
        Note note = new Note();
        note.setId(5L);
        note.setAuthorId(2L);
        note.setTitle("露营攻略");
        note.setStatus(NoteStatus.PENDING_REVIEW);

        when(noteRepository.findById(5L)).thenReturn(Optional.of(note));
        when(noteRepository.updateWithOptimisticLock(any())).thenReturn(true);

        Note result = service.reviewNote(1L, 5L, new ReviewDecisionCmd("APPROVE", "内容合规"));

        assertEquals(NoteStatus.PUBLISHED, result.getStatus());
        verify(moderationRepository).saveRecord(any());
        verify(cachePort).deleteByPrefix("rednote:feed:");
        verify(eventPublisher).publish(any());
    }

    @Test
    void shouldRejectPendingNoteWithReason() {
        Note note = new Note();
        note.setId(6L);
        note.setAuthorId(2L);
        note.setTitle("测试标题");
        note.setStatus(NoteStatus.PENDING_REVIEW);

        when(noteRepository.findById(6L)).thenReturn(Optional.of(note));
        when(noteRepository.updateWithOptimisticLock(any())).thenReturn(true);

        Note result = service.reviewNote(1L, 6L, new ReviewDecisionCmd("REJECT", "包含广告引流"));

        assertEquals(NoteStatus.REJECTED, result.getStatus());
        assertEquals("包含广告引流", result.getRejectReason());
    }

    @Test
    void shouldTakedownPublishedNote() {
        Note note = new Note();
        note.setId(7L);
        note.setAuthorId(2L);
        note.setTitle("已发布笔记");
        note.setStatus(NoteStatus.PUBLISHED);

        when(noteRepository.findById(7L)).thenReturn(Optional.of(note));
        when(noteRepository.updateWithOptimisticLock(any())).thenReturn(true);

        Note result = service.reviewNote(1L, 7L, new ReviewDecisionCmd("TAKEDOWN", "经举报核实违规"));

        assertEquals(NoteStatus.TAKEDOWN, result.getStatus());
        verify(eventPublisher).publish(any());
    }

    @Test
    void shouldAllowReviewerToEscalateUncertainNoteToSuperAdmin() {
        Note note = new Note();
        note.setId(8L);
        note.setAuthorId(2L);
        note.setTitle("存疑内容");
        note.setStatus(NoteStatus.PENDING_REVIEW);

        when(noteRepository.findById(8L)).thenReturn(Optional.of(note));
        when(noteRepository.updateWithOptimisticLock(any())).thenReturn(true);

        Note result = service.reviewNote(3L, "REVIEWER", 8L,
                new ReviewDecisionCmd("ESCALATE", "无法确定是否构成软广，请管理员终审"));

        assertEquals(NoteStatus.ESCALATED, result.getStatus());
        assertEquals("无法确定是否构成软广，请管理员终审", result.getRejectReason());
        verify(moderationRepository).saveRecord(any());
        verify(eventPublisher, never()).publish(any());
    }

    @Test
    void shouldForbidReviewerFromDecidingEscalatedNote() {
        Note note = new Note();
        note.setId(9L);
        note.setAuthorId(2L);
        note.setTitle("已上报终审笔记");
        note.setStatus(NoteStatus.ESCALATED);

        when(noteRepository.findById(9L)).thenReturn(Optional.of(note));

        BizException ex = assertThrows(BizException.class,
                () -> service.reviewNote(3L, "REVIEWER", 9L, new ReviewDecisionCmd("APPROVE", "尝试越权")));
        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
    }

    @Test
    void shouldAllowSuperAdminToApproveEscalatedNote() {
        Note note = new Note();
        note.setId(10L);
        note.setAuthorId(2L);
        note.setTitle("终审通过笔记");
        note.setStatus(NoteStatus.ESCALATED);

        when(noteRepository.findById(10L)).thenReturn(Optional.of(note));
        when(noteRepository.updateWithOptimisticLock(any())).thenReturn(true);

        Note result = service.reviewNote(1L, "SUPER_ADMIN", 10L, new ReviewDecisionCmd("APPROVE", "终审合规放行"));
        assertEquals(NoteStatus.PUBLISHED, result.getStatus());
        verify(eventPublisher).publish(any());
    }

    @Test
    void shouldEscalateReportAndForbidReviewerFromHandlingEscalatedReport() {
        Report pending = new Report();
        pending.setId(21L);
        pending.setNoteId(5L);
        pending.setStatus("PENDING");
        when(interactionRepository.findReportById(21L)).thenReturn(Optional.of(pending));

        service.handleReport(3L, "REVIEWER", 21L, 5L, new HandleReportCmd("ESCALATE", "涉及版权争议无法定性"));
        verify(interactionRepository).updateReportStatus(21L, "ESCALATED", "审核员上报管理员：涉及版权争议无法定性");

        Report escalated = new Report();
        escalated.setId(22L);
        escalated.setNoteId(5L);
        escalated.setStatus("ESCALATED");
        when(interactionRepository.findReportById(22L)).thenReturn(Optional.of(escalated));

        BizException ex = assertThrows(BizException.class,
                () -> service.handleReport(3L, "REVIEWER", 22L, 5L, new HandleReportCmd("DISMISS", "越权处理")));
        assertEquals(ErrorCode.FORBIDDEN, ex.getErrorCode());
    }
}
