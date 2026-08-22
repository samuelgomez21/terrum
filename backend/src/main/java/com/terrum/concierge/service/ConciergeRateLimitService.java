package com.terrum.concierge.service;

import com.terrum.shared.rate.PublicRateLimitExceededException;
import com.terrum.shared.rate.PublicRateLimiter;
import com.terrum.shared.rate.RateLimitDecision;
import com.terrum.shared.rate.RateLimitPolicy;
import com.terrum.shared.rate.PublicRateLimitPolicies;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class ConciergeRateLimitService {

    private static final RateLimitPolicy IP_WINDOW_POLICY = PublicRateLimitPolicies.CONCIERGE_IP_WINDOW;
    private static final RateLimitPolicy IP_DAILY_POLICY = PublicRateLimitPolicies.CONCIERGE_IP_DAILY;
    private static final RateLimitPolicy SESSION_POLICY = PublicRateLimitPolicies.CONCIERGE_SESSION;

    private final PublicRateLimiter rateLimiter;

    public ConciergeRateLimitService(PublicRateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    public void consume(String clientIp, String sessionId) {
        String normalizedIp = normalize(clientIp);
        consumeOrThrow("concierge:ip:window:" + normalizedIp, IP_WINDOW_POLICY);
        consumeOrThrow("concierge:ip:daily:" + normalizedIp, IP_DAILY_POLICY);
        if (sessionId != null && !sessionId.isBlank()) {
            consumeOrThrow("concierge:session:" + normalize(sessionId), SESSION_POLICY);
        }
    }

    private void consumeOrThrow(String key, RateLimitPolicy policy) {
        RateLimitDecision decision = rateLimiter.consume(key, policy);
        if (!decision.allowed()) {
            throw new PublicRateLimitExceededException(decision.retryAfter());
        }
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "unknown" : value.trim().toLowerCase(Locale.ROOT);
    }
}
