package com.terrum.shared.rate;

public interface PublicRateLimiter {

    RateLimitDecision consume(String bucketKey, RateLimitPolicy policy);
}
