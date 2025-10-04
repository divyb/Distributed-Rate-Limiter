package com.ratelimiter.algorithm;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;
import java.util.List;
import java.time.Instant;

@Component
public class TokenBucketRateLimiter implements RateLimitAlgorithm {

    private final RedisTemplate<String, String> redisTemplate;
    private final RedisScript<Long> tokenBucketScript;

    public TokenBucketRateLimiter(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.tokenBucketScript = RedisScript.of(getLuaScript(), Long.class);
    }

    @Override
    public boolean allowRequest(String key, int limit, int windowSeconds) {
        String tokensKey = "ratelimit:tokens:" + key;
        String lastRefillKey = "ratelimit:lastrefill:" + key;

        long now = Instant.now().getEpochSecond();
        double refillRate = (double) limit / windowSeconds;

        Long result = redisTemplate.execute(
                tokenBucketScript,
                List.of(tokensKey, lastRefillKey),
                String.valueOf(limit),      // bucket capacity
                String.valueOf(refillRate),  // tokens per second
                String.valueOf(now),
                String.valueOf(windowSeconds * 2)  // TTL
        );

        return result != null && result == 1;
    }

    @Override
    public int getCurrentUsage(String key, int windowSeconds) {
        String tokensKey = "ratelimit:tokens:" + key;
        String tokens = redisTemplate.opsForValue().get(tokensKey);

        if (tokens == null) {
            return 0;
        }

        int availableTokens = (int) Double.parseDouble(tokens);
        return Math.max(0, windowSeconds - availableTokens);
    }

    @Override
    public String getAlgorithmName() {
        return "TOKEN_BUCKET";
    }

    private String getLuaScript() {
        return """
            local tokens_key = KEYS[1]
            local last_refill_key = KEYS[2]
            local capacity = tonumber(ARGV[1])
            local refill_rate = tonumber(ARGV[2])
            local now = tonumber(ARGV[3])
            local ttl = tonumber(ARGV[4])
            
            -- Get current tokens and last refill time
            local tokens = tonumber(redis.call('GET', tokens_key) or capacity)
            local last_refill = tonumber(redis.call('GET', last_refill_key) or now)
            
            -- Calculate tokens to add
            local time_passed = now - last_refill
            local tokens_to_add = time_passed * refill_rate
            tokens = math.min(capacity, tokens + tokens_to_add)
            
            -- Try to consume 1 token
            if tokens >= 1 then
                tokens = tokens - 1
                redis.call('SETEX', tokens_key, ttl, tostring(tokens))
                redis.call('SETEX', last_refill_key, ttl, tostring(now))
                return 1  -- allowed
            else
                redis.call('SETEX', tokens_key, ttl, tostring(tokens))
                redis.call('SETEX', last_refill_key, ttl, tostring(now))
                return 0  -- rate limited
            end
            """;
    }
}
