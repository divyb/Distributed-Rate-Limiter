package com.ratelimiter.service;

import com.ratelimiter.algorithm.*;
import com.ratelimiter.model.RateLimitResult;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import java.time.Instant;
import java.util.Map;

@Service
public class RateLimiterService {

    private final Map<String, RateLimitAlgorithm> algorithms;

    @Autowired
    public RateLimiterService(
            SlidingWindowRateLimiter slidingWindow,
            TokenBucketRateLimiter tokenBucket,
            FixedWindowRateLimiter fixedWindow) {

        this.algorithms = Map.of(
                "sliding_window", slidingWindow,
                "token_bucket", tokenBucket,
                "fixed_window", fixedWindow
        );
    }

    @CircuitBreaker(name = "rateLimiter", fallbackMethod = "rateLimitFallback")
    public RateLimitResult checkRateLimit(
            String key,
            int limit,
            int windowSeconds,
            String algorithmName) {

        RateLimitAlgorithm algorithm = algorithms.getOrDefault(
                algorithmName.toLowerCase(),
                algorithms.get("sliding_window")
        );

        boolean allowed = algorithm.allowRequest(key, limit, windowSeconds);
        int currentUsage = algorithm.getCurrentUsage(key, windowSeconds);
        int remaining = Math.max(0, limit - currentUsage);

        long resetTime = Instant.now().getEpochSecond() + windowSeconds;

        return new RateLimitResult(
                allowed,
                limit,
                remaining,
                resetTime,
                algorithm.getAlgorithmName()
        );
    }

    /**
     * Fallback when Redis is down - allow all requests (fail open)
     * In production, you might want to fail closed or use local rate limiting
     */
    public RateLimitResult rateLimitFallback(
            String key,
            int limit,
            int windowSeconds,
            String algorithmName,
            Exception ex) {

        // Log error
        System.err.println("Rate limiter fallback triggered: " + ex.getMessage());

        // Fail open - allow request but indicate degraded state
        return new RateLimitResult(
                true,  // allow
                limit,
                -1,  // unknown remaining
                Instant.now().getEpochSecond() + windowSeconds,
                "FALLBACK"
        );
    }
}