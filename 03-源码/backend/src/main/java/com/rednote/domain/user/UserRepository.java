package com.rednote.domain.user;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 用户与关注关系领域仓储接口
 */
public interface UserRepository {
    Optional<User> findById(Long id);
    Optional<User> findByUsername(String username);
    Map<Long, User> findMapByIds(Set<Long> ids);
    User save(User user);
    void update(User user);
    long countAll();
    List<User> findAll(int offset, int limit);

    boolean existsFollow(Long followerId, Long followeeId);
    boolean insertFollow(Long followerId, Long followeeId);
    boolean deleteFollow(Long followerId, Long followeeId);
    void adjustFollowCounts(Long followerId, Long followeeId, int delta);
    List<Long> findFolloweeIds(Long followerId);
    List<User> findFollowers(Long userId, int offset, int limit);
    List<User> findFollowees(Long userId, int offset, int limit);
}
