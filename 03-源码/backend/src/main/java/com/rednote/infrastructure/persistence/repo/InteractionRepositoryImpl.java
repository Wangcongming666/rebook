package com.rednote.infrastructure.persistence.repo;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rednote.common.PageResult;
import com.rednote.domain.interaction.InteractionRepository;
import com.rednote.infrastructure.persistence.mapper.*;
import com.rednote.infrastructure.persistence.po.*;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class InteractionRepositoryImpl implements InteractionRepository {

    private final NoteLikeMapper noteLikeMapper;
    private final FavoriteFolderMapper folderMapper;
    private final NoteFavoriteMapper noteFavoriteMapper;
    private final CommentMapper commentMapper;
    private final ReportMapper reportMapper;

    @Override
    public boolean existsLike(Long noteId, Long userId) {
        return noteLikeMapper.selectCount(new LambdaQueryWrapper<NoteLikePO>()
                .eq(NoteLikePO::getNoteId, noteId).eq(NoteLikePO::getUserId, userId)) > 0;
    }

    @Override
    public boolean insertLikeIgnoreDuplicate(Long noteId, Long userId) {
        try {
            NoteLikePO po = new NoteLikePO();
            po.setNoteId(noteId);
            po.setUserId(userId);
            po.setCreatedAt(LocalDateTime.now());
            return noteLikeMapper.insert(po) > 0;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    @Override
    public boolean deleteLike(Long noteId, Long userId) {
        return noteLikeMapper.delete(new LambdaQueryWrapper<NoteLikePO>()
                .eq(NoteLikePO::getNoteId, noteId).eq(NoteLikePO::getUserId, userId)) > 0;
    }

    @Override
    public Set<Long> findLikedNoteIds(Long userId, Set<Long> noteIds) {
        if (noteIds == null || noteIds.isEmpty()) return Collections.emptySet();
        return noteLikeMapper.selectList(new LambdaQueryWrapper<NoteLikePO>()
                        .eq(NoteLikePO::getUserId, userId).in(NoteLikePO::getNoteId, noteIds))
                .stream().map(NoteLikePO::getNoteId).collect(Collectors.toSet());
    }

    @Override
    public boolean existsFavorite(Long noteId, Long userId) {
        return noteFavoriteMapper.selectCount(new LambdaQueryWrapper<NoteFavoritePO>()
                .eq(NoteFavoritePO::getNoteId, noteId).eq(NoteFavoritePO::getUserId, userId)) > 0;
    }

    @Override
    public boolean insertFavoriteIgnoreDuplicate(Long noteId, Long userId, Long folderId) {
        try {
            NoteFavoritePO po = new NoteFavoritePO();
            po.setNoteId(noteId);
            po.setUserId(userId);
            po.setFolderId(folderId);
            po.setCreatedAt(LocalDateTime.now());
            if (noteFavoriteMapper.insert(po) > 0) {
                folderMapper.update(null, new LambdaUpdateWrapper<FavoriteFolderPO>()
                        .eq(FavoriteFolderPO::getId, folderId)
                        .setSql("item_count = item_count + 1"));
                return true;
            }
            return false;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    @Override
    public boolean deleteFavorite(Long noteId, Long userId) {
        NoteFavoritePO existing = noteFavoriteMapper.selectOne(new LambdaQueryWrapper<NoteFavoritePO>()
                .eq(NoteFavoritePO::getNoteId, noteId).eq(NoteFavoritePO::getUserId, userId));
        if (existing == null) return false;
        if (noteFavoriteMapper.deleteById(existing.getId()) > 0) {
            folderMapper.update(null, new LambdaUpdateWrapper<FavoriteFolderPO>()
                    .eq(FavoriteFolderPO::getId, existing.getFolderId())
                    .setSql("item_count = GREATEST(0, item_count - 1)"));
            return true;
        }
        return false;
    }

    @Override
    public Set<Long> findFavoritedNoteIds(Long userId, Set<Long> noteIds) {
        if (noteIds == null || noteIds.isEmpty()) return Collections.emptySet();
        return noteFavoriteMapper.selectList(new LambdaQueryWrapper<NoteFavoritePO>()
                        .eq(NoteFavoritePO::getUserId, userId).in(NoteFavoritePO::getNoteId, noteIds))
                .stream().map(NoteFavoritePO::getNoteId).collect(Collectors.toSet());
    }

    @Override
    public FavoriteFolder findOrCreateDefaultFolder(Long userId) {
        List<FavoriteFolderPO> list = folderMapper.selectList(new LambdaQueryWrapper<FavoriteFolderPO>()
                .eq(FavoriteFolderPO::getUserId, userId).orderByAsc(FavoriteFolderPO::getId).last("LIMIT 1"));
        if (!list.isEmpty()) {
            return toFolderDomain(list.get(0));
        }
        return createFolder(userId, "默认收藏夹", true);
    }

    @Override
    public List<FavoriteFolder> findFoldersByUser(Long userId) {
        return folderMapper.selectList(new LambdaQueryWrapper<FavoriteFolderPO>()
                        .eq(FavoriteFolderPO::getUserId, userId).orderByAsc(FavoriteFolderPO::getId))
                .stream().map(this::toFolderDomain).toList();
    }

    @Override
    public FavoriteFolder createFolder(Long userId, String name, boolean isPublic) {
        FavoriteFolderPO po = new FavoriteFolderPO();
        po.setUserId(userId);
        po.setName(name);
        po.setIsPublic(isPublic ? 1 : 0);
        po.setItemCount(0);
        po.setCreatedAt(LocalDateTime.now());
        folderMapper.insert(po);
        return toFolderDomain(po);
    }

    @Override
    public Comment saveComment(Comment c) {
        CommentPO po = new CommentPO();
        po.setNoteId(c.getNoteId());
        po.setUserId(c.getUserId());
        po.setParentId(c.getParentId());
        po.setReplyToUserId(c.getReplyToUserId());
        po.setContent(c.getContent());
        po.setLikeCount(c.getLikeCount());
        po.setStatus(c.getStatus());
        po.setCreatedAt(c.getCreatedAt());
        commentMapper.insert(po);
        c.setId(po.getId());
        return c;
    }

    @Override
    public List<Comment> findCommentsByNoteId(Long noteId) {
        return commentMapper.selectList(new LambdaQueryWrapper<CommentPO>()
                        .eq(CommentPO::getNoteId, noteId)
                        .eq(CommentPO::getStatus, 1)
                        .orderByAsc(CommentPO::getCreatedAt))
                .stream().map(this::toCommentDomain).toList();
    }

    @Override
    public Report saveReport(Report r) {
        ReportPO po = new ReportPO();
        po.setNoteId(r.getNoteId());
        po.setReporterId(r.getReporterId());
        po.setCategory(r.getCategory());
        po.setDetail(r.getDetail());
        po.setStatus(r.getStatus());
        po.setHandleResult(r.getHandleResult());
        po.setCreatedAt(r.getCreatedAt());
        reportMapper.insert(po);
        r.setId(po.getId());
        return r;
    }

    @Override
    public Optional<Report> findReportById(Long reportId) {
        ReportPO po = reportMapper.selectById(reportId);
        return po == null ? Optional.empty() : Optional.of(toReportDomain(po));
    }

    @Override
    public PageResult<Report> findReportsByStatus(String status, int page, int size) {
        Page<ReportPO> res = reportMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<ReportPO>()
                        .eq(ReportPO::getStatus, status)
                        .orderByDesc(ReportPO::getCreatedAt));
        return PageResult.of(res.getRecords().stream().map(this::toReportDomain).toList(), res.getTotal(), page, size);
    }

    @Override
    public void updateReportStatus(Long reportId, String status, String handleResult) {
        reportMapper.update(null, new LambdaUpdateWrapper<ReportPO>()
                .eq(ReportPO::getId, reportId)
                .set(ReportPO::getStatus, status)
                .set(ReportPO::getHandleResult, handleResult));
    }

    private FavoriteFolder toFolderDomain(FavoriteFolderPO po) {
        FavoriteFolder f = new FavoriteFolder();
        f.setId(po.getId());
        f.setUserId(po.getUserId());
        f.setName(po.getName());
        f.setPublic(po.getIsPublic() != null && po.getIsPublic() == 1);
        f.setItemCount(po.getItemCount() != null ? po.getItemCount() : 0);
        f.setCreatedAt(po.getCreatedAt());
        return f;
    }

    private Comment toCommentDomain(CommentPO po) {
        Comment c = new Comment();
        c.setId(po.getId());
        c.setNoteId(po.getNoteId());
        c.setUserId(po.getUserId());
        c.setParentId(po.getParentId());
        c.setReplyToUserId(po.getReplyToUserId());
        c.setContent(po.getContent());
        c.setLikeCount(po.getLikeCount() != null ? po.getLikeCount() : 0);
        c.setStatus(po.getStatus() != null ? po.getStatus() : 1);
        c.setCreatedAt(po.getCreatedAt());
        return c;
    }

    private Report toReportDomain(ReportPO po) {
        Report r = new Report();
        r.setId(po.getId());
        r.setNoteId(po.getNoteId());
        r.setReporterId(po.getReporterId());
        r.setCategory(po.getCategory());
        r.setDetail(po.getDetail());
        r.setStatus(po.getStatus());
        r.setHandleResult(po.getHandleResult());
        r.setCreatedAt(po.getCreatedAt());
        return r;
    }
}
