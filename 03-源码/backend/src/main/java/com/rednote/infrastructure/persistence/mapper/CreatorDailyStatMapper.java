package com.rednote.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rednote.infrastructure.persistence.po.CreatorDailyStatPO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CreatorDailyStatMapper extends BaseMapper<CreatorDailyStatPO> {
    @org.apache.ibatis.annotations.Select("""
            SELECT stat_date AS statDate,
                   SUM(note_count) AS noteCount,
                   SUM(view_count) AS viewCount,
                   SUM(like_count) AS likeCount,
                   SUM(favorite_count) AS favoriteCount,
                   SUM(comment_count) AS commentCount,
                   SUM(new_follower_count) AS newFollowerCount
            FROM t_creator_daily_stat
            WHERE stat_date >= #{fromDate}
            GROUP BY stat_date
            ORDER BY stat_date ASC
            """)
    java.util.List<CreatorDailyStatPO> selectPlatformTrend(@org.apache.ibatis.annotations.Param("fromDate") java.time.LocalDate fromDate);

    @org.apache.ibatis.annotations.Select("""
            SELECT COUNT(DISTINCT active_uid) FROM (
                SELECT author_id AS active_uid FROM t_note WHERE DATE(updated_at) = #{date}
                UNION
                SELECT user_id AS active_uid FROM t_note_like WHERE DATE(created_at) = #{date}
                UNION
                SELECT user_id AS active_uid FROM t_note_favorite WHERE DATE(created_at) = #{date}
                UNION
                SELECT user_id AS active_uid FROM t_comment WHERE DATE(created_at) = #{date}
                UNION
                SELECT sender_id AS active_uid FROM t_direct_message WHERE DATE(created_at) = #{date}
                UNION
                SELECT creator_id AS active_uid FROM t_creator_daily_stat WHERE stat_date = #{date}
            ) active_users
            """)
    long countDailyActiveUsers(@org.apache.ibatis.annotations.Param("date") java.time.LocalDate date);

    @org.apache.ibatis.annotations.Insert("""
            INSERT INTO t_creator_daily_stat
              (creator_id, stat_date, note_count, view_count, like_count, favorite_count, comment_count, new_follower_count)
            SELECT author_id, CURDATE(), COUNT(*), SUM(view_count), SUM(like_count), SUM(favorite_count), SUM(comment_count), 0
            FROM t_note
            WHERE status = 'PUBLISHED'
            GROUP BY author_id
            ON DUPLICATE KEY UPDATE
              note_count = VALUES(note_count),
              view_count = VALUES(view_count),
              like_count = VALUES(like_count),
              favorite_count = VALUES(favorite_count),
              comment_count = VALUES(comment_count)
            """)
    void recomputeToday();
}
