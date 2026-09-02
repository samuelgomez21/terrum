package com.terrum.auth.rate;

import java.time.Duration;

public class LoginRateLimitExceededException extends RuntimeException {

    private final Duration retryAfter;

    public LoginRateLimitExceededException(Duration retryAfter) {
        super("Demasiados intentos de login");
        this.retryAfter = retryAfter;
    }

    public Duration getRetryAfter() {
        return retryAfter;
    }
}
