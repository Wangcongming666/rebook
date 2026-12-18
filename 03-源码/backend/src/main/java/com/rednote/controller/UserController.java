package com.rednote.controller;

import com.rednote.application.user.AuthAppService.UserBriefVO;
import com.rednote.application.user.UserAppService;
import com.rednote.application.user.UserAppService.*;
import com.rednote.common.Result;
import com.rednote.common.SecurityContextHolderUtil;
import com.rednote.common.SecurityContextHolderUtil.AuthPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UserController {

    private final UserAppService userAppService;

    @GetMapping("/users/me")
    public Result<ProfileVO> me() {
        Long uid = SecurityContextHolderUtil.currentUserId();
        return Result.ok(userAppService.getProfile(uid, uid));
    }

    @GetMapping("/users/{id}")
    public Result<ProfileVO> profile(@PathVariable Long id) {
        AuthPrincipal p = SecurityContextHolderUtil.currentOrNull();
        return Result.ok(userAppService.getProfile(id, p != null ? p.userId() : null));
    }

    @PutMapping("/users/me")
    public Result<UserBriefVO> updateMe(@Valid @RequestBody UpdateProfileCmd cmd) {
        return Result.ok(userAppService.updateProfile(SecurityContextHolderUtil.currentUserId(), cmd));
    }

    @PostMapping("/users/{id}/follow")
    public Result<FollowToggleVO> toggleFollow(@PathVariable Long id) {
        return Result.ok(userAppService.toggleFollow(SecurityContextHolderUtil.currentUserId(), id));
    }

    @GetMapping("/users/{id}/followers")
    public Result<List<UserBriefVO>> followers(@PathVariable Long id,
                                               @RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int size) {
        return Result.ok(userAppService.getFollowers(id, page, size));
    }

    @GetMapping("/users/{id}/followees")
    public Result<List<UserBriefVO>> followees(@PathVariable Long id,
                                               @RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int size) {
        return Result.ok(userAppService.getFollowees(id, page, size));
    }

    @GetMapping("/admin/users")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result<List<UserManageVO>> listAllUsers(@RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "30") int size) {
        return Result.ok(userAppService.listAllUsers(page, size));
    }

    @PutMapping("/admin/users/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Result<UserManageVO> manageUser(@PathVariable Long id, @RequestBody ManageUserCmd cmd) {
        return Result.ok(userAppService.manageUser(id, cmd));
    }
}
