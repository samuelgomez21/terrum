package com.terrum.shared.rate;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class InMemoryPublicRateLimiterTest {

    @Test
    void shouldBlockWhenLimitIsConsumedAndRecoverAfterWindow() {
        MutableClock clock = new MutableClock(Instant.parse("2026-08-21T00:00:00Z"));
        InMemoryPublicRateLimiter limiter = new InMemoryPublicRateLimiter(clock);
        RateLimitPolicy policy = new RateLimitPolicy(2, Duration.ofMinutes(1), 100);

        assertThat(limiter.consume("lead:ip:1", policy).allowed()).isTrue();
        assertThat(limiter.consume("lead:ip:1", policy).allowed()).isTrue();
        RateLimitDecision blocked = limiter.consume("lead:ip:1", policy);
        assertThat(blocked.allowed()).isFalse();
        assertThat(blocked.retryAfter()).isGreaterThanOrEqualTo(Duration.ofSeconds(1));

        clock.advance(Duration.ofMinutes(1));

        assertThat(limiter.consume("lead:ip:1", policy).allowed()).isTrue();
    }

    @Test
    void shouldFailClosedWhenCapacityIsReached() {
        MutableClock clock = new MutableClock(Instant.parse("2026-08-21T00:00:00Z"));
        InMemoryPublicRateLimiter limiter = new InMemoryPublicRateLimiter(clock);
        RateLimitPolicy policy = new RateLimitPolicy(10, Duration.ofMinutes(5), 1);

        assertThat(limiter.consume("first", policy).allowed()).isTrue();
        RateLimitDecision blocked = limiter.consume("second", policy);

        assertThat(blocked.allowed()).isFalse();
        assertThat(blocked.retryAfter()).isEqualTo(Duration.ofMinutes(5));
    }

    @Test
    void shouldRespectSameKeyLimitUnderConcurrency() throws Exception {
        InMemoryPublicRateLimiter limiter = new InMemoryPublicRateLimiter(new MutableClock(Instant.parse("2026-08-21T00:00:00Z")));
        RateLimitPolicy policy = new RateLimitPolicy(5, Duration.ofMinutes(1), 100);

        int allowed = runConcurrent(50, index -> limiter.consume("same-key", policy).allowed());

        assertThat(allowed).isEqualTo(5);
        assertThat(bucketSize(limiter)).isEqualTo(1);
    }

    @Test
    void shouldRespectLargerSameKeyLimitUnderConcurrency() throws Exception {
        InMemoryPublicRateLimiter limiter = new InMemoryPublicRateLimiter(new MutableClock(Instant.parse("2026-08-21T00:00:00Z")));
        RateLimitPolicy policy = new RateLimitPolicy(30, Duration.ofMinutes(10), 100);

        int allowed = runConcurrent(80, index -> limiter.consume("same-key-large", policy).allowed());

        assertThat(allowed).isEqualTo(30);
        assertThat(bucketSize(limiter)).isEqualTo(1);
    }

    @Test
    void shouldFailClosedAndRespectCapacityForNewKeysUnderConcurrency() throws Exception {
        InMemoryPublicRateLimiter limiter = new InMemoryPublicRateLimiter(new MutableClock(Instant.parse("2026-08-21T00:00:00Z")));
        RateLimitPolicy policy = new RateLimitPolicy(10, Duration.ofMinutes(5), 5);

        int allowed = runConcurrent(40, index -> limiter.consume("new-key-" + index, policy).allowed());

        assertThat(allowed).isEqualTo(5);
        assertThat(bucketSize(limiter)).isLessThanOrEqualTo(5);
    }

    @Test
    void shouldReuseCapacityAfterExpiredBucketsCleanup() {
        MutableClock clock = new MutableClock(Instant.parse("2026-08-21T00:00:00Z"));
        InMemoryPublicRateLimiter limiter = new InMemoryPublicRateLimiter(clock);
        RateLimitPolicy policy = new RateLimitPolicy(10, Duration.ofMinutes(5), 2);

        assertThat(limiter.consume("one", policy).allowed()).isTrue();
        assertThat(limiter.consume("two", policy).allowed()).isTrue();
        assertThat(limiter.consume("three", policy).allowed()).isFalse();

        clock.advance(Duration.ofMinutes(5));

        assertThat(limiter.consume("three", policy).allowed()).isTrue();
    }

    private int runConcurrent(int tasks, ThrowingIntFunction<Boolean> operation) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(tasks);
        CountDownLatch ready = new CountDownLatch(tasks);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger index = new AtomicInteger();
        List<Future<Boolean>> futures = new ArrayList<>();

        for (int i = 0; i < tasks; i++) {
            Callable<Boolean> callable = () -> {
                int current = index.getAndIncrement();
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                return operation.apply(current);
            };
            futures.add(executor.submit(callable));
        }

        assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
        start.countDown();

        int allowed = 0;
        for (Future<Boolean> future : futures) {
            if (future.get(5, TimeUnit.SECONDS)) {
                allowed++;
            }
        }
        executor.shutdownNow();
        return allowed;
    }

    @SuppressWarnings("unchecked")
    private int bucketSize(InMemoryPublicRateLimiter limiter) throws Exception {
        Field field = InMemoryPublicRateLimiter.class.getDeclaredField("buckets");
        field.setAccessible(true);
        return ((Map<String, ?>) field.get(limiter)).size();
    }

    @FunctionalInterface
    private interface ThrowingIntFunction<T> {
        T apply(int index) throws Exception;
    }

    private static class MutableClock extends Clock {
        private Instant instant;

        MutableClock(Instant instant) {
            this.instant = instant;
        }

        void advance(Duration duration) {
            instant = instant.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
