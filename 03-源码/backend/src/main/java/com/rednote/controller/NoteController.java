package com.rednote.controller;

import com.rednote.application.note.NoteAppService;
import com.rednote.application.note.NoteAppService.AppealCmd;
import com.rednote.application.note.NoteAppService.NoteDetailVO;
import com.rednote.application.note.NoteAppService.SaveNoteCmd;
import com.rednote.common.PageResult;
import com.rednote.common.Result;
import com.rednote.common.SecurityContextHolderUtil;
import com.rednote.common.SecurityContextHolderUtil.AuthPrincipal;
import com.rednote.domain.note.Note;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notes")
@RequiredArgsConstructor
public class NoteController {

    private final NoteAppService noteAppService;

    @PostMapping
    public Result<NoteDetailVO> create(@Valid @RequestBody SaveNoteCmd cmd) {
        return Result.ok(noteAppService.createNote(SecurityContextHolderUtil.currentUserId(), cmd));
    }

    @PutMapping("/{id}")
    public Result<NoteDetailVO> update(@PathVariable Long id, @Valid @RequestBody SaveNoteCmd cmd) {
        return Result.ok(noteAppService.updateNote(SecurityContextHolderUtil.currentUserId(), id, cmd));
    }

    @PostMapping("/{id}/submit")
    public Result<NoteDetailVO> submit(@PathVariable Long id) {
        return Result.ok(noteAppService.submitNote(SecurityContextHolderUtil.currentUserId(), id));
    }

    @PostMapping("/{id}/appeal")
    public Result<NoteDetailVO> appeal(@PathVariable Long id, @Valid @RequestBody AppealCmd cmd) {
        return Result.ok(noteAppService.appealNote(SecurityContextHolderUtil.currentUserId(), id, cmd));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        AuthPrincipal p = SecurityContextHolderUtil.requireCurrent();
        boolean privileged = "REVIEWER".equals(p.role()) || "SUPER_ADMIN".equals(p.role());
        noteAppService.deleteNote(p.userId(), privileged, id);
        return Result.ok();
    }

    @GetMapping("/{id}")
    public Result<NoteDetailVO> detail(@PathVariable Long id) {
        AuthPrincipal p = SecurityContextHolderUtil.currentOrNull();
        Long uid = p != null ? p.userId() : null;
        boolean canReview = p != null && ("REVIEWER".equals(p.role()) || "SUPER_ADMIN".equals(p.role()));
        return Result.ok(noteAppService.getNoteDetail(id, uid, canReview));
    }

    @GetMapping("/mine")
    public Result<PageResult<Note>> mine(@RequestParam(required = false) String status,
                                         @RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        return Result.ok(noteAppService.listMyNotes(SecurityContextHolderUtil.currentUserId(), status, page, size));
    }
}
