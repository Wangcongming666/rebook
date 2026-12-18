package com.rednote.application.user;

import com.rednote.application.user.AuthAppService.UserBriefVO;
import com.rednote.common.BizException;
import com.rednote.common.ErrorCode;
import com.rednote.domain.notification.NotificationRepository.DomainEvent;
import com.rednote.domain.notification.NotificationRepository.NotifyType;
import com.rednote.domain.port.InfrastructurePorts.EventPublisherPort;
import com.rednote.domain.port.InfrastructurePorts.TokenProviderPort;
import com.rednote.domain.user.User;
import com.rednote.domain.user.UserRepository;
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
public class UserAppService {

    private final UserRepository userRepository;
    private final EventPublisherPort eventPublisher;
    private final TokenProviderPort tokenProvider;

    public record UpdateProfileCmd(
            @Size(min = 1, max = 30, message = "昵称长度 1~30") String nickname,
            @Size(max = 200, message = "简介不超过 200 字") String bio,
            String avatarUrl
    ) {}

    public record ProfileVO(UserBriefVO user, boolean following) {}

    public record FollowToggleVO(boolean following, int followerCount) {}

    public ProfileVO getProfile(Long targetUserId, Long viewerId) {
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new BizException(ErrorCode.NOT_FOUND, "用户不存在"));
        boolean following = viewerId != null && !viewerId.equals(targetUserId)
                && userRepository.existsFollow(viewerId, targetUserId);
        return new ProfileVO(UserBriefVO.from(user), following);
    }

    @Transactional(rollbackFor = Exception.class)
    public UserBriefVO updateProfile(Long userId, UpdateProfileCmd cmd) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BizException(ErrorCode.NOT_FOUND));
        if (cmd.nickname() != null && !cmd.nickname().isBlank()) {
            user.setNickname(cmd.nickname().trim());
        }
        if (cmd.bio() != null) {
            user.setBio(cmd.bio().trim());
        }
        if (cmd.avatarUrl() != null && !cmd.avatarUrl().isBlank()) {
            user.setAvatarUrl(cmd.avatarUrl().trim());
        }
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.update(user);
        return UserBriefVO.from(user);
    }

    public record ManageUserCmd(String role, Integer status) {}

    public record UserManageVO(Long id, String username, String nickname, String avatarUrl,
                               String role, int status, int followerCount, int followingCount) {
        public static UserManageVO from(User u) {
            return new UserManageVO(u.getId(), u.getUsername(), u.getNickname(), u.getAvatarUrl(),
                    u.getRole().name(), u.getStatus(), u.getFollowerCount(), u.getFollowingCount());
        }
    }

    public List<UserManageVO> listAllUsers(int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 50);
        int offset = (Math.max(page, 1) - 1) * safeSize;
        return userRepository.findAll(offset, safeSize).stream().map(UserManageVO::from).toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public UserManageVO manageUser(Long targetUserId, ManageUserCmd cmd) {
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new BizException(ErrorCode.NOT_FOUND, "用户不存在"));
        if (cmd.role() != null && !cmd.role().isBlank()) {
            user.changeRole(com.rednote.domain.user.UserRole.valueOf(cmd.role().trim().toUpperCase()));
        }
        if (cmd.status() != null) {
            user.updateStatus(cmd.status());
        }
        userRepository.update(user);
        log.info("超级管理员更新用户权限/状态 targetUserId={} role={} status={}", targetUserId, user.getRole(), user.getStatus());
        return UserManageVO.from(user);
    }

    @Transactional(rollbackFor = Exception.class)
    public FollowToggleVO toggleFollow(Long followerId, Long followeeId) {
        if (followerId.equals(followeeId)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "不能关注自己");
        }
        User followee = userRepository.findById(followeeId)
                .orElseThrow(() -> new BizException(ErrorCode.NOT_FOUND, "目标用户不存在"));
        User follower = userRepository.findById(followerId)
                .orElseThrow(() -> new BizException(ErrorCode.NOT_FOUND));

        boolean currentlyFollowing = userRepository.existsFollow(followerId, followeeId);
        if (currentlyFollowing) {
            if (userRepository.deleteFollow(followerId, followeeId)) {
                userRepository.adjustFollowCounts(followerId, followeeId, -1);
                return new FollowToggleVO(false, Math.max(0, followee.getFollowerCount() - 1));
            }
            return new FollowToggleVO(false, followee.getFollowerCount());
        } else {
            if (userRepository.insertFollow(followerId, followeeId)) {
                userRepository.adjustFollowCounts(followerId, followeeId, 1);
                eventPublisher.publish(new DomainEvent(
                        UUID.randomUUID().toString(),
                        "interaction.follow",
                        followeeId,
                        followerId,
                        NotifyType.FOLLOW,
                        followerId,
                        follower.getNickname() + " 关注了你"
                ));
                return new FollowToggleVO(true, followee.getFollowerCount() + 1);
            }
            return new FollowToggleVO(true, followee.getFollowerCount());
        }
    }

    public List<UserBriefVO> getFollowers(Long userId, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 50);
        int offset = (Math.max(page, 1) - 1) * safeSize;
        return userRepository.findFollowers(userId, offset, safeSize).stream().map(UserBriefVO::from).toList();
    }

    public List<UserBriefVO> getFollowees(Long userId, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 50);
        int offset = (Math.max(page, 1) - 1) * safeSize;
        return userRepository.findFollowees(userId, offset, safeSize).stream().map(UserBriefVO::from).toList();
    }
}
