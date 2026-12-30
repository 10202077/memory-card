package com.thy.memorycard.common;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * JWT 登出黑名单：存 Redis，key 带 TTL，到期自动删除（无需定时清理）。
 */
@Component
public class TokenBlacklist {

    private static final String PREFIX = "jwt:blacklist:";

    private final StringRedisTemplate redisTemplate;

    public TokenBlacklist(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 拉黑一个 token：写入 Redis 并设置剩余存活秒数作为 TTL。
     * ttlSeconds <= 0 表示 token 本来就已经过期，不用写。
     */
    public void add(String token, long ttlSeconds) {
        if (ttlSeconds <= 0) {
            return;
        }
        redisTemplate.opsForValue().set(PREFIX + token, "1", ttlSeconds, TimeUnit.SECONDS);
    }

    /** 这个 token 是否已被拉黑（key 不存在或已过期都返回 false）。 */
    public boolean contains(String token) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(PREFIX + token));
    }
}
