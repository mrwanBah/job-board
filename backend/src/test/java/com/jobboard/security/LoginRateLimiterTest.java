package com.jobboard.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class LoginRateLimiterTest {
    @Test
    void resetsAfterWindowAndKeepsClientsIndependent() {
        MutableClock clock = new MutableClock();
        LoginRateLimiter limiter = new LoginRateLimiter(clock);
        for (int attempt = 0; attempt < 10; attempt++) {
            limiter.check("client-a");
        }
        ResponseStatusException blocked = assertThrows(ResponseStatusException.class, () -> limiter.check("client-a"));
        assertThat(blocked.getStatusCode().value()).isEqualTo(429);
        assertThat(blocked.getHeaders().getFirst("Retry-After")).isEqualTo("60");
        limiter.check("client-b");
        clock.now = clock.now.plusSeconds(60);
        limiter.check("client-a");
    }

    @Test
    void concurrentRequestsCannotExceedTheLimit() throws Exception {
        LoginRateLimiter limiter = new LoginRateLimiter(new MutableClock());
        AtomicInteger allowed = new AtomicInteger();
        AtomicInteger blocked = new AtomicInteger();
        var executor = Executors.newFixedThreadPool(8);
        try {
            for (int attempt = 0; attempt < 30; attempt++) {
                executor.submit(() -> {
                    try {
                        limiter.check("same-client");
                        allowed.incrementAndGet();
                    } catch (ResponseStatusException expected) {
                        assertThat(expected.getStatusCode().value()).isEqualTo(429);
                        blocked.incrementAndGet();
                    }
                });
            }
        } finally {
            executor.shutdown();
        }
        assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        assertThat(allowed.get()).isEqualTo(10);
        assertThat(blocked.get()).isEqualTo(20);
    }

    private static class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-01-01T00:00:00Z");
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }
}
