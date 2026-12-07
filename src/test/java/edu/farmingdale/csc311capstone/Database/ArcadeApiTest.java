package edu.farmingdale.csc311capstone.Database;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import edu.farmingdale.csc311capstone.ArcadeRecords;
import edu.farmingdale.csc311capstone.ArcadeRun;
import edu.farmingdale.csc311capstone.DeveloperAccess;
import edu.farmingdale.csc311capstone.GameResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ArcadeApiTest {
    private static final String TOKEN = "A".repeat(43);
    private static final UUID RUN = UUID.fromString("00000000-0000-0000-0000-000000000007");
    @TempDir Path directory;

    @Test
    void sendsAuthenticatedRunsAndClearsExpiredSession() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var requests = new AtomicInteger();
        server.createContext("/api/", exchange -> {
            requests.incrementAndGet();
            try (exchange) {
                String path = exchange.getRequestURI().getPath();
                String authorization = exchange.getRequestHeaders().getFirst("Authorization");
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                if (path.equals("/api/auth/login") && exchange.getRequestMethod().equals("POST")) {
                    String name = body.contains("JaskaranBhogal") ? "JaskaranBhogal" : "Alice";
                    respond(exchange, 200, """
                            {"token":"%s","expiresAt":"2099-01-01T00:00:00Z",
                             "account":{"id":7,"username":"%s","developer":%s}}
                            """.formatted(TOKEN, name, name.equals("JaskaranBhogal")));
                    return;
                }
                if (!("Bearer " + TOKEN).equals(authorization)) {
                    respond(exchange, 403, "{}");
                    return;
                }
                switch (path) {
                    case "/api/results" -> {
                        if (body.contains("playerId") || !body.contains(RUN.toString())
                                || !body.contains("\"mode\":\"STORY\"")) {
                            respond(exchange, 400, "{}");
                            return;
                        }
                        respond(exchange, 200, "{\"best\":400}");
                    }
                    case "/api/statistics" -> respond(exchange, 200, """
                            {"runs":1,"wins":1,"losses":0,"playtimeMs":3000,"highestLevel":2,"history":[
                             {"runId":"%s","mode":"STORY","finalScore":400,"highestLevel":2,
                              "completedLevels":1,"outcome":"VICTORY","durationMs":3000,
                              "completedAt":"2026-12-07T10:00:00Z","metrics":{},"eligible":true}]}
                            """.formatted(RUN));
                    case "/api/auth/logout" -> exchange.sendResponseHeaders(204, -1);
                    case "/api/high-scores/STORY" -> respond(exchange, 401, "{}");
                    default -> respond(exchange, 404, "{}");
                }
            }
        });
        server.start();
        Process process = null;
        try {
            Path output = directory.resolve("probe.log");
            var java = Path.of(System.getProperty("java.home"), "bin", "java");
            var classpath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
            var builder = new ProcessBuilder(java.toString(), "-Dcsc311.records.directory=" + directory.resolve("records"),
                    "-cp", classpath, Probe.class.getName()).redirectErrorStream(true).redirectOutput(output.toFile());
            builder.environment().put("ARCADE_API_URL", "http://127.0.0.1:" + server.getAddress().getPort());
            process = builder.start();
            assertTrue(process.waitFor(25, TimeUnit.SECONDS), "API probe timed out");
            assertEquals(0, process.exitValue(), Files.readString(output));
            assertEquals(6, requests.get());
        } finally {
            if (process != null && process.isAlive()) process.destroyForcibly();
            server.stop(0);
        }
    }

    @Test
    void onlyAllowsTlsOrLoopbackAndRejectsUserInfo() {
        assertEquals("https://arcade.example", ArcadeApi.validateBaseUrl("https://arcade.example/"));
        assertEquals("http://localhost:8080", ArcadeApi.validateBaseUrl("http://localhost:8080"));
        assertThrows(IllegalArgumentException.class, () -> ArcadeApi.validateBaseUrl("http://arcade.example"));
        assertThrows(IllegalArgumentException.class, () -> ArcadeApi.validateBaseUrl("https://name@arcade.example"));
    }

    public static final class Probe {
        public static void main(String[] args) {
            try {
                var mode = HighScores.ArcadeMode.STORY;
                assertTrue(ArcadeApi.authenticate("Alice", "test-password", false).join());
                var alice = ArcadeApi.playerFor("Alice");
                ArcadeRecords.usePlayer(alice);
                assertFalse(new DeveloperAccess().authorized());
                var result = new GameResult(RUN, alice, "bomberman", "Bomberman", "STORY", 400,
                        2, 1, GameResult.Outcome.VICTORY, Duration.ofSeconds(3),
                        Instant.parse("2026-12-07T10:00:00Z"), Map.of());
                assertEquals(400, ArcadeRecords.saveScore(result).join().onlineBest().orElseThrow());
                assertEquals(result, HighScores.history(alice).join().getFirst());
                ArcadeApi.logout().join();
                assertEquals(401, ArcadeApi.status(assertThrows(CompletionException.class,
                        () -> HighScores.history(alice).join())));

                assertTrue(ArcadeApi.authenticate("JaskaranBhogal", "test-password", false).join());
                var dev = ArcadeApi.playerFor("JaskaranBhogal");
                ArcadeRecords.usePlayer(dev);
                var permissions = new DeveloperAccess();
                assertTrue(permissions.authorized());
                var run = new ArcadeRun(HighScores.ArcadeMode.PAC_CLASSIC, "Pac-Man");
                permissions.enable(run);
                permissions.disable();
                assertTrue(run.finish(900, 1, 0, GameResult.Outcome.DEFEAT, Duration.ofSeconds(3)).join().onlineBest().isEmpty());
                ArcadeApi.onExpiration(player -> assertSame(dev, player));
                assertEquals(401, ArcadeApi.status(assertThrows(CompletionException.class,
                        () -> HighScores.best(dev, mode).join())));
                assertFalse(permissions.authorized());
            } catch (Throwable failure) {
                failure.printStackTrace();
                System.exit(1);
            }
        }
    }

    private static void respond(HttpExchange exchange, int code, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(code, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}
