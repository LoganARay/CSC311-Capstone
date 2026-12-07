package edu.farmingdale.arcade;

import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.function.Supplier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
class AuthenticationLimit {
    private static final long WINDOW = Duration.ofMinutes(1).toNanos();
    private final Semaphore work = new Semaphore(2);
    private final Map<String, Integer> usernames = new HashMap<>();
    private final Map<String, Integer> addresses = new HashMap<>();
    private long windowStarted = System.nanoTime();
    private int attempts;

    <T> T run(String ip, String username, Supplier<T> action) {
        recordAttempt(ip, username);
        if (!work.tryAcquire()) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
        try {
            return action.get();
        } finally {
            work.release();
        }
    }

    private synchronized void recordAttempt(String ip, String username) {
        long now = System.nanoTime();
        if (now - windowStarted >= WINDOW) {
            windowStarted = now;
            attempts = 0;
            usernames.clear();
            addresses.clear();
        }
        String account = username.strip().toLowerCase(Locale.ROOT);
        if (attempts >= 90 || usernames.getOrDefault(account, 0) >= 8 || addresses.getOrDefault(ip, 0) >= 35) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
        }
        attempts++;
        usernames.merge(account, 1, Integer::sum);
        addresses.merge(ip, 1, Integer::sum);
    }
}
