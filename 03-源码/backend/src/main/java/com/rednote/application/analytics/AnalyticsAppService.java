package com.rednote.application.analytics;

import com.rednote.common.BizException;
import com.rednote.common.ErrorCode;
import com.rednote.domain.analytics.AnalyticsRepository;
import com.rednote.domain.analytics.AnalyticsRepository.CreatorDailyStat;
import com.rednote.domain.note.Note;
import com.rednote.domain.note.NoteRepository;
import com.rednote.domain.note.NoteStatus;
import com.rednote.domain.note.Topic;
import com.rednote.domain.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 创作者与平台数据看板应用服务（C4：直接查询预计算日统计宽表，杜绝循环查库）
 */
@Service
@RequiredArgsConstructor
public class AnalyticsAppService {

    private final AnalyticsRepository analyticsRepository;
    private final NoteRepository noteRepository;
    private final UserRepository userRepository;

    public record CreatorDashboardVO(
            int totalNotes, int totalViews, int totalLikes, int totalFavorites,
            List<CreatorDailyStat> dailyTrend,
            List<Note> topNotes
    ) {}

    public record PlatformDashboardVO(
            long totalUsers, long dailyActiveUsers, long totalNotes, long publishedNotes,
            long pendingNotes, long escalatedNotes, long rejectedNotes, double approvalRate,
            List<CreatorDailyStat> dailyTrend,
            List<Topic> hotTopics
    ) {}

    public CreatorDashboardVO getCreatorDashboard(Long targetCreatorId, Long viewerId, boolean isAdmin, int days) {
        if (!isAdmin && !targetCreatorId.equals(viewerId)) {
            throw new BizException(ErrorCode.DATA_SCOPE_DENIED, "仅可查看本人的创作者数据看板");
        }
        int safeDays = (days == 30) ? 30 : 7;
        LocalDate today = LocalDate.now();
        LocalDate fromDate = today.minusDays(safeDays - 1L);
        List<CreatorDailyStat> trend = fillMissingDates(
                analyticsRepository.findCreatorTrend(targetCreatorId, fromDate), targetCreatorId, fromDate, today);
        List<Note> topNotes = noteRepository.findTopByAuthor(targetCreatorId, 5);

        int totalViews = trend.stream().mapToInt(CreatorDailyStat::getViewCount).sum();
        int totalLikes = trend.stream().mapToInt(CreatorDailyStat::getLikeCount).sum();
        int totalFavs = trend.stream().mapToInt(CreatorDailyStat::getFavoriteCount).sum();
        int totalNotes = Math.toIntExact(noteRepository.countByAuthor(targetCreatorId));
        return new CreatorDashboardVO(totalNotes, totalViews, totalLikes, totalFavs, trend, topNotes);
    }

    public PlatformDashboardVO getPlatformDashboard(int days) {
        int safeDays = (days == 30) ? 30 : 7;
        LocalDate today = LocalDate.now();
        LocalDate fromDate = today.minusDays(safeDays - 1L);
        long totalUsers = userRepository.countAll();
        long dailyActiveUsers = analyticsRepository.countDailyActiveUsers(today);
        long totalNotes = noteRepository.countAll();
        long published = noteRepository.countByStatus(NoteStatus.PUBLISHED);
        long escalated = noteRepository.countByStatus(NoteStatus.ESCALATED);
        long pending = noteRepository.countByStatus(NoteStatus.PENDING_REVIEW)
                + noteRepository.countByStatus(NoteStatus.APPEALING)
                + escalated;
        long rejected = noteRepository.countByStatus(NoteStatus.REJECTED)
                + noteRepository.countByStatus(NoteStatus.TAKEDOWN);
        double approvalRate = (published + rejected) == 0 ? 100.0
                : Math.round((published * 10000.0) / (published + rejected)) / 100.0;

        List<CreatorDailyStat> trend = fillMissingDates(
                analyticsRepository.findPlatformDailyTrend(fromDate), null, fromDate, today);
        List<Topic> hotTopics = noteRepository.findHotTopics(8);
        return new PlatformDashboardVO(
                totalUsers, dailyActiveUsers, totalNotes, published, pending, escalated, rejected, approvalRate, trend, hotTopics);
    }

    /**
     * 补齐 [fromDate, today] 区间内缺失日期为 0，确保折线图始终展示连续的 7/30 日趋势而非孤立单点
     */
    private List<CreatorDailyStat> fillMissingDates(List<CreatorDailyStat> raw, Long creatorId, LocalDate from, LocalDate to) {
        Map<LocalDate, CreatorDailyStat> byDate = raw.stream()
                .filter(s -> s.getStatDate() != null)
                .collect(Collectors.toMap(CreatorDailyStat::getStatDate, Function.identity(), (a, b) -> b));
        List<CreatorDailyStat> filled = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            CreatorDailyStat existing = byDate.get(d);
            if (existing != null) {
                filled.add(existing);
            } else {
                CreatorDailyStat zero = new CreatorDailyStat();
                zero.setCreatorId(creatorId);
                zero.setStatDate(d);
                filled.add(zero);
            }
        }
        return filled;
    }

    public void triggerRecompute() {
        analyticsRepository.recomputeTodayStats();
    }
}
