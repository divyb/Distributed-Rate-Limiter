package com.ratelimiter.model;

import lombok.Data;
import lombok.AllArgsConstructor;

@Data
@AllArgsConstructor
public class RateLimitResult {
    private boolean allowed;
    private int limit;
    private int remaining;
    private long resetTimeSeconds;
    private String algorithm;
}