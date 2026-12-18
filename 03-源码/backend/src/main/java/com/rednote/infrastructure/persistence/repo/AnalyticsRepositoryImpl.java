package com.rednote.infrastructure.persistence.repo;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rednote.domain.analytics.AnalyticsRepository;
import com.rednote.infrastructure.persistence.mapper.CreatorDailyStatMapper;
import com.rednote.infrastructure.persistence.po.CreatorDailyStatPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class AnalyticsRepositoryImpl implements AnalyticsRepository {

    private final CreatorDailyStatMapper statMapper;

    @Override
    public List<CreatorDailyStat> findCreatorTrend(Long creatorId, LocalDate fromDate) {
        return statMapper.selectList(new LambdaQueryWrapper<CreatorDailyStatPO>()
                        .eq(CreatorDailyStatPO::getCreatorId, creatorId)
                        .ge(CreatorDailyStatPO::getStatDate, fromDate)
                        .orderByAsc(CreatorDailyStatPO::getStatDate))
                .stream().map(this::toDomain).toList();
    }

    @Override
    public List<CreatorDailyStat> findPlatformDailyTrend(LocalDate fromDate) {
        return statMapper.selectPlatformTrend(fromDate).stream().map(this::toDomain).toList();
    }

    @Override
    public long countDailyActiveUsers(LocalDate date) {
        return statMapper.countDailyActiveUsers(date);
    }

    @Override
    public void upsertCreatorDailyStat(CreatorDailyStat s) {
        CreatorDailyStatPO existing = statMapper.selectOne(new LambdaQueryWrapper<CreatorDailyStatPO>()
                .eq(CreatorDailyStatPO::getCreatorId, s.getCreatorId())
                .eq(CreatorDailyStatPO::getStatDate, s.getStatDate()));
        CreatorDailyStatPO po = new CreatorDailyStatPO();
        po.setCreatorId(s.getCreatorId());
        po.setStatDate(s.getStatDate());
        po.setNoteCount(s.getNoteCount());
        po.setViewCount(s.getViewCount());
        po.setLikeCount(s.getLikeCount());
        po.setFavoriteCount(s.getFavoriteCount());
        po.setCommentCount(s.getCommentCount());
        po.setNewFollowerCount(s.getNewFollowerCount());
        if (existing != null) {
            po.setId(existing.getId());
            statMapper.updateById(po);
        } else {
            statMapper.insert(po);
        }
    }

    @Override
    public void recomputeTodayStats() {
        statMapper.recomputeToday();
    }

    private CreatorDailyStat toDomain(CreatorDailyStatPO po) {
        CreatorDailyStat s = new CreatorDailyStat();
        s.setId(po.getId());
        s.setCreatorId(po.getCreatorId());
        s.setStatDate(po.getStatDate());
        s.setNoteCount(po.getNoteCount() != null ? po.getNoteCount() : 0);
        s.setViewCount(po.getViewCount() != null ? po.getViewCount() : 0);
        s.setLikeCount(po.getLikeCount() != null ? po.getLikeCount() : 0);
        s.setFavoriteCount(po.getFavoriteCount() != null ? po.getFavoriteCount() : 0);
        s.setCommentCount(po.getCommentCount() != null ? po.getCommentCount() : 0);
        s.setNewFollowerCount(po.getNewFollowerCount() != null ? po.getNewFollowerCount() : 0);
        return s;
    }
}
