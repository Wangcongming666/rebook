package com.rednote.infrastructure.persistence.repo;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rednote.domain.moderation.ModerationRepository;
import com.rednote.infrastructure.persistence.mapper.ReviewRecordMapper;
import com.rednote.infrastructure.persistence.po.ReviewRecordPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class ModerationRepositoryImpl implements ModerationRepository {

    private final ReviewRecordMapper reviewRecordMapper;

    @Override
    public void saveRecord(ReviewRecord r) {
        ReviewRecordPO po = new ReviewRecordPO();
        po.setNoteId(r.getNoteId());
        po.setOperatorId(r.getOperatorId());
        po.setAction(r.getAction());
        po.setFromStatus(r.getFromStatus());
        po.setToStatus(r.getToStatus());
        po.setReason(r.getReason());
        po.setCreatedAt(r.getCreatedAt());
        reviewRecordMapper.insert(po);
        r.setId(po.getId());
    }

    @Override
    public List<ReviewRecord> findRecordsByNoteId(Long noteId) {
        return reviewRecordMapper.selectList(new LambdaQueryWrapper<ReviewRecordPO>()
                        .eq(ReviewRecordPO::getNoteId, noteId)
                        .orderByDesc(ReviewRecordPO::getCreatedAt))
                .stream().map(po -> {
                    ReviewRecord r = new ReviewRecord();
                    r.setId(po.getId());
                    r.setNoteId(po.getNoteId());
                    r.setOperatorId(po.getOperatorId());
                    r.setAction(po.getAction());
                    r.setFromStatus(po.getFromStatus());
                    r.setToStatus(po.getToStatus());
                    r.setReason(po.getReason());
                    r.setCreatedAt(po.getCreatedAt());
                    return r;
                }).toList();
    }
}
