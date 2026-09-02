package com.terrum.concierge.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.terrum.shared.rate.InMemoryPublicRateLimiter;
import com.terrum.shared.rate.PublicRateLimitExceededException;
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

class ConciergeRateLimitServiceTest {

    @Test
    void shouldAllowThirtyAndBlockThirtyFirstByIpWindow() {
        ConciergeRateLimitService service = newService(new MutableClock());

        for (int i = 0; i < 30; i++) {
            int index = i;
            assertThatCode(() -> service.consume("198.51.100.30", "session-window-" + index)).doesNotThrowAnyException();
        }

        assertThatThrownBy(() -> service.consume("198.51.100.30", "session-window-over"))
                .isInstanceOf(PublicRateLimitExceededException.class);
    }

    @Test
    void shouldAllowOneHundredFiftyAndBlockOneHundredFiftyFirstByIpDaily() {
        MutableClock clock = new MutableClock();
        ConciergeRateLimitService service = newService(clock);

        for (int i = 0; i < 150; i++) {
            int index = i;
            assertThatCode(() -> service.consume("198.51.100.150", "session-daily-" + index)).doesNotThrowAnyException();
            if ((i + 1) % 30 == 0) {
                clock.advance(Duration.ofMinutes(10));
            }
        }

        assertThatThrownBy(() -> service.consume("198.51.100.150", "session-daily-over"))
                .isInstanceOf(PublicRateLimitExceededException.class);
    }

    @Test
    void shouldAllowTenAndBlockEleventhBySession() {
        ConciergeRateLimitService service = newService(new MutableClock());

        for (int i = 0; i < 10; i++) {
            int index = i;
            assertThatCode(() -> service.consume("198.51.100." + (40 + index), "same-session")).doesNotThrowAnyException();
        }

        assertThatThrownBy(() -> service.consume("198.51.100.99", "same-session"))
                .isInstanceOf(PublicRateLimitExceededException.class);
    }

    @Test
    void shouldNotBypassIpLimitByChangingSessionId() {
        ConciergeRateLimitService service = newService(new MutableClock());

        for (int i = 0; i < 30; i++) {
            int index = i;
            assertThatCode(() -> service.consume("203.0.113.30", "changing-session-" + index)).doesNotThrowAnyException();
        }

        assertThatThrownBy(() -> service.consume("203.0.113.30", "another-session"))
                .isInstanceOf(PublicRateLimitExceededException.class);
    }

    @Test
    void shouldKeepAllConciergePoliciesEffectiveUnderConcurrency() throws Exception {
        ConciergeRateLimitService service = newService(new MutableClock());

        int allowed = runConcurrent(60, index -> {
            service.consume("203.0.113.60", "concurrent-session");
            return true;
        });

        // La política más restrictiva aplicable es sessionId: 10 / minuto.
        org.assertj.core.api.Assertions.assertThat(allowed).isEqualTo(10);
    }

    private ConciergeRateLimitService newService(MutableClock clock) {
        return new ConciergeRateLimitService(new InMemoryPublicRateLimiter(clock));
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
                try {
                    return operation.apply(current);
                } catch (PublicRateLimitExceededException exception) {
                    return false;
                }
            };
            futures.add(executor.submit(callable));
        }

        org.assertj.core.api.Assertions.assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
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
        private Instant instant = Instant.parse("2026-08-21T00:00:00Z");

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

        void advance(Duration duration) {
            instant = instant.plus(duration);
        }
    }
}
