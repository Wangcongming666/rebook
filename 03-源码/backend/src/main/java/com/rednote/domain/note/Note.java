package com.rednote.domain.note;

import com.rednote.common.BizException;
import com.rednote.common.ErrorCode;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 笔记领域聚合根（内置 6 状态机流转方法与热度分计算，纯 Java 无框架注解）
 */
public class Note {
    private Long id;
    private Long authorId;
    private String title;
    private String content;
    private String coverUrl;
    private List<String> imageUrls = new ArrayList<>();
    private String channel;
    private NoteStatus status;
    private String rejectReason;
    private int viewCount;
    private int likeCount;
    private int favoriteCount;
    private int commentCount;
    private double hotScore;
    private int version;
    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public void transitionTo(NoteStatus target, String reason) {
        if (this.status == null || !this.status.canTransitionTo(target)) {
            throw new BizException(
                    ErrorCode.INVALID_STATE_TRANSITION,
                    String.format("笔记状态无法从 %s 流转至 %s", this.status, target)
            );
        }
        this.status = target;
        this.rejectReason = reason;
        this.updatedAt = LocalDateTime.now();
        if (target == NoteStatus.PUBLISHED) {
            this.rejectReason = null;
            if (this.publishedAt == null) {
                this.publishedAt = LocalDateTime.now();
            }
            recalculateHotScore();
        }
    }

    public void submitForReview() {
        transitionTo(NoteStatus.PENDING_REVIEW, null);
    }

    public void autoReject(String reason) {
        transitionTo(NoteStatus.REJECTED, reason);
    }

    public void approve() {
        transitionTo(NoteStatus.PUBLISHED, null);
    }

    public void reject(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "驳回必须填写审核原因");
        }
        transitionTo(NoteStatus.REJECTED, reason.trim());
    }

    public void escalate(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "上报管理员必须填写存疑说明");
        }
        transitionTo(NoteStatus.ESCALATED, reason.trim());
    }

    public void appeal(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "申诉必须说明理由");
        }
        transitionTo(NoteStatus.APPEALING, reason.trim());
    }

    public void backToDraft() {
        transitionTo(NoteStatus.DRAFT, null);
    }

    public void takedown(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "下架必须填写违规原因");
        }
        transitionTo(NoteStatus.TAKEDOWN, reason.trim());
    }

    public double recalculateHotScore() {
        this.hotScore = Math.round((viewCount * 0.1 + likeCount * 3.0 + favoriteCount * 5.0 + commentCount * 4.0) * 10.0) / 10.0;
        return this.hotScore;
    }

    public boolean isVisibleTo(Long viewerId, boolean isAdmin) {
        if (isAdmin) {
            return true;
        }
        if (this.status == NoteStatus.PUBLISHED) {
            return true;
        }
        return viewerId != null && viewerId.equals(this.authorId);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getAuthorId() { return authorId; }
    public void setAuthorId(Long authorId) { this.authorId = authorId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }
    public List<String> getImageUrls() { return imageUrls; }
    public void setImageUrls(List<String> imageUrls) { this.imageUrls = imageUrls != null ? imageUrls : new ArrayList<>(); }
    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public NoteStatus getStatus() { return status; }
    public void setStatus(NoteStatus status) { this.status = status; }
    public String getRejectReason() { return rejectReason; }
    public void setRejectReason(String rejectReason) { this.rejectReason = rejectReason; }
    public int getViewCount() { return viewCount; }
    public void setViewCount(int viewCount) { this.viewCount = viewCount; }
    public int getLikeCount() { return likeCount; }
    public void setLikeCount(int likeCount) { this.likeCount = likeCount; }
    public int getFavoriteCount() { return favoriteCount; }
    public void setFavoriteCount(int favoriteCount) { this.favoriteCount = favoriteCount; }
    public int getCommentCount() { return commentCount; }
    public void setCommentCount(int commentCount) { this.commentCount = commentCount; }
    public double getHotScore() { return hotScore; }
    public void setHotScore(double hotScore) { this.hotScore = hotScore; }
    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
