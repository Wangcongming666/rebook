package com.rednote.application;

import com.rednote.application.analytics.AnalyticsAppService;
import com.rednote.common.BizException;
import com.rednote.common.ErrorCode;
import com.rednote.domain.analytics.AnalyticsRepository;
import com.rednote.domain.note.Note;
import com.rednote.domain.note.NoteRepository;
import com.rednote.domain.note.NoteStatus;
import com.rednote.domain.user.UserRepository;
import com.rednote.infrastructure.security.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsAndAuthTest {

    @Mock private AnalyticsRepository analyticsRepository;
    @Mock private NoteRepository noteRepository;
    @Mock private UserRepository userRepository;

    @Test
    void shouldDenyCreatorViewingAnotherCreatorsDashboard() {
        AnalyticsAppService service = new AnalyticsAppService(analyticsRepository, noteRepository, userRepository);
        BizException ex = assertThrows(BizException.class,
                () -> service.getCreatorDashboard(2L, 3L, false, 7));
        assertEquals(ErrorCode.DATA_SCOPE_DENIED, ex.getErrorCode());
    }

    @Test
    void shouldCountAllCreatorNotesBeyondTopFiveAndAllowAdmin() {
        AnalyticsAppService service = new AnalyticsAppService(analyticsRepository, noteRepository, userRepository);
        when(analyticsRepository.findCreatorTrend(eq(2L), any())).thenReturn(List.of());
        when(noteRepository.findTopByAuthor(2L, 5)).thenReturn(List.of(new Note(), new Note(), new Note(), new Note(), new Note()));
        when(noteRepository.countByAuthor(2L)).thenReturn(12L);

        var vo = service.getCreatorDashboard(2L, 1L, true, 7);
        assertNotNull(vo);
        assertEquals(0, vo.totalViews());
        assertEquals(12, vo.totalNotes());
        assertEquals(5, vo.topNotes().size());
        assertEquals(7, vo.dailyTrend().size());
    }

    @Test
    void shouldIncludeDailyActiveUsersInPlatformDashboard() {
        AnalyticsAppService service = new AnalyticsAppService(analyticsRepository, noteRepository, userRepository);
        when(userRepository.countAll()).thenReturn(100L);
        when(analyticsRepository.countDailyActiveUsers(any(LocalDate.class))).thenReturn(28L);
        when(noteRepository.countAll()).thenReturn(60L);
        when(noteRepository.countByStatus(NoteStatus.PUBLISHED)).thenReturn(45L);
        when(noteRepository.countByStatus(NoteStatus.ESCALATED)).thenReturn(2L);
        when(noteRepository.countByStatus(NoteStatus.PENDING_REVIEW)).thenReturn(3L);
        when(noteRepository.countByStatus(NoteStatus.APPEALING)).thenReturn(1L);
        when(noteRepository.countByStatus(NoteStatus.REJECTED)).thenReturn(4L);
        when(noteRepository.countByStatus(NoteStatus.TAKEDOWN)).thenReturn(1L);
        when(analyticsRepository.findPlatformDailyTrend(any())).thenReturn(List.of());
        when(noteRepository.findHotTopics(8)).thenReturn(List.of());

        var vo = service.getPlatformDashboard(7);
        assertEquals(100L, vo.totalUsers());
        assertEquals(28L, vo.dailyActiveUsers());
        assertEquals(60L, vo.totalNotes());
        assertEquals(45L, vo.publishedNotes());
        assertEquals(6L, vo.pendingNotes());
        assertEquals(2L, vo.escalatedNotes());
        assertEquals(5L, vo.rejectedNotes());
        assertEquals(90.0, vo.approvalRate());
    }

    @Test
    void shouldIssueAndParseJwtTokenPair() {
        JwtTokenProvider provider = new JwtTokenProvider(
                "RedNote2026SuperSecretKeyForHS256AuthTokenGenerationTestOnly!", 3600, 86400);
        var pair = provider.issueTokens(42L, "reviewer", "REVIEWER");

        var accessClaims = provider.parseAccessToken(pair.accessToken());
        assertTrue(accessClaims.isPresent());
        assertEquals(42L, accessClaims.get().userId());
        assertEquals("REVIEWER", accessClaims.get().role());

        // AccessToken 不应被当作 RefreshToken 解析
        assertTrue(provider.parseRefreshToken(pair.accessToken()).isEmpty());
        assertTrue(provider.parseRefreshToken(pair.refreshToken()).isPresent());
    }
}
