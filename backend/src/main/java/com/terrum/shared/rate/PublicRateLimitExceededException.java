package com.terrum.shared.rate;

import java.time.Duration;

public class PublicRateLimitExceededException extends RuntimeException {

    private final Duration retryAfter;

    public PublicRateLimitExceededException(Duration retryAfter) {
        super("Rate limit publico excedido");
        this.retryAfter = retryAfter;
    }

    public Duration getRetryAfter() {
        return retryAfter;
    }
}
