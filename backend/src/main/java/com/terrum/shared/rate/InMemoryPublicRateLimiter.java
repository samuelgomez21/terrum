package com.terrum.shared.rate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.stereotype.Service;

@Service
public class InMemoryPublicRateLimiter implements PublicRateLimiter {

    private final Clock clock;
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final Object capacityLock = new Object();

    public InMemoryPublicRateLimiter(Clock clock) {
        this.clock = clock;
    }

    @Override
    public RateLimitDecision consume(String bucketKey, RateLimitPolicy policy) {
        Instant now = clock.instant();
        String key = normalize(bucketKey);
        Bucket existing = buckets.get(key);

        if (existing == null || existing.isExpired(now)) {
            return consumeNewOrExpiredBucket(key, policy, now);
        }

        RateLimitDecision decision = consumeExistingBucket(key, policy, now);
        cleanupIfNeeded(policy, now);
        return decision;
    }

    private RateLimitDecision consumeNewOrExpiredBucket(String key, RateLimitPolicy policy, Instant now) {
        synchronized (capacityLock) {
            cleanup(now);
            Bucket existing = buckets.get(key);
            if (existing == null || existing.isExpired(now)) {
                if (existing == null && buckets.size() >= policy.maxBuckets()) {
                    return RateLimitDecision.block(policy.window());
                }
                buckets.put(key, new Bucket(1, now.plus(policy.window())));
                return RateLimitDecision.allow();
            }
        }

        RateLimitDecision decision = consumeExistingBucket(key, policy, now);
        cleanupIfNeeded(policy, now);
        return decision;
    }

    private RateLimitDecision consumeExistingBucket(String key, RateLimitPolicy policy, Instant now) {
        AtomicReference<RateLimitDecision> decision = new AtomicReference<>(RateLimitDecision.allow());
        buckets.compute(key, (ignored, existing) -> {
            if (existing == null || existing.isExpired(now)) {
                return new Bucket(1, now.plus(policy.window()));
            }
            if (existing.count() >= policy.maxAttempts()) {
                decision.set(RateLimitDecision.block(retryAfter(existing, now)));
                return existing;
            }
            return existing.increment();
        });
        return decision.get();
    }

    private void cleanupIfNeeded(RateLimitPolicy policy, Instant now) {
        if (buckets.size() > policy.maxBuckets() / 2) {
            cleanup(now);
        }
    }

    private void cleanup(Instant now) {
        Iterator<Map.Entry<String, Bucket>> iterator = buckets.entrySet().iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getValue().isExpired(now)) {
                iterator.remove();
            }
        }
    }

    private Duration retryAfter(Bucket bucket, Instant now) {
        Duration retryAfter = Duration.between(now, bucket.expiresAt());
        return retryAfter.isNegative() || retryAfter.isZero() ? Duration.ofSeconds(1) : retryAfter;
    }

    private String normalize(String key) {
        return key == null || key.isBlank() ? "unknown" : key.trim().toLowerCase();
    }

    private record Bucket(int count, Instant expiresAt) {
        private boolean isExpired(Instant now) {
            return !expiresAt.isAfter(now);
        }

        private Bucket increment() {
            return new Bucket(count + 1, expiresAt);
        }
    }
}
