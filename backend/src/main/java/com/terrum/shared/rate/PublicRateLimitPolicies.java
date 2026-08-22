package com.terrum.shared.rate;

import java.time.Duration;

public final class PublicRateLimitPolicies {

    public static final RateLimitPolicy LEAD_IP_SHORT = new RateLimitPolicy(5, Duration.ofMinutes(10), 20_000);
    public static final RateLimitPolicy LEAD_IP_DAILY = new RateLimitPolicy(20, Duration.ofDays(1), 20_000);
    public static final RateLimitPolicy LEAD_CONTACT_DAILY = new RateLimitPolicy(3, Duration.ofDays(1), 50_000);

    public static final RateLimitPolicy CONCIERGE_IP_WINDOW = new RateLimitPolicy(30, Duration.ofMinutes(10), 20_000);
    public static final RateLimitPolicy CONCIERGE_IP_DAILY = new RateLimitPolicy(150, Duration.ofDays(1), 20_000);
    public static final RateLimitPolicy CONCIERGE_SESSION = new RateLimitPolicy(10, Duration.ofMinutes(1), 50_000);

    private PublicRateLimitPolicies() {
    }
}
