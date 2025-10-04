package com.ratelimiter.controller;

import com.ratelimiter.model.RateLimitResult;
import com.ratelimiter.service.RateLimiterService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/ratelimit")
public class RateLimitController {

    @Autowired
    private RateLimiterService rateLimiterService;

    @PostMapping("/check")
    public ResponseEntity<RateLimitResult> checkRateLimit(
            @RequestParam String key,
            @RequestParam(defaultValue = "100") int limit,
            @RequestParam(defaultValue = "60") int windowSeconds,
            @RequestParam(defaultValue = "sliding_window") String algorithm) {

        RateLimitResult result = rateLimiterService.checkRateLimit(
                key, limit, windowSeconds, algorithm
        );

        // Set rate limit headers (standard HTTP headers)
        HttpStatus status = result.isAllowed() ? HttpStatus.OK : HttpStatus.TOO_MANY_REQUESTS;

        return ResponseEntity.status(status)
                .header("X-RateLimit-Limit", String.valueOf(result.getLimit()))
                .header("X-RateLimit-Remaining", String.valueOf(result.getRemaining()))
                .header("X-RateLimit-Reset", String.valueOf(result.getResetTimeSeconds()))
                .header("X-RateLimit-Algorithm", result.getAlgorithm())
                .body(result);
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP"));
    }
}