package com.jobboard.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class LoginRateLimiter {
    private static final int MAX_ATTEMPTS = 10;
    private static final int MAX_CLIENTS = 10_000;
    private static final Duration WINDOW = Duration.ofMinutes(1);
    private final Clock clock;
    private final Map<String, Window> clients = new HashMap<>();

    public LoginRateLimiter() {
        this(Clock.systemUTC());
    }

    LoginRateLimiter(Clock clock) {
        this.clock = clock;
    }

    public synchronized void check(String clientAddress) {
        Instant now = clock.instant();
        clients.values().removeIf(window -> !now.isBefore(window.expiresAt()));
        Window window = clients.get(clientAddress);
        if (window == null) {
            if (clients.size() >= MAX_CLIENTS) {
                throw blocked(WINDOW.toSeconds());
            }
            window = new Window(0, now.plus(WINDOW));
        }
        if (window.attempts() >= MAX_ATTEMPTS) {
            long remainingMillis = Duration.between(now, window.expiresAt()).toMillis();
            throw blocked(Math.max(1, (remainingMillis + 999) / 1000));
        }
        clients.put(clientAddress, new Window(window.attempts() + 1, window.expiresAt()));
    }

    private ResponseStatusException blocked(long retryAfterSeconds) {
        return new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS, "Too many login attempts. Please try again later") {
            @Override
            public HttpHeaders getHeaders() {
                HttpHeaders headers = new HttpHeaders();
                headers.set("Retry-After", Long.toString(retryAfterSeconds));
                return headers;
            }
        };
    }

    private record Window(int attempts, Instant expiresAt) {
    }
}
