package com.ratelimiter.algorithm;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;
import java.util.List;
import java.time.Instant;

@Component
public class SlidingWindowRateLimiter implements RateLimitAlgorithm {

    private final RedisTemplate<String, String> redisTemplate;
    private final RedisScript<Long> slidingWindowScript;

    public SlidingWindowRateLimiter(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.slidingWindowScript = RedisScript.of(getLuaScript(), Long.class);
    }

    @Override
    public boolean allowRequest(String key, int limit, int windowSeconds) {
        String redisKey = "ratelimit:sliding:" + key;
        long now = Instant.now().toEpochMilli();
        long windowStart = now - (windowSeconds * 1000L);

        // Execute Lua script atomically
        Long count = redisTemplate.execute(
                slidingWindowScript,
                List.of(redisKey),
                String.valueOf(now),
                String.valueOf(windowStart),
                String.valueOf(limit),
                String.valueOf(windowSeconds)
        );

        return count != null && count <= limit;
    }

    @Override
    public int getCurrentUsage(String key, int windowSeconds) {
        String redisKey = "ratelimit:sliding:" + key;
        long now = Instant.now().toEpochMilli();
        long windowStart = now - (windowSeconds * 1000L);

        // Count requests in current window
        Long count = redisTemplate.opsForZSet().count(redisKey, windowStart, now);
        return count != null ? count.intValue() : 0;
    }

    @Override
    public String getAlgorithmName() {
        return "SLIDING_WINDOW";
    }

    /**
     * Lua script for atomic sliding window check
     * Uses sorted set with timestamps as scores
     */
    private String getLuaScript() {
        return """
            local key = KEYS[1]
            local now = tonumber(ARGV[1])
            local window_start = tonumber(ARGV[2])
            local limit = tonumber(ARGV[3])
            local window_seconds = tonumber(ARGV[4])
            
            -- Remove old entries
            redis.call('ZREMRANGEBYSCORE', key, 0, window_start)
            
            -- Count current requests
            local current = redis.call('ZCARD', key)
            
            if current < limit then
                -- Add new request with current timestamp as score
                redis.call('ZADD', key, now, now)
                redis.call('EXPIRE', key, window_seconds)
                return current + 1
            else
                return current
            end
            """;
    }
}