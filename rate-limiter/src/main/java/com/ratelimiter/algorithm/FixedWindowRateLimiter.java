package com.ratelimiter.algorithm;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

@Component
public class FixedWindowRateLimiter implements RateLimitAlgorithm {

    private final RedisTemplate<String, String> redisTemplate;

    public FixedWindowRateLimiter(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean allowRequest(String key, int limit, int windowSeconds) {
        long windowStart = Instant.now().getEpochSecond() / windowSeconds;
        String redisKey = "ratelimit:fixed:" + key + ":" + windowStart;

        // Increment counter
        Long count = redisTemplate.opsForValue().increment(redisKey);

        if (count == null) {
            return false;
        }

        // Set expiry on first request
        if (count == 1) {
            redisTemplate.expire(redisKey, windowSeconds, TimeUnit.SECONDS);
        }

        return count <= limit;
    }

    @Override
    public int getCurrentUsage(String key, int windowSeconds) {
        long windowStart = Instant.now().getEpochSecond() / windowSeconds;
        String redisKey = "ratelimit:fixed:" + key + ":" + windowStart;

        String count = redisTemplate.opsForValue().get(redisKey);
        return count != null ? Integer.parseInt(count) : 0;
    }

    @Override
    public String getAlgorithmName() {
        return "FIXED_WINDOW";
    }
}