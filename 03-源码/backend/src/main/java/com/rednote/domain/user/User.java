package com.rednote.domain.user;

import com.rednote.common.BizException;
import com.rednote.common.ErrorCode;

import java.time.LocalDateTime;

/**
 * 用户领域实体（纯 Java，零框架依赖）
 */
public class User {
    private Long id;
    private String username;
    private String passwordHash;
    private String nickname;
    private String avatarUrl;
    private String bio;
    private UserRole role;
    private int status;
    private int followerCount;
    private int followingCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public void changeRole(UserRole newRole) {
        if (this.role == UserRole.SUPER_ADMIN) {
            throw new BizException(ErrorCode.FORBIDDEN, "不允许修改超级管理员角色");
        }
        this.role = newRole;
        this.updatedAt = LocalDateTime.now();
    }

    public void updateStatus(int newStatus) {
        if (this.role == UserRole.SUPER_ADMIN && newStatus == 0) {
            throw new BizException(ErrorCode.FORBIDDEN, "不允许封禁超级管理员");
        }
        this.status = newStatus;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isActive() {
        return this.status == 1;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public UserRole getRole() { return role; }
    public void setRole(UserRole role) { this.role = role; }
    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }
    public int getFollowerCount() { return followerCount; }
    public void setFollowerCount(int followerCount) { this.followerCount = followerCount; }
    public int getFollowingCount() { return followingCount; }
    public void setFollowingCount(int followingCount) { this.followingCount = followingCount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
