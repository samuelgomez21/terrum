package com.terrum.auth.rate;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class InMemoryLoginAttemptServiceTest {

    @Test
    void shouldRespectEmailLimitUnderConcurrency() throws Exception {
        InMemoryLoginAttemptService service = newService(new MutableClock(), 5, 1_000, 1_000, 1_000);

        int allowed = runConcurrent(50, index ->
                service.consumeAttempt("same-email@test.com", "192.0.2." + index).allowed()
        );

        assertThat(allowed).isEqualTo(5);
    }

    @Test
    void shouldRespectIpLimitUnderConcurrency() throws Exception {
        InMemoryLoginAttemptService service = newService(new MutableClock(), 1_000, 20, 1_000, 1_000);

        int allowed = runConcurrent(80, index ->
                service.consumeAttempt("user" + index + "@test.com", "203.0.113.10").allowed()
        );

        assertThat(allowed).isEqualTo(20);
    }

    @Test
    void shouldFailClosedWhenEmailBucketsAreFull() {
        InMemoryLoginAttemptService service = newService(new MutableClock(), 5, 100, 2, 100);

        assertThat(service.consumeAttempt("one@test.com", "10.0.0.1").allowed()).isTrue();
        assertThat(service.consumeAttempt("two@test.com", "10.0.0.2").allowed()).isTrue();

        LoginAttemptService.LoginAttemptDecision decision = service.consumeAttempt("three@test.com", "10.0.0.3");

        assertThat(decision.allowed()).isFalse();
        assertThat(decision.retryAfter()).isGreaterThanOrEqualTo(Duration.ofSeconds(1));
    }

    @Test
    void shouldFailClosedWhenIpBucketsAreFull() {
        InMemoryLoginAttemptService service = newService(new MutableClock(), 100, 20, 100, 2);

        assertThat(service.consumeAttempt("one@test.com", "10.0.0.1").allowed()).isTrue();
        assertThat(service.consumeAttempt("two@test.com", "10.0.0.2").allowed()).isTrue();

        LoginAttemptService.LoginAttemptDecision decision = service.consumeAttempt("three@test.com", "10.0.0.3");

        assertThat(decision.allowed()).isFalse();
        assertThat(decision.retryAfter()).isGreaterThanOrEqualTo(Duration.ofSeconds(1));
    }

    @Test
    void shouldReuseEmailCapacityAfterExpiredBucketsCleanup() {
        MutableClock clock = new MutableClock();
        InMemoryLoginAttemptService service = newService(clock, 5, 100, 2, 100);

        assertThat(service.consumeAttempt("one@test.com", "10.0.0.1").allowed()).isTrue();
        assertThat(service.consumeAttempt("two@test.com", "10.0.0.2").allowed()).isTrue();
        clock.advance(Duration.ofMinutes(16));

        assertThat(service.consumeAttempt("three@test.com", "10.0.0.3").allowed()).isTrue();
    }

    @Test
    void shouldReuseIpCapacityAfterExpiredBucketsCleanup() {
        MutableClock clock = new MutableClock();
        InMemoryLoginAttemptService service = newService(clock, 100, 20, 100, 2);

        assertThat(service.consumeAttempt("one@test.com", "10.0.0.1").allowed()).isTrue();
        assertThat(service.consumeAttempt("two@test.com", "10.0.0.2").allowed()).isTrue();
        clock.advance(Duration.ofMinutes(16));

        assertThat(service.consumeAttempt("three@test.com", "10.0.0.3").allowed()).isTrue();
    }

    @Test
    void shouldKeepEmailBlockedBeforeWindowExpiresAndAllowAfterExpiration() {
        MutableClock clock = new MutableClock();
        InMemoryLoginAttemptService service = newService(clock, 5, 100, 100, 100);

        for (int i = 0; i < 5; i++) {
            assertThat(service.consumeAttempt("expire-email@test.com", "10.0.1." + i).allowed()).isTrue();
        }

        clock.advance(Duration.ofMinutes(14));
        LoginAttemptService.LoginAttemptDecision blocked = service.consumeAttempt("expire-email@test.com", "10.0.1.99");
        assertThat(blocked.allowed()).isFalse();
        assertThat(blocked.retryAfter()).isGreaterThanOrEqualTo(Duration.ofSeconds(1));
        assertThat(blocked.retryAfter()).isLessThanOrEqualTo(Duration.ofMinutes(1));

        clock.advance(Duration.ofMinutes(2));
        assertThat(service.consumeAttempt("expire-email@test.com", "10.0.1.100").allowed()).isTrue();
    }

    @Test
    void shouldKeepIpBlockedBeforeWindowExpiresAndAllowAfterExpiration() {
        MutableClock clock = new MutableClock();
        InMemoryLoginAttemptService service = newService(clock, 100, 20, 100, 100);

        for (int i = 0; i < 20; i++) {
            assertThat(service.consumeAttempt("ip-expire-" + i + "@test.com", "10.0.2.1").allowed()).isTrue();
        }

        clock.advance(Duration.ofMinutes(14));
        LoginAttemptService.LoginAttemptDecision blocked = service.consumeAttempt("ip-expire-over@test.com", "10.0.2.1");
        assertThat(blocked.allowed()).isFalse();
        assertThat(blocked.retryAfter()).isGreaterThanOrEqualTo(Duration.ofSeconds(1));
        assertThat(blocked.retryAfter()).isLessThanOrEqualTo(Duration.ofMinutes(1));

        clock.advance(Duration.ofMinutes(2));
        assertThat(service.consumeAttempt("ip-expire-new@test.com", "10.0.2.1").allowed()).isTrue();
    }

    @Test
    void shouldResetEmailFailuresAfterSuccessfulLogin() {
        InMemoryLoginAttemptService service = newService(new MutableClock(), 5, 100, 100, 100);

        for (int i = 0; i < 4; i++) {
            assertThat(service.consumeAttempt("success-reset@test.com", "10.0.3." + i).allowed()).isTrue();
        }

        service.recordSuccess("success-reset@test.com", "10.0.3.10");

        for (int i = 0; i < 5; i++) {
            assertThat(service.consumeAttempt("success-reset@test.com", "10.0.4." + i).allowed()).isTrue();
        }
        assertThat(service.consumeAttempt("success-reset@test.com", "10.0.4.99").allowed()).isFalse();
    }

    private InMemoryLoginAttemptService newService(
            MutableClock clock,
            int maxFailedAttemptsByEmail,
            int maxLoginAttemptsByIp,
            int maxEmailBuckets,
            int maxIpBuckets) {
        return new InMemoryLoginAttemptService(
                clock,
                maxFailedAttemptsByEmail,
                maxLoginAttemptsByIp,
                maxEmailBuckets,
                maxIpBuckets,
                Duration.ofMinutes(15)
        );
    }

    private int runConcurrent(int tasks, ThrowingIntFunction<Boolean> operation) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(tasks);
        CountDownLatch ready = new CountDownLatch(tasks);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger index = new AtomicInteger();
        List<Callable<Boolean>> callables = new ArrayList<>();

        for (int i = 0; i < tasks; i++) {
            callables.add(() -> {
                int currentIndex = index.getAndIncrement();
                ready.countDown();
                start.await(5, TimeUnit.SECONDS);
                return operation.apply(currentIndex);
            });
        }

        List<Future<Boolean>> futures = new ArrayList<>();
        for (Callable<Boolean> callable : callables) {
            futures.add(executor.submit(callable));
        }

        ready.await(5, TimeUnit.SECONDS);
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

    @FunctionalInterface
    private interface ThrowingIntFunction<T> {
        T apply(int index) throws Exception;
    }

    private static class MutableClock extends Clock {
        private Instant instant = Instant.parse("2026-01-01T00:00:00Z");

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

        private void advance(Duration duration) {
            instant = instant.plus(duration);
        }
    }
}
