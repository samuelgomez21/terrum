package com.terrum.shared.rate;

import java.time.Duration;

public record RateLimitPolicy(int maxAttempts, Duration window, int maxBuckets) {

    public RateLimitPolicy {
        if (maxAttempts < 1 || window == null || window.isZero() || window.isNegative() || maxBuckets < 1) {
            throw new IllegalArgumentException("Politica de rate limit invalida");
        }
    }
}
