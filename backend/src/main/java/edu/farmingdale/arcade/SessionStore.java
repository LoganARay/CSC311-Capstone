package edu.farmingdale.arcade;

import edu.farmingdale.arcade.ArcadeData.Account;
import edu.farmingdale.arcade.ArcadeData.Session;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
class SessionStore {
    private static final Duration LIFETIME = Duration.ofHours(12);
    private static final int MAX_SESSIONS = 10_000;
    private static final Base64.Encoder BASE64 = Base64.getUrlEncoder().withoutPadding();

    private record Entry(Instant expiresAt, Account account) {}
    private final Map<String, Entry> sessions = new HashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final Clock clock;

    SessionStore() { this(Clock.systemUTC()); }

    SessionStore(Clock clock) { this.clock = clock; }

    synchronized Session open(Account account) {
        Instant now = clock.instant();
        sessions.values().removeIf(entry -> !entry.expiresAt().isAfter(now));
        if (sessions.size() >= MAX_SESSIONS) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = BASE64.encodeToString(bytes);
        Instant expiry = now.plus(LIFETIME);
        sessions.put(key(token), new Entry(expiry, account));
        return new Session(token, expiry, account);
    }

    synchronized Account find(String token) {
        if (token == null) return null;
        String key = key(token);
        Entry entry = sessions.get(key);
        if (entry == null) return null;
        if (entry.expiresAt().isAfter(clock.instant())) return entry.account();
        sessions.remove(key);
        return null;
    }

    synchronized void revoke(String token) {
        if (token != null) sessions.remove(key(token));
    }

    static String bearer(String header) {
        if (header == null || header.length() != 50 || !header.startsWith("Bearer ")) return null;
        return header.substring(7);
    }

    private static String key(String token) {
        try {
            return BASE64.encodeToString(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException(unavailable);
        }
    }
}
