package com.rednote.domain.user;

/**
 * 社区三类角色枚举（满足 C1 多角色与权限体系：用户 / 审核员 / 超级管理员）
 */
public enum UserRole {
    USER,
    REVIEWER,
    SUPER_ADMIN;

    public boolean canReview() {
        return this == REVIEWER || this == SUPER_ADMIN;
    }

    public boolean isSuperAdmin() {
        return this == SUPER_ADMIN;
    }
}
