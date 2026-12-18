package com.rednote.controller;

import com.rednote.application.feed.FeedAppService;
import com.rednote.application.feed.FeedAppService.NoteCardVO;
import com.rednote.common.PageResult;
import com.rednote.common.Result;
import com.rednote.common.SecurityContextHolderUtil;
import com.rednote.common.SecurityContextHolderUtil.AuthPrincipal;
import com.rednote.domain.note.Topic;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/feed")
@RequiredArgsConstructor
public class FeedController {

    private final FeedAppService feedAppService;

    @GetMapping("/discover")
    public Result<PageResult<NoteCardVO>> discover(
            @RequestParam(required = false) String channel,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long topicId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "16") int size) {
        AuthPrincipal p = SecurityContextHolderUtil.currentOrNull();
        return Result.ok(feedAppService.queryDiscoverFeed(channel, keyword, topicId, page, size, p != null ? p.userId() : null));
    }

    @GetMapping("/following")
    public Result<PageResult<NoteCardVO>> following(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "16") int size) {
        return Result.ok(feedAppService.queryFollowingFeed(SecurityContextHolderUtil.currentUserId(), page, size));
    }

    @GetMapping("/topics/hot")
    public Result<List<Topic>> hotTopics(@RequestParam(defaultValue = "10") int limit) {
        return Result.ok(feedAppService.getHotTopics(limit));
    }
}
