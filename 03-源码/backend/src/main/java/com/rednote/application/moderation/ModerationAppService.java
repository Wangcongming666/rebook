package com.rednote.application.moderation;

import com.rednote.application.feed.FeedAppService;
import com.rednote.common.BizException;
import com.rednote.common.ErrorCode;
import com.rednote.common.PageResult;
import com.rednote.domain.interaction.InteractionRepository;
import com.rednote.domain.interaction.InteractionRepository.Report;
import com.rednote.domain.moderation.ModerationRepository;
import com.rednote.domain.moderation.ModerationRepository.ReviewRecord;
import com.rednote.domain.note.Note;
import com.rednote.domain.note.NoteRepository;
import com.rednote.domain.note.NoteStatus;
import com.rednote.domain.notification.NotificationRepository.DomainEvent;
import com.rednote.domain.notification.NotificationRepository.NotifyType;
import com.rednote.domain.port.InfrastructurePorts.CachePort;
import com.rednote.domain.port.InfrastructurePorts.EventPublisherPort;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ModerationAppService {

    private final NoteRepository noteRepository;
    private final ModerationRepository moderationRepository;
    private final InteractionRepository interactionRepository;
    private final EventPublisherPort eventPublisher;
    private final CachePort cachePort;

    public record ReviewDecisionCmd(
            @NotBlank(message = "审核动作不能为空") String decision, // APPROVE | REJECT | TAKEDOWN | ESCALATE
            @Size(max = 250) String reason
    ) {}

    public record HandleReportCmd(
            @NotBlank(message = "处置方式不能为空") String action, // DISMISS | TAKEDOWN | ESCALATE
            @Size(max = 250) String result
    ) {}

    public PageResult<Note> listPendingQueue(int page, int size) {
        return listPendingQueue("REVIEWER", "PRIMARY", page, size);
    }

    public PageResult<Note> listPendingQueue(String operatorRole, String scope, int page, int size) {
        List<NoteStatus> statuses;
        if (isSuperAdmin(operatorRole)) {
            String normalizedScope = scope == null || scope.isBlank() ? "ESCALATED" : scope.trim().toUpperCase();
            statuses = switch (normalizedScope) {
                case "PRIMARY" -> List.of(NoteStatus.PENDING_REVIEW, NoteStatus.APPEALING);
                case "ALL" -> List.of(NoteStatus.ESCALATED, NoteStatus.PENDING_REVIEW, NoteStatus.APPEALING);
                default -> List.of(NoteStatus.ESCALATED);
            };
        } else {
            statuses = List.of(NoteStatus.PENDING_REVIEW, NoteStatus.APPEALING);
        }
        return noteRepository.findByStatuses(
                statuses,
                Math.max(page, 1),
                Math.min(Math.max(size, 1), 50)
        );
    }

    @Transactional(rollbackFor = Exception.class)
    public Note reviewNote(Long adminId, Long noteId, ReviewDecisionCmd cmd) {
        return reviewNote(adminId, "SUPER_ADMIN", noteId, cmd);
    }

    @Transactional(rollbackFor = Exception.class)
    public Note reviewNote(Long operatorId, String operatorRole, Long noteId, ReviewDecisionCmd cmd) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new BizException(ErrorCode.NOTE_NOT_FOUND));
        NoteStatus from = note.getStatus();
        String decision = cmd.decision().trim().toUpperCase();

        if (from == NoteStatus.ESCALATED && !isSuperAdmin(operatorRole)) {
            throw new BizException(ErrorCode.FORBIDDEN, "该笔记已上报管理员终审，仅超级管理员可作出最终裁决");
        }

        if ("ESCALATE".equals(decision)) {
            if (isSuperAdmin(operatorRole)) {
                throw new BizException(ErrorCode.BAD_REQUEST, "管理员已具备终审权限，请直接作出通过或驳回裁决");
            }
            note.escalate(cmd.reason());
            if (!noteRepository.updateWithOptimisticLock(note)) {
                throw new BizException(ErrorCode.CONCURRENT_MODIFICATION);
            }
            saveReviewRecord(noteId, operatorId, decision, from, note.getStatus(), cmd.reason());
            cachePort.delete("rednote:note:detail:" + noteId);
            log.info("审核员上报管理员终审 noteId={} operatorId={} {} -> {}", noteId, operatorId, from, note.getStatus());
            return note;
        }

        NotifyType notifyType;
        String notifyMsg;
        switch (decision) {
            case "APPROVE" -> {
                note.approve();
                notifyType = NotifyType.REVIEW_APPROVED;
                notifyMsg = "恭喜！你的笔记《" + note.getTitle() + "》已通过审核并发布上线";
            }
            case "REJECT" -> {
                note.reject(cmd.reason());
                notifyType = NotifyType.REVIEW_REJECTED;
                notifyMsg = "你的笔记《" + note.getTitle() + "》未通过审核：" + cmd.reason();
            }
            case "TAKEDOWN" -> {
                note.takedown(cmd.reason());
                notifyType = NotifyType.TAKEDOWN;
                notifyMsg = "你的笔记《" + note.getTitle() + "》因违规已下架：" + cmd.reason();
            }
            default -> throw new BizException(ErrorCode.BAD_REQUEST, "不支持的审核动作：" + decision);
        }

        if (!noteRepository.updateWithOptimisticLock(note)) {
            throw new BizException(ErrorCode.CONCURRENT_MODIFICATION);
        }
        saveReviewRecord(noteId, operatorId, decision, from, note.getStatus(), cmd.reason());

        cachePort.delete("rednote:note:detail:" + noteId);
        cachePort.deleteByPrefix("rednote:feed:");
        if (note.getStatus() == NoteStatus.PUBLISHED) {
            cachePort.zAdd(FeedAppService.HOT_NOTES_ZSET_KEY, String.valueOf(noteId), note.getHotScore());
        } else {
            cachePort.zRemove(FeedAppService.HOT_NOTES_ZSET_KEY, String.valueOf(noteId));
        }

        eventPublisher.publish(new DomainEvent(
                UUID.randomUUID().toString(),
                "review." + decision.toLowerCase(),
                note.getAuthorId(),
                operatorId,
                notifyType,
                noteId,
                notifyMsg
        ));
        log.info("审核完成 noteId={} operatorId={} role={} {} -> {}", noteId, operatorId, operatorRole, from, note.getStatus());
        return note;
    }

    public PageResult<Report> listReports(String status, int page, int size) {
        return listReports("REVIEWER", status, page, size);
    }

    public PageResult<Report> listReports(String operatorRole, String status, int page, int size) {
        String targetStatus = (status == null || status.isBlank())
                ? (isSuperAdmin(operatorRole) ? "ESCALATED" : "PENDING")
                : status.trim().toUpperCase();
        return interactionRepository.findReportsByStatus(
                targetStatus,
                Math.max(page, 1),
                Math.min(Math.max(size, 1), 50)
        );
    }

    @Transactional(rollbackFor = Exception.class)
    public void handleReport(Long adminId, Long reportId, Long noteId, HandleReportCmd cmd) {
        handleReport(adminId, "SUPER_ADMIN", reportId, noteId, cmd);
    }

    @Transactional(rollbackFor = Exception.class)
    public void handleReport(Long operatorId, String operatorRole, Long reportId, Long noteId, HandleReportCmd cmd) {
        interactionRepository.findReportById(reportId).ifPresent(report -> {
            if ("ESCALATED".equalsIgnoreCase(report.getStatus()) && !isSuperAdmin(operatorRole)) {
                throw new BizException(ErrorCode.FORBIDDEN, "该举报已上报管理员终审，仅超级管理员可处置");
            }
        });

        String action = cmd.action().trim().toUpperCase();
        switch (action) {
            case "ESCALATE" -> {
                if (isSuperAdmin(operatorRole)) {
                    throw new BizException(ErrorCode.BAD_REQUEST, "管理员已具备终审权限，请直接核实下架或驳回举报");
                }
                if (cmd.result() == null || cmd.result().isBlank()) {
                    throw new BizException(ErrorCode.BAD_REQUEST, "上报管理员必须填写存疑说明");
                }
                interactionRepository.updateReportStatus(reportId, "ESCALATED", "审核员上报管理员：" + cmd.result().trim());
                log.info("举报工单已上报管理员终审 reportId={} noteId={} operatorId={}", reportId, noteId, operatorId);
            }
            case "TAKEDOWN" -> {
                String reason = cmd.result() != null && !cmd.result().isBlank() ? cmd.result().trim() : "经举报核实违反社区规范";
                reviewNote(operatorId, operatorRole, noteId, new ReviewDecisionCmd("TAKEDOWN", reason));
                String summary = isSuperAdmin(operatorRole) ? "管理员终审核实并下架笔记：" + reason : "已核实并下架笔记：" + reason;
                interactionRepository.updateReportStatus(reportId, "RESOLVED", summary);
            }
            case "DISMISS" -> {
                String reason = cmd.result() != null && !cmd.result().isBlank() ? cmd.result().trim() : "核实未发现违规";
                String summary = isSuperAdmin(operatorRole) ? "管理员终审驳回举报：" + reason : reason;
                interactionRepository.updateReportStatus(reportId, "DISMISSED", summary);
            }
            default -> throw new BizException(ErrorCode.BAD_REQUEST, "不支持的举报处置方式：" + action);
        }
    }

    private boolean isSuperAdmin(String role) {
        return "SUPER_ADMIN".equalsIgnoreCase(role);
    }

    private void saveReviewRecord(Long noteId, Long operatorId, String action,
                                  NoteStatus from, NoteStatus to, String reason) {
        ReviewRecord rec = new ReviewRecord();
        rec.setNoteId(noteId);
        rec.setOperatorId(operatorId);
        rec.setAction(action);
        rec.setFromStatus(from.name());
        rec.setToStatus(to.name());
        rec.setReason(reason != null ? reason : "");
        rec.setCreatedAt(LocalDateTime.now());
        moderationRepository.saveRecord(rec);
    }
}
