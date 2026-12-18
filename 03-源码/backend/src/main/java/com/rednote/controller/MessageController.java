package com.rednote.controller;

import com.rednote.application.notification.MessageAppService;
import com.rednote.application.notification.MessageAppService.ConversationVO;
import com.rednote.application.notification.MessageAppService.SendMsgCmd;
import com.rednote.application.user.AuthAppService.UserBriefVO;
import com.rednote.common.Result;
import com.rednote.common.SecurityContextHolderUtil;
import com.rednote.domain.notification.MessageRepository.DirectMessage;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageAppService messageAppService;

    @GetMapping("/conversations")
    public Result<List<ConversationVO>> conversations() {
        return Result.ok(messageAppService.listConversations(SecurityContextHolderUtil.currentUserId()));
    }

    @GetMapping("/contacts")
    public Result<List<UserBriefVO>> contacts() {
        return Result.ok(messageAppService.listContacts(SecurityContextHolderUtil.currentUserId()));
    }

    @GetMapping("/{peerId}")
    public Result<List<DirectMessage>> messages(@PathVariable Long peerId) {
        return Result.ok(messageAppService.listConversationMessages(SecurityContextHolderUtil.currentUserId(), peerId));
    }

    @PostMapping("/{peerId}")
    public Result<DirectMessage> send(@PathVariable Long peerId, @Valid @RequestBody SendMsgCmd cmd) {
        return Result.ok(messageAppService.sendMessage(SecurityContextHolderUtil.currentUserId(), peerId, cmd));
    }
}
