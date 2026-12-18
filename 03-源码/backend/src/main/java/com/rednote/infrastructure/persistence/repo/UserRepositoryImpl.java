package com.rednote.infrastructure.persistence.repo;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.rednote.domain.user.User;
import com.rednote.domain.user.UserRepository;
import com.rednote.domain.user.UserRole;
import com.rednote.infrastructure.persistence.mapper.UserFollowMapper;
import com.rednote.infrastructure.persistence.mapper.UserMapper;
import com.rednote.infrastructure.persistence.po.UserFollowPO;
import com.rednote.infrastructure.persistence.po.UserPO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class UserRepositoryImpl implements UserRepository {

    private final UserMapper userMapper;
    private final UserFollowMapper userFollowMapper;

    @Override
    public Optional<User> findById(Long id) {
        return Optional.ofNullable(userMapper.selectById(id)).map(this::toDomain);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        UserPO po = userMapper.selectOne(new LambdaQueryWrapper<UserPO>().eq(UserPO::getUsername, username));
        return Optional.ofNullable(po).map(this::toDomain);
    }

    @Override
    public Map<Long, User> findMapByIds(Set<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return userMapper.selectBatchIds(ids).stream()
                .map(this::toDomain)
                .collect(Collectors.toMap(User::getId, Function.identity()));
    }

    @Override
    public User save(User user) {
        UserPO po = toPO(user);
        userMapper.insert(po);
        user.setId(po.getId());
        return user;
    }

    @Override
    public void update(User user) {
        userMapper.updateById(toPO(user));
    }

    @Override
    public long countAll() {
        return userMapper.selectCount(null);
    }

    @Override
    public List<User> findAll(int offset, int limit) {
        return userMapper.selectList(new LambdaQueryWrapper<UserPO>()
                        .orderByAsc(UserPO::getId)
                        .last("LIMIT " + offset + ", " + limit))
                .stream().map(this::toDomain).toList();
    }

    @Override
    public boolean existsFollow(Long followerId, Long followeeId) {
        return userFollowMapper.selectCount(new LambdaQueryWrapper<UserFollowPO>()
                .eq(UserFollowPO::getFollowerId, followerId)
                .eq(UserFollowPO::getFolloweeId, followeeId)) > 0;
    }

    @Override
    public boolean insertFollow(Long followerId, Long followeeId) {
        try {
            UserFollowPO po = new UserFollowPO();
            po.setFollowerId(followerId);
            po.setFolloweeId(followeeId);
            po.setCreatedAt(LocalDateTime.now());
            return userFollowMapper.insert(po) > 0;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    @Override
    public boolean deleteFollow(Long followerId, Long followeeId) {
        return userFollowMapper.delete(new LambdaQueryWrapper<UserFollowPO>()
                .eq(UserFollowPO::getFollowerId, followerId)
                .eq(UserFollowPO::getFolloweeId, followeeId)) > 0;
    }

    @Override
    public void adjustFollowCounts(Long followerId, Long followeeId, int delta) {
        String op = delta >= 0 ? " + " + delta : " - " + Math.abs(delta);
        userMapper.update(null, new LambdaUpdateWrapper<UserPO>()
                .eq(UserPO::getId, followerId)
                .setSql("following_count = GREATEST(0, following_count" + op + ")"));
        userMapper.update(null, new LambdaUpdateWrapper<UserPO>()
                .eq(UserPO::getId, followeeId)
                .setSql("follower_count = GREATEST(0, follower_count" + op + ")"));
    }

    @Override
    public List<Long> findFolloweeIds(Long followerId) {
        return userFollowMapper.selectList(new LambdaQueryWrapper<UserFollowPO>()
                        .eq(UserFollowPO::getFollowerId, followerId))
                .stream().map(UserFollowPO::getFolloweeId).toList();
    }

    @Override
    public List<User> findFollowers(Long userId, int offset, int limit) {
        List<Long> ids = userFollowMapper.selectList(new LambdaQueryWrapper<UserFollowPO>()
                        .eq(UserFollowPO::getFolloweeId, userId)
                        .orderByDesc(UserFollowPO::getCreatedAt)
                        .last("LIMIT " + offset + ", " + limit))
                .stream().map(UserFollowPO::getFollowerId).toList();
        if (ids.isEmpty()) return List.of();
        return userMapper.selectBatchIds(ids).stream().map(this::toDomain).toList();
    }

    @Override
    public List<User> findFollowees(Long userId, int offset, int limit) {
        List<Long> ids = userFollowMapper.selectList(new LambdaQueryWrapper<UserFollowPO>()
                        .eq(UserFollowPO::getFollowerId, userId)
                        .orderByDesc(UserFollowPO::getCreatedAt)
                        .last("LIMIT " + offset + ", " + limit))
                .stream().map(UserFollowPO::getFolloweeId).toList();
        if (ids.isEmpty()) return List.of();
        return userMapper.selectBatchIds(ids).stream().map(this::toDomain).toList();
    }

    private User toDomain(UserPO po) {
        User u = new User();
        u.setId(po.getId());
        u.setUsername(po.getUsername());
        u.setPasswordHash(po.getPasswordHash());
        u.setNickname(po.getNickname());
        u.setAvatarUrl(po.getAvatarUrl());
        u.setBio(po.getBio());
        u.setRole(parseRole(po.getRole()));
        u.setStatus(po.getStatus() != null ? po.getStatus() : 1);
        u.setFollowerCount(po.getFollowerCount() != null ? po.getFollowerCount() : 0);
        u.setFollowingCount(po.getFollowingCount() != null ? po.getFollowingCount() : 0);
        u.setCreatedAt(po.getCreatedAt());
        u.setUpdatedAt(po.getUpdatedAt());
        return u;
    }

    private UserRole parseRole(String raw) {
        if (raw == null) return UserRole.USER;
        return switch (raw.toUpperCase()) {
            case "SUPER_ADMIN", "ADMIN" -> UserRole.SUPER_ADMIN;
            case "REVIEWER" -> UserRole.REVIEWER;
            default -> UserRole.USER;
        };
    }

    private UserPO toPO(User u) {
        UserPO po = new UserPO();
        po.setId(u.getId());
        po.setUsername(u.getUsername());
        po.setPasswordHash(u.getPasswordHash());
        po.setNickname(u.getNickname());
        po.setAvatarUrl(u.getAvatarUrl());
        po.setBio(u.getBio());
        po.setRole(u.getRole().name());
        po.setStatus(u.getStatus());
        po.setFollowerCount(u.getFollowerCount());
        po.setFollowingCount(u.getFollowingCount());
        po.setCreatedAt(u.getCreatedAt());
        po.setUpdatedAt(u.getUpdatedAt());
        return po;
    }
}
