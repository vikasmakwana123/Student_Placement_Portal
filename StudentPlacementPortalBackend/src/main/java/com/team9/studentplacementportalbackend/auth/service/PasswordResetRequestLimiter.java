package com.team9.studentplacementportalbackend.auth.service;

import com.team9.studentplacementportalbackend.api.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Per-email resend cooldown and hourly cap. It applies whether or not the account exists, so a
 * 429 reveals nothing. State is in memory: it resets on restart and is not shared between instances.
 */
@Component
public class PasswordResetRequestLimiter {
    private static final Duration COOLDOWN = Duration.ofSeconds(60);
    private static final Duration WINDOW = Duration.ofHours(1);
    private static final int MAX_PER_WINDOW = 5;
    private static final int MAX_TRACKED_KEYS = 10_000;

    private final Map<String, Deque<Instant>> requests = new LinkedHashMap<>(128, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Deque<Instant>> eldest) {
            return size() > MAX_TRACKED_KEYS;
        }
    };

    public synchronized void acquire(String email) {
        Instant now = Instant.now();
        Deque<Instant> times = requests.computeIfAbsent(email, ignored -> new ArrayDeque<>());
        while (!times.isEmpty() && !times.peekFirst().plus(WINDOW).isAfter(now)) {
            times.removeFirst();
        }
        if (times.size() >= MAX_PER_WINDOW
                || (!times.isEmpty() && times.peekLast().plus(COOLDOWN).isAfter(now))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "ERR_RATE_LIMITED",
                    "Please wait before requesting another code.");
        }
        times.addLast(now);
    }
}
