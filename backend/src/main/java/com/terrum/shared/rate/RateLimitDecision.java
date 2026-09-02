package com.terrum.shared.rate;

import java.time.Duration;

public record RateLimitDecision(boolean allowed, Duration retryAfter) {

    public static RateLimitDecision allow() {
        return new RateLimitDecision(true, Duration.ZERO);
    }

    public static RateLimitDecision block(Duration retryAfter) {
        return new RateLimitDecision(false, retryAfter);
    }
}
