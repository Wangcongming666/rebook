package com.rednote.domain.interaction;

import com.rednote.common.PageResult;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 互动领域模型与仓储接口
 */
public interface InteractionRepository {

    class FavoriteFolder {
        private Long id;
        private Long userId;
        private String name;
        private boolean isPublic;
        private int itemCount;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public boolean isPublic() { return isPublic; }
        public void setPublic(boolean aPublic) { isPublic = aPublic; }
        public int getItemCount() { return itemCount; }
        public void setItemCount(int itemCount) { this.itemCount = itemCount; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    class Comment {
        private Long id;
        private Long noteId;
        private Long userId;
        private Long parentId;
        private Long replyToUserId;
        private String content;
        private int likeCount;
        private int status;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getNoteId() { return noteId; }
        public void setNoteId(Long noteId) { this.noteId = noteId; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public Long getParentId() { return parentId; }
        public void setParentId(Long parentId) { this.parentId = parentId; }
        public Long getReplyToUserId() { return replyToUserId; }
        public void setReplyToUserId(Long replyToUserId) { this.replyToUserId = replyToUserId; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public int getLikeCount() { return likeCount; }
        public void setLikeCount(int likeCount) { this.likeCount = likeCount; }
        public int getStatus() { return status; }
        public void setStatus(int status) { this.status = status; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    class Report {
        private Long id;
        private Long noteId;
        private Long reporterId;
        private String category;
        private String detail;
        private String status;
        private String handleResult;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getNoteId() { return noteId; }
        public void setNoteId(Long noteId) { this.noteId = noteId; }
        public Long getReporterId() { return reporterId; }
        public void setReporterId(Long reporterId) { this.reporterId = reporterId; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getDetail() { return detail; }
        public void setDetail(String detail) { this.detail = detail; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getHandleResult() { return handleResult; }
        public void setHandleResult(String handleResult) { this.handleResult = handleResult; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    boolean existsLike(Long noteId, Long userId);
    boolean insertLikeIgnoreDuplicate(Long noteId, Long userId);
    boolean deleteLike(Long noteId, Long userId);
    Set<Long> findLikedNoteIds(Long userId, Set<Long> noteIds);

    boolean existsFavorite(Long noteId, Long userId);
    boolean insertFavoriteIgnoreDuplicate(Long noteId, Long userId, Long folderId);
    boolean deleteFavorite(Long noteId, Long userId);
    Set<Long> findFavoritedNoteIds(Long userId, Set<Long> noteIds);
    FavoriteFolder findOrCreateDefaultFolder(Long userId);
    List<FavoriteFolder> findFoldersByUser(Long userId);
    FavoriteFolder createFolder(Long userId, String name, boolean isPublic);

    Comment saveComment(Comment comment);
    List<Comment> findCommentsByNoteId(Long noteId);

    Report saveReport(Report report);
    Optional<Report> findReportById(Long reportId);
    PageResult<Report> findReportsByStatus(String status, int page, int size);
    void updateReportStatus(Long reportId, String status, String handleResult);
}
