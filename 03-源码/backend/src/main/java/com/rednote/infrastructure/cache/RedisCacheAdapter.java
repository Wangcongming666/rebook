package com.rednote.infrastructure.cache;

import com.rednote.domain.port.InfrastructurePorts.CachePort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Redis 缓存适配器：支持随机 TTL 防雪崩、分布式互斥锁防击穿及异常降级
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisCacheAdapter implements CachePort {

    private final StringRedisTemplate redisTemplate;

    @Override
    public Optional<String> get(String key) {
        try {
            return Optional.ofNullable(redisTemplate.opsForValue().get(key));
        } catch (Exception e) {
            log.warn("Redis 读取降级 key={} err={}", key, e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public void set(String key, String value, long ttlSeconds) {
        try {
            redisTemplate.opsForValue().set(key, value, Duration.ofSeconds(Math.max(ttlSeconds, 1)));
        } catch (Exception e) {
            log.warn("Redis 写入降级 key={} err={}", key, e.getMessage());
        }
    }

    @Override
    public void setWithJitter(String key, String value, long baseTtlSeconds, long jitterSeconds) {
        long extra = jitterSeconds > 0 ? ThreadLocalRandom.current().nextLong(jitterSeconds + 1) : 0;
        set(key, value, baseTtlSeconds + extra);
    }

    @Override
    public void delete(String key) {
        try {
            redisTemplate.delete(key);
        } catch (Exception e) {
            log.warn("Redis 删除降级 key={} err={}", key, e.getMessage());
        }
    }

    @Override
    public void deleteByPrefix(String prefix) {
        try {
            Set<String> keys = redisTemplate.keys(prefix + "*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (Exception e) {
            log.warn("Redis 前缀清理降级 prefix={} err={}", prefix, e.getMessage());
        }
    }

    @Override
    public boolean tryLock(String lockKey, long ttlMillis) {
        try {
            Boolean ok = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", Duration.ofMillis(ttlMillis));
            return Boolean.TRUE.equals(ok);
        } catch (Exception e) {
            log.warn("Redis 加锁降级 lockKey={} err={}", lockKey, e.getMessage());
            return true;
        }
    }

    @Override
    public void unlock(String lockKey) {
        delete(lockKey);
    }

    @Override
    public long increment(String key, long delta, long ttlSeconds) {
        try {
            Long val = redisTemplate.opsForValue().increment(key, delta);
            if (ttlSeconds > 0) {
                redisTemplate.expire(key, Duration.ofSeconds(ttlSeconds));
            }
            return val != null ? val : 0L;
        } catch (Exception e) {
            log.warn("Redis 计数降级 key={} err={}", key, e.getMessage());
            return 0L;
        }
    }

    @Override
    public void zAdd(String key, String member, double score) {
        try {
            redisTemplate.opsForZSet().add(key, member, score);
        } catch (Exception e) {
            log.warn("Redis ZSet 写入降级 key={} member={} err={}", key, member, e.getMessage());
        }
    }

    @Override
    public List<String> zRevRange(String key, long start, long end) {
        try {
            Set<String> set = redisTemplate.opsForZSet().reverseRange(key, start, end);
            if (set == null || set.isEmpty()) {
                return Collections.emptyList();
            }
            return new ArrayList<>(set);
        } catch (Exception e) {
            log.warn("Redis ZSet 读取降级 key={} err={}", key, e.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public void zIncrementScore(String key, String member, double delta) {
        try {
            redisTemplate.opsForZSet().incrementScore(key, member, delta);
        } catch (Exception e) {
            log.warn("Redis ZSet 加分降级 key={} member={} err={}", key, member, e.getMessage());
        }
    }

    @Override
    public void zRemove(String key, String member) {
        try {
            redisTemplate.opsForZSet().remove(key, member);
        } catch (Exception e) {
            log.warn("Redis ZSet 删除降级 key={} member={} err={}", key, member, e.getMessage());
        }
    }
}
