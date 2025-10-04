package com.ratelimiter.algorithm;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class SlidingWindowRateLimiterTest {

    @Autowired
    private SlidingWindowRateLimiter rateLimiter;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @BeforeEach
    void setUp() {
        // Clean up Redis
        redisTemplate.getConnectionFactory().getConnection().flushAll();
    }

    @Test
    void testBasicRateLimiting() {
        String key = "test_user_1";
        int limit = 5;
        int window = 60;

        // First 5 requests should pass
        for (int i = 0; i < limit; i++) {
            assertTrue(rateLimiter.allowRequest(key, limit, window),
                    "Request " + (i + 1) + " should be allowed");
        }

        // 6th request should be blocked
        assertFalse(rateLimiter.allowRequest(key, limit, window),
                "Request exceeding limit should be blocked");
    }

    @Test
    void testWindowSliding() throws InterruptedException {
        String key = "test_user_2";
        int limit = 3;
        int window = 2;  // 2 seconds

        // Use up limit
        for (int i = 0; i < limit; i++) {
            assertTrue(rateLimiter.allowRequest(key, limit, window));
        }

        // Should be blocked
        assertFalse(rateLimiter.allowRequest(key, limit, window));

        // Wait for window to pass
        Thread.sleep(2100);

        // Should be allowed again
        assertTrue(rateLimiter.allowRequest(key, limit, window),
                "Request should be allowed after window expires");
    }

    @Test
    void testCurrentUsage() {
        String key = "test_user_3";
        int limit = 10;
        int window = 60;

        // Make 7 requests
        for (int i = 0; i < 7; i++) {
            rateLimiter.allowRequest(key, limit, window);
        }

        int usage = rateLimiter.getCurrentUsage(key, window);
        assertEquals(7, usage, "Usage should be 7");
    }
}