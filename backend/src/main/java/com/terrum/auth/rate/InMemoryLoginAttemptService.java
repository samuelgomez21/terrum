package com.terrum.auth.rate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class InMemoryLoginAttemptService implements LoginAttemptService {

    private static final Logger log = LoggerFactory.getLogger(InMemoryLoginAttemptService.class);

    private static final int DEFAULT_MAX_FAILED_ATTEMPTS_BY_EMAIL = 5;
    private static final int DEFAULT_MAX_LOGIN_ATTEMPTS_BY_IP = 20;
    private static final int DEFAULT_MAX_EMAIL_BUCKETS = 10_000;
    private static final int DEFAULT_MAX_IP_BUCKETS = 10_000;
    private static final Duration DEFAULT_WINDOW = Duration.ofMinutes(15);

    private final Clock clock;
    private final int maxFailedAttemptsByEmail;
    private final int maxLoginAttemptsByIp;
    private final int maxEmailBuckets;
    private final int maxIpBuckets;
    private final Duration window;
    private final Map<String, Bucket> emailFailures = new ConcurrentHashMap<>();
    private final Map<String, Bucket> ipAttempts = new ConcurrentHashMap<>();
    private final Object emailCapacityLock = new Object();
    private final Object ipCapacityLock = new Object();

    @Autowired
    public InMemoryLoginAttemptService(Clock clock) {
        this(
                clock,
                DEFAULT_MAX_FAILED_ATTEMPTS_BY_EMAIL,
                DEFAULT_MAX_LOGIN_ATTEMPTS_BY_IP,
                DEFAULT_MAX_EMAIL_BUCKETS,
                DEFAULT_MAX_IP_BUCKETS,
                DEFAULT_WINDOW
        );
    }

    InMemoryLoginAttemptService(
            Clock clock,
            int maxFailedAttemptsByEmail,
            int maxLoginAttemptsByIp,
            int maxEmailBuckets,
            int maxIpBuckets,
            Duration window) {
        this.clock = clock;
        this.maxFailedAttemptsByEmail = maxFailedAttemptsByEmail;
        this.maxLoginAttemptsByIp = maxLoginAttemptsByIp;
        this.maxEmailBuckets = maxEmailBuckets;
        this.maxIpBuckets = maxIpBuckets;
        this.window = window;
    }

    @Override
    public LoginAttemptDecision consumeAttempt(String email, String clientIp) {
        Instant now = clock.instant();
        cleanupIfNeeded(now);

        String emailKey = normalizeEmail(email);
        String ipKey = normalizeIp(clientIp);

        BucketDecision ipDecision = consumeBucket(
                ipAttempts,
                ipCapacityLock,
                ipKey,
                maxLoginAttemptsByIp,
                maxIpBuckets,
                now
        );
        if (!ipDecision.decision().allowed()) {
            logBlocked(ipDecision, emailKey);
            return ipDecision.decision();
        }

        BucketDecision emailDecision = consumeBucket(
                emailFailures,
                emailCapacityLock,
                emailKey,
                maxFailedAttemptsByEmail,
                maxEmailBuckets,
                now
        );
        if (!emailDecision.decision().allowed()) {
            logBlocked(emailDecision, emailKey);
            return emailDecision.decision();
        }

        return LoginAttemptDecision.allow();
    }

    @Override
    public void recordSuccess(String email, String clientIp) {
        emailFailures.remove(normalizeEmail(email));
    }

    private BucketDecision consumeBucket(
            Map<String, Bucket> buckets,
            Object capacityLock,
            String key,
            int maxAttempts,
            int maxBuckets,
            Instant now) {
        Bucket current = buckets.get(key);
        if (current == null) {
            synchronized (capacityLock) {
                cleanup(now, buckets);
                if (!buckets.containsKey(key) && buckets.size() >= maxBuckets) {
                    return new BucketDecision(LoginAttemptDecision.block(window), true);
                }
                return computeAttempt(buckets, key, maxAttempts, now);
            }
        }

        return computeAttempt(buckets, key, maxAttempts, now);
    }

    private BucketDecision computeAttempt(Map<String, Bucket> buckets, String key, int maxAttempts, Instant now) {
        AtomicReference<LoginAttemptDecision> decision = new AtomicReference<>(LoginAttemptDecision.allow());
        AtomicReference<Boolean> shouldLog = new AtomicReference<>(false);

        buckets.compute(key, (ignored, existing) -> {
            if (existing == null || existing.isExpired(now)) {
                return new Bucket(1, now.plus(window), false);
            }

            if (existing.count() >= maxAttempts) {
                decision.set(LoginAttemptDecision.block(retryAfter(existing, now)));
                shouldLog.set(!existing.rateLimitLogged());
                return existing.markLogged();
            }

            return existing.increment();
        });

        return new BucketDecision(decision.get(), shouldLog.get());
    }

    private void cleanupIfNeeded(Instant now) {
        if (emailFailures.size() > maxEmailBuckets / 2) {
            cleanup(now, emailFailures);
        }
        if (ipAttempts.size() > maxIpBuckets / 2) {
            cleanup(now, ipAttempts);
        }
    }

    private void cleanup(Instant now, Map<String, Bucket> buckets) {
        Iterator<Map.Entry<String, Bucket>> iterator = buckets.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Bucket> entry = iterator.next();
            if (entry.getValue().isExpired(now)) {
                iterator.remove();
            }
        }
    }

    private void logBlocked(BucketDecision bucketDecision, String emailKey) {
        if (bucketDecision.shouldLog()) {
            log.warn("Login rate limit activo para email={}", maskEmail(emailKey));
        }
    }

    private Duration retryAfter(Bucket bucket, Instant now) {
        Duration retryAfter = Duration.between(now, bucket.expiresAt());
        if (retryAfter.isNegative() || retryAfter.isZero()) {
            return Duration.ofSeconds(1);
        }
        return retryAfter;
    }

    private String normalizeEmail(String email) {
        return email == null || email.isBlank() ? "unknown" : email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeIp(String clientIp) {
        return clientIp == null || clientIp.isBlank() ? "unknown" : clientIp.trim().toLowerCase(Locale.ROOT);
    }

    private String maskEmail(String email) {
        int atIndex = email.indexOf('@');
        if (atIndex <= 1) {
            return "***";
        }
        return email.charAt(0) + "***" + email.substring(atIndex);
    }

    private record BucketDecision(LoginAttemptDecision decision, boolean shouldLog) {
    }

    private record Bucket(int count, Instant expiresAt, boolean rateLimitLogged) {

        private boolean isExpired(Instant now) {
            return !expiresAt.isAfter(now);
        }

        private Bucket increment() {
            return new Bucket(count + 1, expiresAt, rateLimitLogged);
        }

        private Bucket markLogged() {
            if (rateLimitLogged) {
                return this;
            }
            return new Bucket(count, expiresAt, true);
        }
    }
}
