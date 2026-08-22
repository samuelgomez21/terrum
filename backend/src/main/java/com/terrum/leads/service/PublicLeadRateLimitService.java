package com.terrum.leads.service;

import com.terrum.leads.dto.CreateLeadRequest;
import com.terrum.shared.rate.PublicRateLimitExceededException;
import com.terrum.shared.rate.PublicRateLimiter;
import com.terrum.shared.rate.RateLimitDecision;
import com.terrum.shared.rate.RateLimitPolicy;
import com.terrum.shared.rate.PublicRateLimitPolicies;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class PublicLeadRateLimitService {

    private static final RateLimitPolicy IP_SHORT_POLICY = PublicRateLimitPolicies.LEAD_IP_SHORT;
    private static final RateLimitPolicy IP_DAILY_POLICY = PublicRateLimitPolicies.LEAD_IP_DAILY;
    private static final RateLimitPolicy CONTACT_DAILY_POLICY = PublicRateLimitPolicies.LEAD_CONTACT_DAILY;

    private final PublicRateLimiter rateLimiter;

    public PublicLeadRateLimitService(PublicRateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    public void consume(CreateLeadRequest request, String clientIp) {
        String normalizedIp = normalizeIp(clientIp);
        consumeOrThrow("lead:ip:short:" + normalizedIp, IP_SHORT_POLICY);
        consumeOrThrow("lead:ip:daily:" + normalizedIp, IP_DAILY_POLICY);
        consumeContactBuckets(request);
    }

    private void consumeOrThrow(String key, RateLimitPolicy policy) {
        RateLimitDecision decision = rateLimiter.consume(key, policy);
        if (!decision.allowed()) {
            throw new PublicRateLimitExceededException(decision.retryAfter());
        }
    }

    private void consumeContactBuckets(CreateLeadRequest request) {
        String email = normalizeEmail(request.email());
        if (email != null) {
            consumeOrThrow("lead:contact:email:" + email, CONTACT_DAILY_POLICY);
        }

        String phone = normalizePhone(request.phone());
        if (phone != null) {
            consumeOrThrow("lead:contact:phone:" + phone, CONTACT_DAILY_POLICY);
        }
    }

    private String normalizeEmail(String email) {
        return email == null || email.isBlank() ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        String value = phone.trim();
        boolean startsWithPlus = value.startsWith("+");
        String digits = value.replaceAll("\\D", "");
        if (digits.isBlank()) {
            return null;
        }
        if (digits.length() == 10 && digits.startsWith("3")) {
            return "+57" + digits;
        }
        if (digits.length() == 12 && digits.startsWith("57") && digits.charAt(2) == '3') {
            return "+" + digits;
        }
        return startsWithPlus ? "+" + digits : digits;
    }

    private String normalizeIp(String clientIp) {
        return clientIp == null || clientIp.isBlank() ? "unknown" : clientIp.trim().toLowerCase(Locale.ROOT);
    }
}
