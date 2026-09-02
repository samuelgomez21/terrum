package com.terrum.leads.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.terrum.leads.dto.CreateLeadRequest;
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

class PublicLeadRateLimitServiceTest {

    @Test
    void shouldAllowFiveAndBlockSixthByIpShortWindow() {
        PublicLeadRateLimitService service = newService(new MutableClock());

        for (int i = 0; i < 5; i++) {
            int index = i;
            assertThatCode(() -> service.consume(request("Lead " + index, "30010000" + index, "lead" + index + "@test.com"), "198.51.100.10"))
                    .doesNotThrowAnyException();
        }

        assertThatThrownBy(() -> service.consume(request("Lead 6", "3001000099", "lead6@test.com"), "198.51.100.10"))
                .isInstanceOf(PublicRateLimitExceededException.class);
    }

    @Test
    void shouldAllowTwentyAndBlockTwentyFirstByIpDaily() {
        MutableClock clock = new MutableClock();
        PublicLeadRateLimitService service = newService(clock);

        for (int i = 0; i < 20; i++) {
            int index = i;
            assertThatCode(() -> service.consume(request("Daily " + index, "300200" + String.format("%04d", index), "daily" + index + "@test.com"), "198.51.100.20"))
                    .doesNotThrowAnyException();
            if ((i + 1) % 5 == 0) {
                clock.advance(Duration.ofMinutes(10));
            }
        }

        assertThatThrownBy(() -> service.consume(request("Daily 21", "3002009999", "daily21@test.com"), "198.51.100.20"))
                .isInstanceOf(PublicRateLimitExceededException.class);
    }

    @Test
    void shouldAllowThreeAndBlockFourthByEmailContact() {
        PublicLeadRateLimitService service = newService(new MutableClock());

        for (int i = 0; i < 3; i++) {
            int index = i;
            assertThatCode(() -> service.consume(request("Email " + index, "30030000" + index, "Rate.Email@Test.com"), "198.51.100." + index))
                    .doesNotThrowAnyException();
        }

        assertThatThrownBy(() -> service.consume(request("Email 4", "3003000099", "rate.email@test.com"), "198.51.100.99"))
                .isInstanceOf(PublicRateLimitExceededException.class);
    }

    @Test
    void shouldApplyPhoneBucketEvenWhenEmailsAreDifferent() {
        PublicLeadRateLimitService service = newService(new MutableClock());

        for (int i = 0; i < 3; i++) {
            int index = i;
            assertThatCode(() -> service.consume(request("Phone " + index, "300 123 4567", "phone" + index + "@test.com"), "203.0.113." + index))
                    .doesNotThrowAnyException();
        }

        assertThatThrownBy(() -> service.consume(request("Phone 4", "300-123-4567", "phone4@test.com"), "203.0.113.99"))
                .isInstanceOf(PublicRateLimitExceededException.class);
    }

    @Test
    void shouldApplyEmailBucketEvenWhenPhonesAreDifferent() {
        PublicLeadRateLimitService service = newService(new MutableClock());

        for (int i = 0; i < 3; i++) {
            int index = i;
            assertThatCode(() -> service.consume(request("Email Phone " + index, "30040000" + index, "same.email@test.com"), "203.0.114." + index))
                    .doesNotThrowAnyException();
        }

        assertThatThrownBy(() -> service.consume(request("Email Phone 4", "3004000099", " SAME.EMAIL@Test.com "), "203.0.114.99"))
                .isInstanceOf(PublicRateLimitExceededException.class);
    }

    @Test
    void shouldNormalizePhoneFormatsAndColombiaCountryCode() {
        PublicLeadRateLimitService service = newService(new MutableClock());

        assertThatCode(() -> service.consume(request("Phone 1", "300 123 4567", "p1@test.com"), "203.0.115.1")).doesNotThrowAnyException();
        assertThatCode(() -> service.consume(request("Phone 2", "(300) 1234567", "p2@test.com"), "203.0.115.2")).doesNotThrowAnyException();
        assertThatCode(() -> service.consume(request("Phone 3", "+57 300 123 4567", "p3@test.com"), "203.0.115.3")).doesNotThrowAnyException();

        assertThatThrownBy(() -> service.consume(request("Phone 4", "57 300 123 4567", "p4@test.com"), "203.0.115.4"))
                .isInstanceOf(PublicRateLimitExceededException.class);
    }

    @Test
    void shouldKeepDifferentInternationalCountriesSeparated() {
        PublicLeadRateLimitService service = newService(new MutableClock());

        for (int i = 0; i < 3; i++) {
            int index = i;
            assertThatCode(() -> service.consume(request("Col " + index, "+57 300 123 4567", "col" + index + "@test.com"), "203.0.116." + index))
                    .doesNotThrowAnyException();
        }

        assertThatCode(() -> service.consume(request("Us", "+1 305 555 1234", "us@test.com"), "203.0.116.99"))
                .doesNotThrowAnyException();
    }

    @Test
    void shouldKeepAllLeadPoliciesEffectiveUnderConcurrency() throws Exception {
        PublicLeadRateLimitService service = newService(new MutableClock());

        int allowed = runConcurrent(30, index -> {
            service.consume(request("Concurrent " + index, "3005551234", "concurrent" + index + "@test.com"), "203.0.117.1");
            return true;
        });

        org.assertj.core.api.Assertions.assertThat(allowed).isEqualTo(3);
    }

    private PublicLeadRateLimitService newService(MutableClock clock) {
        return new PublicLeadRateLimitService(new InMemoryPublicRateLimiter(clock));
    }

    private CreateLeadRequest request(String name, String phone, String email) {
        return new CreateLeadRequest(name, phone, email, "Me interesa", null, null);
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
