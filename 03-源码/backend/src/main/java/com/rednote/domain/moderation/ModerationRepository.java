package com.rednote.domain.moderation;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 审核记录实体与仓储接口
 */
public interface ModerationRepository {

    class ReviewRecord {
        private Long id;
        private Long noteId;
        private Long operatorId;
        private String action;
        private String fromStatus;
        private String toStatus;
        private String reason;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getNoteId() { return noteId; }
        public void setNoteId(Long noteId) { this.noteId = noteId; }
        public Long getOperatorId() { return operatorId; }
        public void setOperatorId(Long operatorId) { this.operatorId = operatorId; }
        public String getAction() { return action; }
        public void setAction(String action) { this.action = action; }
        public String getFromStatus() { return fromStatus; }
        public void setFromStatus(String fromStatus) { this.fromStatus = fromStatus; }
        public String getToStatus() { return toStatus; }
        public void setToStatus(String toStatus) { this.toStatus = toStatus; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    void saveRecord(ReviewRecord record);
    List<ReviewRecord> findRecordsByNoteId(Long noteId);
}
