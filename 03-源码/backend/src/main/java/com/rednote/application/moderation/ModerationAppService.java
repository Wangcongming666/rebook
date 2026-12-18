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
            @NotBlank(message = "审核动作不能为空") String decision, // APPROVE | REJECT | TAKEDOWN
            @Size(max = 250) String reason
    ) {}

    public record HandleReportCmd(
            @NotBlank(message = "处置方式不能为空") String action, // DISMISS | TAKEDOWN
            @Size(max = 250) String result
    ) {}

    public PageResult<Note> listPendingQueue(int page, int size) {
        return noteRepository.findByStatuses(
                List.of(NoteStatus.PENDING_REVIEW, NoteStatus.APPEALING),
                Math.max(page, 1),
                Math.min(Math.max(size, 1), 50)
        );
    }

    @Transactional(rollbackFor = Exception.class)
    public Note reviewNote(Long adminId, Long noteId, ReviewDecisionCmd cmd) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new BizException(ErrorCode.NOTE_NOT_FOUND));
        NoteStatus from = note.getStatus();
        String decision = cmd.decision().trim().toUpperCase();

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
        ReviewRecord rec = new ReviewRecord();
        rec.setNoteId(noteId);
        rec.setOperatorId(adminId);
        rec.setAction(decision);
        rec.setFromStatus(from.name());
        rec.setToStatus(note.getStatus().name());
        rec.setReason(cmd.reason() != null ? cmd.reason() : "");
        rec.setCreatedAt(LocalDateTime.now());
        moderationRepository.saveRecord(rec);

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
                adminId,
                notifyType,
                noteId,
                notifyMsg
        ));
        log.info("审核完成 noteId={} adminId={} {} -> {}", noteId, adminId, from, note.getStatus());
        return note;
    }

    public PageResult<Report> listReports(String status, int page, int size) {
        return interactionRepository.findReportsByStatus(
                status == null || status.isBlank() ? "PENDING" : status,
                Math.max(page, 1),
                Math.min(Math.max(size, 1), 50)
        );
    }

    @Transactional(rollbackFor = Exception.class)
    public void handleReport(Long adminId, Long reportId, Long noteId, HandleReportCmd cmd) {
        String action = cmd.action().trim().toUpperCase();
        if ("TAKEDOWN".equals(action)) {
            reviewNote(adminId, noteId, new ReviewDecisionCmd("TAKEDOWN",
                    cmd.result() != null && !cmd.result().isBlank() ? cmd.result() : "经举报核实违反社区规范"));
            interactionRepository.updateReportStatus(reportId, "RESOLVED", "已核实并下架笔记");
        } else {
            interactionRepository.updateReportStatus(reportId, "DISMISSED",
                    cmd.result() != null && !cmd.result().isBlank() ? cmd.result() : "核实未发现违规");
        }
    }
}
