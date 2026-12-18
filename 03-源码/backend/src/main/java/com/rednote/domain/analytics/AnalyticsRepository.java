package com.rednote.domain.analytics;

import java.time.LocalDate;
import java.util.List;

/**
 * 创作者与平台统计宽表领域接口（满足 C4 预计算策略）
 */
public interface AnalyticsRepository {

    class CreatorDailyStat {
        private Long id;
        private Long creatorId;
        private LocalDate statDate;
        private int noteCount;
        private int viewCount;
        private int likeCount;
        private int favoriteCount;
        private int commentCount;
        private int newFollowerCount;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getCreatorId() { return creatorId; }
        public void setCreatorId(Long creatorId) { this.creatorId = creatorId; }
        public LocalDate getStatDate() { return statDate; }
        public void setStatDate(LocalDate statDate) { this.statDate = statDate; }
        public int getNoteCount() { return noteCount; }
        public void setNoteCount(int noteCount) { this.noteCount = noteCount; }
        public int getViewCount() { return viewCount; }
        public void setViewCount(int viewCount) { this.viewCount = viewCount; }
        public int getLikeCount() { return likeCount; }
        public void setLikeCount(int likeCount) { this.likeCount = likeCount; }
        public int getFavoriteCount() { return favoriteCount; }
        public void setFavoriteCount(int favoriteCount) { this.favoriteCount = favoriteCount; }
        public int getCommentCount() { return commentCount; }
        public void setCommentCount(int commentCount) { this.commentCount = commentCount; }
        public int getNewFollowerCount() { return newFollowerCount; }
        public void setNewFollowerCount(int newFollowerCount) { this.newFollowerCount = newFollowerCount; }
    }

    List<CreatorDailyStat> findCreatorTrend(Long creatorId, LocalDate fromDate);
    List<CreatorDailyStat> findPlatformDailyTrend(LocalDate fromDate);
    long countDailyActiveUsers(LocalDate date);
    void upsertCreatorDailyStat(CreatorDailyStat stat);
    void recomputeTodayStats();
}
