package com.rednote.domain.port;

import com.rednote.domain.notification.NotificationRepository.DomainEvent;

import java.io.InputStream;
import java.util.List;
import java.util.Optional;

/**
 * 基础设施端口集合（依赖倒置 DIP：定义在 domain 层，由 infrastructure 实现）
 */
public interface InfrastructurePorts {

    interface CachePort {
        Optional<String> get(String key);
        void set(String key, String value, long ttlSeconds);
        void setWithJitter(String key, String value, long baseTtlSeconds, long jitterSeconds);
        void delete(String key);
        void deleteByPrefix(String prefix);
        boolean tryLock(String lockKey, long ttlMillis);
        void unlock(String lockKey);
        long increment(String key, long delta, long ttlSeconds);
        void zAdd(String key, String member, double score);
        List<String> zRevRange(String key, long start, long end);
        void zIncrementScore(String key, String member, double delta);
        void zRemove(String key, String member);
    }

    interface EventPublisherPort {
        void publish(DomainEvent event);
    }

    interface MediaStoragePort {
        String upload(String objectName, InputStream inputStream, long size, String contentType);
    }

    interface PasswordHasherPort {
        String hash(String rawPassword);
        boolean matches(String rawPassword, String encodedPassword);
    }

    interface TokenProviderPort {
        record TokenPair(String accessToken, String refreshToken, long expiresInSeconds) {}
        record TokenClaims(Long userId, String username, String role) {}

        TokenPair issueTokens(Long userId, String username, String role);
        Optional<TokenClaims> parseAccessToken(String token);
        Optional<TokenClaims> parseRefreshToken(String token);
    }
}
