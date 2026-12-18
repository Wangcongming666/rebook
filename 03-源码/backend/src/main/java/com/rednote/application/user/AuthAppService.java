package com.rednote.application.user;

import com.rednote.common.BizException;
import com.rednote.common.ErrorCode;
import com.rednote.domain.port.InfrastructurePorts.PasswordHasherPort;
import com.rednote.domain.port.InfrastructurePorts.TokenProviderPort;
import com.rednote.domain.port.InfrastructurePorts.TokenProviderPort.TokenClaims;
import com.rednote.domain.port.InfrastructurePorts.TokenProviderPort.TokenPair;
import com.rednote.domain.user.User;
import com.rednote.domain.user.UserRepository;
import com.rednote.domain.user.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthAppService {

    private final UserRepository userRepository;
    private final PasswordHasherPort passwordHasher;
    private final TokenProviderPort tokenProvider;

    public record RegisterCmd(
            @NotBlank(message = "用户名不能为空") @Size(min = 3, max = 24, message = "用户名长度须为 3~24 位") String username,
            @NotBlank(message = "密码不能为空") @Size(min = 6, max = 32, message = "密码长度须为 6~32 位") String password,
            @NotBlank(message = "昵称不能为空") @Size(min = 1, max = 30, message = "昵称长度须为 1~30 位") String nickname
    ) {}

    public record LoginCmd(
            @NotBlank(message = "用户名不能为空") String username,
            @NotBlank(message = "密码不能为空") String password,
            String portal // 可选：USER / OPS / ADMIN，用于校验角色与登录入口匹配
    ) {}

    public record RefreshCmd(@NotBlank(message = "RefreshToken 不能为空") String refreshToken) {}

    public record UserBriefVO(Long id, String username, String nickname, String avatarUrl, String bio,
                              String role, int followerCount, int followingCount) {
        public static UserBriefVO from(User u) {
            return new UserBriefVO(u.getId(), u.getUsername(), u.getNickname(), u.getAvatarUrl(),
                    u.getBio(), u.getRole().name(), u.getFollowerCount(), u.getFollowingCount());
        }
    }

    public record AuthResponse(String accessToken, String refreshToken, long expiresInSeconds, UserBriefVO user) {}

    @Transactional(rollbackFor = Exception.class)
    public AuthResponse register(RegisterCmd cmd) {
        if (userRepository.findByUsername(cmd.username().trim()).isPresent()) {
            throw new BizException(ErrorCode.USERNAME_EXISTS);
        }
        User user = new User();
        user.setUsername(cmd.username().trim());
        user.setPasswordHash(passwordHasher.hash(cmd.password()));
        user.setNickname(cmd.nickname().trim());
        user.setAvatarUrl("https://api.dicebear.com/9.x/avataaars/svg?seed=" + cmd.username().trim());
        user.setBio("热爱生活，记录日常 ✨");
        user.setRole(UserRole.USER);
        user.setStatus(1);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        User saved = userRepository.save(user);
        TokenPair pair = tokenProvider.issueTokens(saved.getId(), saved.getUsername(), saved.getRole().name());
        log.info("新用户注册成功 userId={} username={}", saved.getId(), saved.getUsername());
        return new AuthResponse(pair.accessToken(), pair.refreshToken(), pair.expiresInSeconds(), UserBriefVO.from(saved));
    }

    public AuthResponse login(LoginCmd cmd) {
        User user = userRepository.findByUsername(cmd.username().trim())
                .orElseThrow(() -> new BizException(ErrorCode.AUTH_FAILED));
        if (!user.isActive()) {
            throw new BizException(ErrorCode.FORBIDDEN, "账号已被封禁");
        }
        if (!passwordHasher.matches(cmd.password(), user.getPasswordHash())) {
            throw new BizException(ErrorCode.AUTH_FAILED);
        }
        validatePortalAccess(user.getRole(), cmd.portal());
        TokenPair pair = tokenProvider.issueTokens(user.getId(), user.getUsername(), user.getRole().name());
        log.info("用户登录成功 userId={} role={} portal={}", user.getId(), user.getRole(), cmd.portal());
        return new AuthResponse(pair.accessToken(), pair.refreshToken(), pair.expiresInSeconds(), UserBriefVO.from(user));
    }

    private void validatePortalAccess(UserRole role, String portal) {
        if (portal == null || portal.isBlank()) {
            return;
        }
        switch (portal.trim().toUpperCase()) {
            case "USER" -> {
                if (role != UserRole.USER) {
                    throw new BizException(ErrorCode.FORBIDDEN, "内部运营/管理账号请从对应的专用登录入口进入");
                }
            }
            case "OPS" -> {
                if (role != UserRole.REVIEWER && role != UserRole.SUPER_ADMIN) {
                    throw new BizException(ErrorCode.FORBIDDEN, "该账号无内容审核与运营权限，请从社区用户入口登录");
                }
            }
            case "ADMIN" -> {
                if (role != UserRole.SUPER_ADMIN) {
                    throw new BizException(ErrorCode.FORBIDDEN, "仅超级管理员可登录平台总控台");
                }
            }
            default -> { /* ignore unknown portal */ }
        }
    }

    public AuthResponse refresh(RefreshCmd cmd) {
        TokenClaims claims = tokenProvider.parseRefreshToken(cmd.refreshToken())
                .orElseThrow(() -> new BizException(ErrorCode.UNAUTHORIZED, "RefreshToken 无效或已过期"));
        User user = userRepository.findById(claims.userId())
                .orElseThrow(() -> new BizException(ErrorCode.UNAUTHORIZED));
        TokenPair pair = tokenProvider.issueTokens(user.getId(), user.getUsername(), user.getRole().name());
        return new AuthResponse(pair.accessToken(), pair.refreshToken(), pair.expiresInSeconds(), UserBriefVO.from(user));
    }
}
