package com.rednote.controller;

import com.rednote.application.interaction.InteractionAppService;
import com.rednote.application.interaction.InteractionAppService.*;
import com.rednote.common.Result;
import com.rednote.common.SecurityContextHolderUtil;
import com.rednote.domain.interaction.InteractionRepository.FavoriteFolder;
import com.rednote.domain.interaction.InteractionRepository.Report;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class InteractionController {

    private final InteractionAppService interactionAppService;

    @PostMapping("/notes/{id}/like")
    public Result<ToggleLikeVO> toggleLike(@PathVariable Long id) {
        return Result.ok(interactionAppService.toggleLike(SecurityContextHolderUtil.currentUserId(), id));
    }

    @PostMapping("/notes/{id}/favorite")
    public Result<ToggleFavoriteVO> toggleFavorite(@PathVariable Long id,
                                                   @RequestParam(required = false) Long folderId) {
        return Result.ok(interactionAppService.toggleFavorite(SecurityContextHolderUtil.currentUserId(), id, folderId));
    }

    @GetMapping("/favorites/folders")
    public Result<List<FavoriteFolder>> listFolders() {
        return Result.ok(interactionAppService.listFolders(SecurityContextHolderUtil.currentUserId()));
    }

    @PostMapping("/favorites/folders")
    public Result<FavoriteFolder> createFolder(@Valid @RequestBody CreateFolderCmd cmd) {
        return Result.ok(interactionAppService.createFolder(SecurityContextHolderUtil.currentUserId(), cmd));
    }

    @GetMapping("/notes/{id}/comments")
    public Result<List<CommentVO>> listComments(@PathVariable Long id) {
        return Result.ok(interactionAppService.listComments(id));
    }

    @PostMapping("/notes/{id}/comments")
    public Result<CommentVO> addComment(@PathVariable Long id, @Valid @RequestBody CreateCommentCmd cmd) {
        return Result.ok(interactionAppService.addComment(SecurityContextHolderUtil.currentUserId(), id, cmd));
    }

    @PostMapping("/notes/{id}/report")
    public Result<Report> report(@PathVariable Long id, @Valid @RequestBody CreateReportCmd cmd) {
        return Result.ok(interactionAppService.submitReport(SecurityContextHolderUtil.currentUserId(), id, cmd));
    }
}
