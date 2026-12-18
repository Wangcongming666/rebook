package com.rednote.controller;

import com.rednote.application.moderation.ModerationAppService;
import com.rednote.application.moderation.ModerationAppService.HandleReportCmd;
import com.rednote.application.moderation.ModerationAppService.ReviewDecisionCmd;
import com.rednote.common.PageResult;
import com.rednote.common.Result;
import com.rednote.common.SecurityContextHolderUtil;
import com.rednote.domain.interaction.InteractionRepository.Report;
import com.rednote.domain.note.Note;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAnyRole('REVIEWER', 'SUPER_ADMIN')")
@RequiredArgsConstructor
public class ModerationController {

    private final ModerationAppService moderationAppService;

    @GetMapping("/reviews/pending")
    public Result<PageResult<Note>> pendingQueue(@RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return Result.ok(moderationAppService.listPendingQueue(page, size));
    }

    @PostMapping("/reviews/{noteId}")
    public Result<Note> review(@PathVariable Long noteId, @Valid @RequestBody ReviewDecisionCmd cmd) {
        return Result.ok(moderationAppService.reviewNote(SecurityContextHolderUtil.currentUserId(), noteId, cmd));
    }

    @GetMapping("/reports")
    public Result<PageResult<Report>> reports(@RequestParam(defaultValue = "PENDING") String status,
                                              @RequestParam(defaultValue = "1") int page,
                                              @RequestParam(defaultValue = "20") int size) {
        return Result.ok(moderationAppService.listReports(status, page, size));
    }

    @PostMapping("/reports/{reportId}/handle")
    public Result<Void> handleReport(@PathVariable Long reportId,
                                     @RequestParam Long noteId,
                                     @Valid @RequestBody HandleReportCmd cmd) {
        moderationAppService.handleReport(SecurityContextHolderUtil.currentUserId(), reportId, noteId, cmd);
        return Result.ok();
    }
}
