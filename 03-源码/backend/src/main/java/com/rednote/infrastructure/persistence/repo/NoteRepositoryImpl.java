package com.rednote.infrastructure.persistence.repo;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rednote.common.PageResult;
import com.rednote.domain.note.Note;
import com.rednote.domain.note.NoteRepository;
import com.rednote.domain.note.NoteStatus;
import com.rednote.domain.note.Topic;
import com.rednote.infrastructure.persistence.mapper.NoteMapper;
import com.rednote.infrastructure.persistence.mapper.NoteTopicMapper;
import com.rednote.infrastructure.persistence.mapper.TopicMapper;
import com.rednote.infrastructure.persistence.po.NotePO;
import com.rednote.infrastructure.persistence.po.NoteTopicPO;
import com.rednote.infrastructure.persistence.po.TopicPO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Slf4j
@Repository
@RequiredArgsConstructor
public class NoteRepositoryImpl implements NoteRepository {

    private final NoteMapper noteMapper;
    private final TopicMapper topicMapper;
    private final NoteTopicMapper noteTopicMapper;
    private final ObjectMapper objectMapper;

    @Override
    public Optional<Note> findById(Long id) {
        return Optional.ofNullable(noteMapper.selectById(id)).map(this::toDomain);
    }

    @Override
    public Note save(Note note) {
        NotePO po = toPO(note);
        noteMapper.insert(po);
        note.setId(po.getId());
        note.setVersion(po.getVersion() != null ? po.getVersion() : 0);
        return note;
    }

    @Override
    public boolean updateWithOptimisticLock(Note note) {
        return noteMapper.updateById(toPO(note)) > 0;
    }

    @Override
    public void deleteById(Long id) {
        noteMapper.deleteById(id);
        noteTopicMapper.delete(new LambdaQueryWrapper<NoteTopicPO>().eq(NoteTopicPO::getNoteId, id));
    }

    @Override
    public PageResult<Note> findPublishedFeed(String channel, String keyword, Long topicId, int page, int size) {
        LambdaQueryWrapper<NotePO> qw = new LambdaQueryWrapper<NotePO>()
                .eq(NotePO::getStatus, NoteStatus.PUBLISHED.name());

        if (channel != null && !channel.isBlank() && !"推荐".equals(channel) && !"全部".equals(channel)) {
            qw.eq(NotePO::getChannel, channel.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            qw.and(w -> w.like(NotePO::getTitle, kw).or().like(NotePO::getContent, kw));
        }
        if (topicId != null) {
            List<Long> noteIds = noteTopicMapper.selectList(
                    new LambdaQueryWrapper<NoteTopicPO>().eq(NoteTopicPO::getTopicId, topicId))
                    .stream().map(NoteTopicPO::getNoteId).toList();
            if (noteIds.isEmpty()) {
                return PageResult.of(List.of(), 0, page, size);
            }
            qw.in(NotePO::getId, noteIds);
        }
        qw.orderByDesc(NotePO::getHotScore).orderByDesc(NotePO::getPublishedAt);

        Page<NotePO> res = noteMapper.selectPage(new Page<>(page, size), qw);
        return PageResult.of(res.getRecords().stream().map(this::toDomain).toList(), res.getTotal(), page, size);
    }

    @Override
    public PageResult<Note> findPublishedByAuthorIds(List<Long> authorIds, int page, int size) {
        Page<NotePO> res = noteMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<NotePO>()
                        .eq(NotePO::getStatus, NoteStatus.PUBLISHED.name())
                        .in(NotePO::getAuthorId, authorIds)
                        .orderByDesc(NotePO::getPublishedAt));
        return PageResult.of(res.getRecords().stream().map(this::toDomain).toList(), res.getTotal(), page, size);
    }

    @Override
    public PageResult<Note> findByAuthor(Long authorId, NoteStatus status, int page, int size) {
        LambdaQueryWrapper<NotePO> qw = new LambdaQueryWrapper<NotePO>().eq(NotePO::getAuthorId, authorId);
        if (status != null) {
            qw.eq(NotePO::getStatus, status.name());
        }
        qw.orderByDesc(NotePO::getUpdatedAt);
        Page<NotePO> res = noteMapper.selectPage(new Page<>(page, size), qw);
        return PageResult.of(res.getRecords().stream().map(this::toDomain).toList(), res.getTotal(), page, size);
    }

    @Override
    public PageResult<Note> findByStatuses(List<NoteStatus> statuses, int page, int size) {
        List<String> names = statuses.stream().map(Enum::name).toList();
        Page<NotePO> res = noteMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<NotePO>()
                        .in(NotePO::getStatus, names)
                        .orderByAsc(NotePO::getUpdatedAt));
        return PageResult.of(res.getRecords().stream().map(this::toDomain).toList(), res.getTotal(), page, size);
    }

    @Override
    public void incrementViewCount(Long noteId) {
        noteMapper.update(null, new LambdaUpdateWrapper<NotePO>()
                .eq(NotePO::getId, noteId)
                .setSql("view_count = view_count + 1, hot_score = ROUND(hot_score + 0.1, 1)"));
    }

    @Override
    public void adjustLikeCount(Long noteId, int delta) {
        String op = delta >= 0 ? " + " + delta : " - " + Math.abs(delta);
        double scoreDelta = delta * 3.0;
        String sOp = scoreDelta >= 0 ? " + " + scoreDelta : " - " + Math.abs(scoreDelta);
        noteMapper.update(null, new LambdaUpdateWrapper<NotePO>()
                .eq(NotePO::getId, noteId)
                .setSql("like_count = GREATEST(0, like_count" + op + "), hot_score = ROUND(GREATEST(0, hot_score" + sOp + "), 1)"));
    }

    @Override
    public void adjustFavoriteCount(Long noteId, int delta) {
        String op = delta >= 0 ? " + " + delta : " - " + Math.abs(delta);
        double scoreDelta = delta * 5.0;
        String sOp = scoreDelta >= 0 ? " + " + scoreDelta : " - " + Math.abs(scoreDelta);
        noteMapper.update(null, new LambdaUpdateWrapper<NotePO>()
                .eq(NotePO::getId, noteId)
                .setSql("favorite_count = GREATEST(0, favorite_count" + op + "), hot_score = ROUND(GREATEST(0, hot_score" + sOp + "), 1)"));
    }

    @Override
    public void adjustCommentCount(Long noteId, int delta) {
        String op = delta >= 0 ? " + " + delta : " - " + Math.abs(delta);
        double scoreDelta = delta * 4.0;
        String sOp = scoreDelta >= 0 ? " + " + scoreDelta : " - " + Math.abs(scoreDelta);
        noteMapper.update(null, new LambdaUpdateWrapper<NotePO>()
                .eq(NotePO::getId, noteId)
                .setSql("comment_count = GREATEST(0, comment_count" + op + "), hot_score = ROUND(GREATEST(0, hot_score" + sOp + "), 1)"));
    }

    @Override
    public List<Note> findTopByAuthor(Long authorId, int limit) {
        return noteMapper.selectList(new LambdaQueryWrapper<NotePO>()
                        .eq(NotePO::getAuthorId, authorId)
                        .eq(NotePO::getStatus, NoteStatus.PUBLISHED.name())
                        .orderByDesc(NotePO::getHotScore)
                        .last("LIMIT " + limit))
                .stream().map(this::toDomain).toList();
    }

    @Override
    public long countByAuthor(Long authorId) {
        return noteMapper.selectCount(new LambdaQueryWrapper<NotePO>()
                .eq(NotePO::getAuthorId, authorId));
    }

    @Override
    public List<Note> findPublishedByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        return noteMapper.selectList(new LambdaQueryWrapper<NotePO>()
                        .in(NotePO::getId, ids)
                        .eq(NotePO::getStatus, NoteStatus.PUBLISHED.name()))
                .stream().map(this::toDomain).toList();
    }

    @Override
    public long countByStatus(NoteStatus status) {
        return noteMapper.selectCount(new LambdaQueryWrapper<NotePO>().eq(NotePO::getStatus, status.name()));
    }

    @Override
    public long countAll() {
        return noteMapper.selectCount(null);
    }

    @Override
    public void bindTopics(Long noteId, List<Long> topicIds) {
        noteTopicMapper.delete(new LambdaQueryWrapper<NoteTopicPO>().eq(NoteTopicPO::getNoteId, noteId));
        for (Long tid : topicIds) {
            try {
                NoteTopicPO nt = new NoteTopicPO();
                nt.setNoteId(noteId);
                nt.setTopicId(tid);
                noteTopicMapper.insert(nt);
            } catch (DuplicateKeyException ignored) {
                // ignore duplicate topic binding
            }
        }
    }

    @Override
    public List<Topic> findTopicsByNoteId(Long noteId) {
        List<Long> tids = noteTopicMapper.selectList(
                new LambdaQueryWrapper<NoteTopicPO>().eq(NoteTopicPO::getNoteId, noteId))
                .stream().map(NoteTopicPO::getTopicId).toList();
        if (tids.isEmpty()) return List.of();
        return topicMapper.selectBatchIds(tids).stream().map(this::toTopicDomain).toList();
    }

    @Override
    public List<Topic> findHotTopics(int limit) {
        return topicMapper.selectList(new LambdaQueryWrapper<TopicPO>()
                        .orderByDesc(TopicPO::getHotScore)
                        .last("LIMIT " + limit))
                .stream().map(this::toTopicDomain).toList();
    }

    @Override
    public Topic findOrCreateTopic(String name) {
        TopicPO existing = topicMapper.selectOne(new LambdaQueryWrapper<TopicPO>().eq(TopicPO::getName, name));
        if (existing != null) {
            return toTopicDomain(existing);
        }
        TopicPO po = new TopicPO();
        po.setName(name);
        po.setDescription("#" + name + " 社区热门话题");
        po.setNoteCount(1);
        po.setHotScore(10.0);
        po.setCreatedAt(LocalDateTime.now());
        topicMapper.insert(po);
        return toTopicDomain(po);
    }

    private Note toDomain(NotePO po) {
        Note n = new Note();
        n.setId(po.getId());
        n.setAuthorId(po.getAuthorId());
        n.setTitle(po.getTitle());
        n.setContent(po.getContent());
        n.setCoverUrl(po.getCoverUrl());
        n.setImageUrls(parseImages(po.getImageUrls()));
        n.setChannel(po.getChannel());
        n.setStatus(NoteStatus.valueOf(po.getStatus()));
        n.setRejectReason(po.getRejectReason());
        n.setViewCount(po.getViewCount() != null ? po.getViewCount() : 0);
        n.setLikeCount(po.getLikeCount() != null ? po.getLikeCount() : 0);
        n.setFavoriteCount(po.getFavoriteCount() != null ? po.getFavoriteCount() : 0);
        n.setCommentCount(po.getCommentCount() != null ? po.getCommentCount() : 0);
        n.setHotScore(po.getHotScore() != null ? Math.round(po.getHotScore() * 10.0) / 10.0 : 0.0);
        n.setVersion(po.getVersion() != null ? po.getVersion() : 0);
        n.setPublishedAt(po.getPublishedAt());
        n.setCreatedAt(po.getCreatedAt());
        n.setUpdatedAt(po.getUpdatedAt());
        return n;
    }

    private NotePO toPO(Note n) {
        NotePO po = new NotePO();
        po.setId(n.getId());
        po.setAuthorId(n.getAuthorId());
        po.setTitle(n.getTitle());
        po.setContent(n.getContent());
        po.setCoverUrl(n.getCoverUrl());
        po.setImageUrls(writeImages(n.getImageUrls()));
        po.setChannel(n.getChannel());
        po.setStatus(n.getStatus().name());
        po.setRejectReason(n.getRejectReason());
        po.setViewCount(n.getViewCount());
        po.setLikeCount(n.getLikeCount());
        po.setFavoriteCount(n.getFavoriteCount());
        po.setCommentCount(n.getCommentCount());
        po.setHotScore(n.getHotScore());
        po.setVersion(n.getVersion());
        po.setPublishedAt(n.getPublishedAt());
        po.setCreatedAt(n.getCreatedAt());
        po.setUpdatedAt(n.getUpdatedAt());
        return po;
    }

    private Topic toTopicDomain(TopicPO po) {
        Topic t = new Topic();
        t.setId(po.getId());
        t.setName(po.getName());
        t.setDescription(po.getDescription());
        t.setNoteCount(po.getNoteCount() != null ? po.getNoteCount() : 0);
        t.setHotScore(po.getHotScore() != null ? po.getHotScore() : 0.0);
        t.setCreatedAt(po.getCreatedAt());
        return t;
    }

    private List<String> parseImages(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            log.warn("解析笔记图片列表 JSON 失败", e);
            return Collections.emptyList();
        }
    }

    private String writeImages(List<String> images) {
        try {
            return objectMapper.writeValueAsString(images != null ? images : Collections.emptyList());
        } catch (Exception e) {
            return "[]";
        }
    }
}
