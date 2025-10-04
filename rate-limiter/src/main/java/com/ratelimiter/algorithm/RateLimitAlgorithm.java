package com.ratelimiter.algorithm;

public interface RateLimitAlgorithm {
    /**
     * Check if request is allowed
     * @param key Unique identifier (user_id, IP, API key)
     * @param limit Maximum requests allowed
     * @param windowSeconds Time window in seconds
     * @return true if allowed, false if rate limited
     */
    boolean allowRequest(String key, int limit, int windowSeconds);

    /**
     * Get current usage for a key
     */
    int getCurrentUsage(String key, int windowSeconds);

    /**
     * Get algorithm name
     */
    String getAlgorithmName();
}