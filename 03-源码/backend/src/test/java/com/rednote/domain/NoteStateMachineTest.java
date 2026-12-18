package com.rednote.domain;

import com.rednote.common.BizException;
import com.rednote.common.ErrorCode;
import com.rednote.domain.note.Note;
import com.rednote.domain.note.NoteStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NoteStateMachineTest {

    private Note draftNote() {
        Note n = new Note();
        n.setId(1L);
        n.setAuthorId(10L);
        n.setTitle("京都旅行指南");
        n.setContent("沿着鸭川慢走的宝藏路线");
        n.setStatus(NoteStatus.DRAFT);
        return n;
    }

    @Test
    void shouldFollowNormalPublishLifecycle() {
        Note note = draftNote();
        note.submitForReview();
        assertEquals(NoteStatus.PENDING_REVIEW, note.getStatus());

        note.approve();
        assertEquals(NoteStatus.PUBLISHED, note.getStatus());
        assertNotNull(note.getPublishedAt());
    }

    @Test
    void shouldRejectSkippingReviewFromDraftToPublished() {
        Note note = draftNote();
        BizException ex = assertThrows(BizException.class, note::approve);
        assertEquals(ErrorCode.INVALID_STATE_TRANSITION, ex.getErrorCode());
    }

    @Test
    void shouldSupportRejectAppealAndApproveLoop() {
        Note note = draftNote();
        note.submitForReview();
        note.reject("封面图模糊");
        assertEquals(NoteStatus.REJECTED, note.getStatus());
        assertEquals("封面图模糊", note.getRejectReason());

        note.appeal("已更换高清原图请复审");
        assertEquals(NoteStatus.APPEALING, note.getStatus());

        note.approve();
        assertEquals(NoteStatus.PUBLISHED, note.getStatus());
        assertNull(note.getRejectReason());
    }

    @Test
    void shouldForbidAppealOnPublishedNote() {
        Note note = draftNote();
        note.submitForReview();
        note.approve();
        BizException ex = assertThrows(BizException.class, () -> note.appeal("测试非法申诉"));
        assertEquals(ErrorCode.INVALID_STATE_TRANSITION, ex.getErrorCode());
    }

    @Test
    void shouldEnforceRoleBasedVisibility() {
        Note note = draftNote();
        assertFalse(note.isVisibleTo(99L, false));
        assertTrue(note.isVisibleTo(10L, false));
        assertTrue(note.isVisibleTo(1L, true));

        note.submitForReview();
        note.approve();
        assertTrue(note.isVisibleTo(99L, false));
    }

    @Test
    void shouldCalculateHotScoreAccurately() {
        Note note = draftNote();
        note.setViewCount(100);
        note.setLikeCount(10);
        note.setFavoriteCount(5);
        note.setCommentCount(2);
        // 100*0.1 + 10*3 + 5*5 + 2*4 = 10 + 30 + 25 + 8 = 73.0
        assertEquals(73.0, note.recalculateHotScore());
    }

    @Test
    void shouldSupportEscalateToAdminAndFinalDecision() {
        Note note = draftNote();
        note.submitForReview();
        note.escalate("涉及医疗养生专业表述，需管理员终审");
        assertEquals(NoteStatus.ESCALATED, note.getStatus());
        assertEquals("涉及医疗养生专业表述，需管理员终审", note.getRejectReason());

        note.approve();
        assertEquals(NoteStatus.PUBLISHED, note.getStatus());
        assertNull(note.getRejectReason());
    }
}
