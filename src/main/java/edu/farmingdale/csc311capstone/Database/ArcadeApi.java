package edu.farmingdale.csc311capstone.Database;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.farmingdale.csc311capstone.GameResult;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/** One HTTP client and one in-memory arcade session for the desktop application. */
public final class ArcadeApi {
    // Render's requested service name. Verify the assigned hostname before release.
    static final String PRODUCTION_URL = "https://csc311-arcade-api.onrender.com";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(12)).build();
    private static final AtomicReference<Session> SESSION = new AtomicReference<>();
    private static volatile Consumer<GameResult.Player> onExpiration = player -> {};

    private record Credentials(String username, String password) {
        @Override public String toString() { return "Credentials[redacted]"; }
    }
    private record Account(int id, String username, boolean developer) {}
    private record LoginResponse(String token, String expiresAt, Account account) {
        @Override public String toString() { return "LoginResponse[redacted]"; }
    }
    private record Session(String token, Instant expiry, GameResult.Player player, boolean developer) {
        @Override public String toString() { return "Session[redacted]"; }
    }

    public static final class ApiException extends RuntimeException {
        private final int status;

        ApiException(int status) {
            super("Arcade API returned HTTP " + status);
            this.status = status;
        }

        public int status() { return status; }
    }

    private ArcadeApi() {}

    public static CompletableFuture<Boolean> authenticate(String name, String password, boolean registration) {
        return request(registration ? "/auth/register" : "/auth/login", new Credentials(name, password), null, false,
                new TypeReference<LoginResponse>() {})
                .handle((reply, failure) -> {
                    if (failure != null) {
                        int status = status(failure);
                        if (registration ? status == 409 : status == 401) return false;
                        throw new CompletionException(unwrap(failure));
                    }
                    var account = reply.account();
                    var player = new GameResult.Player(GameResult.Identity.VERIFIED, Integer.toString(account.id()),
                            account.username());
                    revoke(SESSION.getAndSet(new Session(reply.token(), Instant.parse(reply.expiresAt()),
                            player, account.developer())));
                    return true;
                });
    }

    public static GameResult.Player playerFor(String name) {
        Session session = SESSION.get();
        return session == null ? GameResult.Player.unresolved(name) : session.player();
    }

    public static boolean developer(GameResult.Player player) {
        Session session = SESSION.get();
        return session != null && session.player() == player && session.developer()
                && session.expiry().isAfter(Instant.now());
    }

    public static void onExpiration(Consumer<GameResult.Player> action) { onExpiration = action; }

    public static CompletableFuture<Void> logout() { return revoke(SESSION.getAndSet(null)); }

    private static CompletableFuture<Void> revoke(Session session) {
        if (session == null) return CompletableFuture.completedFuture(null);
        return request("/auth/logout", Map.of(), session, false, new TypeReference<Void>() {})
                .exceptionally(failure -> {
                    if (status(failure) != 401) throw new CompletionException(unwrap(failure));
                    return null;
                });
    }

    static <T> CompletableFuture<T> get(String path, GameResult.Player player, TypeReference<T> type) {
        return ownedRequest(path, null, player, type);
    }

    static <T> CompletableFuture<T> post(String path, Object value, GameResult.Player player, TypeReference<T> type) {
        return ownedRequest(path, value, player, type);
    }

    private static <T> CompletableFuture<T> ownedRequest(String path, Object value, GameResult.Player player,
                                                         TypeReference<T> type) {
        if (player == null || player.identity() == GameResult.Identity.GUEST) {
            return request(path, value, null, false, type);
        }
        Session session = SESSION.get();
        if (session == null || session.player() != player) {
            return CompletableFuture.failedFuture(new ApiException(401));
        }
        if (!session.expiry().isAfter(Instant.now())) {
            expire(session);
            return CompletableFuture.failedFuture(new ApiException(401));
        }
        return request(path, value, session, true, type);
    }

    private static <T> CompletableFuture<T> request(String path, Object value, Session session, boolean checkSession,
                                                    TypeReference<T> type) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                var builder = HttpRequest.newBuilder(URI.create(baseUrl() + "/api" + path))
                        .timeout(Duration.ofSeconds(85)).header("Accept", "application/json");
                if (session != null) builder.header("Authorization", "Bearer " + session.token());
                if (value == null) builder.GET();
                else builder.header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(value)));
                return builder.build();
            } catch (JsonProcessingException invalid) {
                throw new IllegalArgumentException("Could not encode arcade request", invalid);
            }
        }).thenCompose(message -> HTTP.sendAsync(message, HttpResponse.BodyHandlers.ofString()))
                .thenApplyAsync(reply -> {
                    int status = reply.statusCode();
                    if (status == 401 && checkSession) expire(session);
                    if (status < 200 || status >= 300) throw new ApiException(status);
                    if (status == 204) return null;
                    try {
                        return JSON.readValue(reply.body(), type);
                    } catch (JsonProcessingException invalid) {
                        throw new IllegalStateException("Invalid response from the arcade API");
                    }
                });
    }

    private static void expire(Session session) {
        if (SESSION.compareAndSet(session, null)) onExpiration.accept(session.player());
    }

    public static int status(Throwable failure) {
        return unwrap(failure) instanceof ApiException error ? error.status() : 0;
    }

    private static Throwable unwrap(Throwable failure) {
        while (failure instanceof CompletionException && failure.getCause() != null) failure = failure.getCause();
        return failure;
    }

    static String baseUrl() {
        String override = System.getenv("ARCADE_API_URL");
        return validateBaseUrl(override == null || override.isBlank() ? PRODUCTION_URL : override);
    }

    static String validateBaseUrl(String value) {
        URI uri = URI.create(value.strip());
        String host = uri.getHost();
        boolean local = "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host) || "[::1]".equals(host);
        boolean secure = "https".equalsIgnoreCase(uri.getScheme()) || (local && "http".equalsIgnoreCase(uri.getScheme()));
        if (!secure || host == null || uri.getUserInfo() != null || uri.getRawQuery() != null
                || uri.getRawFragment() != null || !(uri.getPath().isEmpty() || uri.getPath().equals("/"))) {
            throw new IllegalArgumentException("ARCADE_API_URL must be an HTTPS origin or a localhost HTTP origin.");
        }
        return uri.toString().replaceFirst("/$", "");
    }
}
