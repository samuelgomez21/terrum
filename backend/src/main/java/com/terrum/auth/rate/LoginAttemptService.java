package com.terrum.auth.rate;

import java.time.Duration;

public interface LoginAttemptService {

    LoginAttemptDecision consumeAttempt(String email, String clientIp);

    void recordSuccess(String email, String clientIp);

    record LoginAttemptDecision(boolean allowed, Duration retryAfter) {

        public static LoginAttemptDecision allow() {
            return new LoginAttemptDecision(true, Duration.ZERO);
        }

        public static LoginAttemptDecision block(Duration retryAfter) {
            Duration safeRetryAfter = retryAfter == null || retryAfter.isNegative() || retryAfter.isZero()
                    ? Duration.ofSeconds(1)
                    : retryAfter;
            return new LoginAttemptDecision(false, safeRetryAfter);
        }
    }
}
