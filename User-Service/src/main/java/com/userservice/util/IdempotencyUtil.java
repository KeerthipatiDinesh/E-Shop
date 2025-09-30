package com.userservice.util;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class IdempotencyUtil {

    private final RedisTemplate<String, Object> redisTemplate;

    public IdempotencyUtil(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public boolean claimKey(String key, long ttlSeconds) {
        Boolean success = redisTemplate.opsForValue().setIfAbsent(key, "1", Duration.ofSeconds(ttlSeconds));
        return Boolean.TRUE.equals(success);
    }

    public void releaseKey(String key) {
        redisTemplate.delete(key);
    }
}
