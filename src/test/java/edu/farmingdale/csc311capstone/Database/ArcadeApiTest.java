package edu.farmingdale.csc311capstone.Database;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import edu.farmingdale.csc311capstone.ArcadeRecords;
import edu.farmingdale.csc311capstone.ArcadeRun;
import edu.farmingdale.csc311capstone.DeveloperAccess;
import edu.farmingdale.csc311capstone.GameResult;
import edu.farmingdale.csc311capstone.HelloApplication;
import edu.farmingdale.csc311capstone.Tetris.TetrisController;
import edu.farmingdale.csc311capstone.dashboard.DashboardData.Ranking;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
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
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ArcadeApiTest {
    private static final String TOKEN = "A".repeat(43);
    private static final UUID RUN = UUID.fromString("00000000-0000-0000-0000-000000000007");
    private static final UUID OFFLINE_RUN = UUID.fromString("00000000-0000-0000-0000-000000000008");
    @TempDir Path directory;

    @Test
    void sendsAuthenticatedRunsAndClearsExpiredSession() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var serverThreads = Executors.newVirtualThreadPerTaskExecutor();
        server.setExecutor(serverThreads);
        var releaseResult = new CountDownLatch(1);
        var requestEntered = new CountDownLatch(1);
        server.createContext("/audit/entered", exchange -> {
            try (exchange) {
                exchange.sendResponseHeaders(requestEntered.await(8, TimeUnit.SECONDS) ? 204 : 504, -1);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
        });
        server.createContext("/audit/release", exchange -> {
            try (exchange) {
                releaseResult.countDown();
                exchange.sendResponseHeaders(204, -1);
            }
        });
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
                        if (body.contains("playerId") || !body.contains("\"mode\":\"STORY\"")) {
                            respond(exchange, 400, "{}");
                            return;
                        }
                        if (body.contains(OFFLINE_RUN.toString())) {
                            respond(exchange, 503, "{}");
                            return;
                        }
                        if (!body.contains(RUN.toString())) {
                            respond(exchange, 400, "{}");
                            return;
                        }
                        try {
                            requestEntered.countDown();
                            if (!releaseResult.await(12, TimeUnit.SECONDS)) {
                                respond(exchange, 504, "{}");
                                return;
                            }
                        } catch (InterruptedException interrupted) {
                            Thread.currentThread().interrupt();
                            throw new IOException(interrupted);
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
            assertEquals(8, requests.get());
        } finally {
            releaseResult.countDown();
            if (process != null && process.isAlive()) process.destroyForcibly();
            server.stop(0);
            serverThreads.shutdownNow();
        }
    }

    @Test
    void fortyLineBlitzWinAppearsWhenOpeningLeaderboardDuringUpload() throws Exception {
        var mapper = new ObjectMapper();
        var posted = new AtomicReference<JsonNode>();
        var submissions = new AtomicInteger();
        var staleReads = new CountDownLatch(1);
        var releaseUpload = new CountDownLatch(1);
        var best = new AtomicInteger();
        var threads = Executors.newVirtualThreadPerTaskExecutor();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        try {
            server.setExecutor(threads);
            server.createContext("/api/auth/login", exchange -> {
                try (exchange) {
                    respond(exchange, 200, """
                            {"token":"%s","expiresAt":"2099-01-01T00:00:00Z",
                             "account":{"id":7,"username":"Alice","developer":false}}
                            """.formatted(TOKEN));
                }
            });
            server.createContext("/api/high-scores/TETRIS_BLITZ", exchange -> {
                try (exchange) {
                    respond(exchange, 200, """
                            {"best":%d}
                            """.formatted(best.get()));
                }
            });
            server.createContext("/api/results", exchange -> {
                try (exchange) {
                    submissions.incrementAndGet();
                    posted.set(mapper.readTree(exchange.getRequestBody().readAllBytes()));
                    if (!releaseUpload.await(8, TimeUnit.SECONDS)) {
                        respond(exchange, 504, "{}");
                        return;
                    }
                    best.set(posted.get().path("finalScore").asInt());
                    respond(exchange, 200, """
                            {"best":%d}
                            """.formatted(best.get()));
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                }
            });
            server.createContext("/api/leaderboards", exchange -> {
                try (exchange) {
                    int score = best.get();
                    String rows = "[]";
                    if ("mode=TETRIS_BLITZ".equals(exchange.getRequestURI().getQuery())) {
                        if (score == 0) staleReads.countDown();
                        else rows = """
                                [{"rank":1,"username":"Alice","gameId":"tetris","mode":"Blitz",
                                  "score":%d,"achievedOn":null,"playerId":"7"}]
                                """.formatted(score);
                    }
                    respond(exchange, 200, """
                            {"leaders":%s,"personal":{"rank":0,"score":0}}
                            """.formatted(rows));
                }
            });
            server.createContext("/audit/release", exchange -> {
                try (exchange) {
                    staleReads.await(700, TimeUnit.MILLISECONDS);
                    releaseUpload.countDown();
                    exchange.sendResponseHeaders(204, -1);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                }
            });
            server.start();

            Path output = directory.resolve("blitz-probe.log");
            var java = Path.of(System.getProperty("java.home"), "bin", "java");
            var classpath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
            var builder = new ProcessBuilder(java.toString(), "-Dcsc311.records.directory=" + directory.resolve("records"),
                    "-cp", classpath, BlitzProbe.class.getName()).redirectErrorStream(true).redirectOutput(output.toFile());
            builder.environment().put("ARCADE_API_URL", "http://127.0.0.1:" + server.getAddress().getPort());
            Process process = builder.start();
            try {
                assertTrue(process.waitFor(20, TimeUnit.SECONDS), "Blitz probe timed out");
                assertEquals(0, process.exitValue(), Files.readString(output));
            } finally {
                if (process.isAlive()) process.destroyForcibly();
            }
            assertEquals(1, submissions.get());
            JsonNode run = posted.get();
            assertNotNull(run);
            assertEquals("TETRIS_BLITZ", run.path("mode").asText());
            assertEquals("VICTORY", run.path("outcome").asText());
            assertEquals(40, run.path("metrics").path("TETRIS_LINES").asInt());
            long millis = run.path("durationMs").asLong();
            assertTrue(millis >= 97_250 && millis < 105_000);
            assertEquals(millis / 1000, run.path("finalScore").asLong());
        } finally {
            releaseUpload.countDown();
            server.stop(0);
            threads.shutdownNow();
        }
    }

    public static final class BlitzProbe {
        public static void main(String[] args) {
            try {
                assertTrue(ArcadeApi.authenticate("Alice", "test-password", false).join());
                var player = ArcadeApi.playerFor("Alice");
                ArcadeRecords.usePlayer(player);
                var rankings = new CompletableFuture<TableView<?>>();
                Platform.startup(() -> {
                    try {
                        var stage = new Stage();
                        var controller = new TetrisController();
                        controller.setGameMode(HighScores.ArcadeMode.TETRIS_BLITZ);
                        var loader = new FXMLLoader(HelloApplication.class.getResource("tetris-view.fxml"));
                        loader.setControllerFactory(ignored -> controller);
                        Parent board = loader.load();
                        stage.setScene(new Scene(board));
                        var lines = TetrisController.class.getDeclaredField("lines");
                        lines.setAccessible(true);
                        lines.setInt(controller, 39);
                        var runField = TetrisController.class.getDeclaredField("run");
                        runField.setAccessible(true);
                        var start = ArcadeRun.class.getDeclaredField("startedAt");
                        start.setAccessible(true);
                        start.setLong(runField.get(controller), System.nanoTime() - 97_250_000_000L);
                        for (boolean[] column : TetrisController.grid) column[23] = true;
                        board.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.UP,
                                false, false, false, false));

                        var waitForVictory = new javafx.animation.AnimationTimer() {
                            @Override public void handle(long now) {
                                if (!ArcadeRecords.afterPendingSaves(player).isDone()) {
                                    stop();
                                    ((Button) board.lookup("#main")).fire();
                                    ((Button) stage.getScene().getRoot().lookup("#leaderboard")).fire();
                                    rankings.complete((TableView<?>) stage.getScene().getRoot().lookup("#blitz"));
                                }
                            }
                        };
                        waitForVictory.start();
                    } catch (Throwable failure) {
                        rankings.completeExceptionally(failure);
                    }
                });
                var table = rankings.get(5, TimeUnit.SECONDS);
                try (var http = java.net.http.HttpClient.newHttpClient()) {
                    var request = java.net.http.HttpRequest.newBuilder(java.net.URI.create(ArcadeApi.baseUrl()
                            + "/audit/release")).build();
                    assertEquals(204, http.send(request, java.net.http.HttpResponse.BodyHandlers.discarding()).statusCode());
                }
                var score = new CompletableFuture<Long>();
                Platform.runLater(() -> {
                    if (!table.getItems().isEmpty()) score.complete(((Ranking) table.getItems().getFirst()).score());
                    else table.getItems().addListener((javafx.collections.ListChangeListener<Object>) change -> {
                        if (!table.getItems().isEmpty()) score.complete(((Ranking) table.getItems().getFirst()).score());
                    });
                });
                assertTrue(score.get(4, TimeUnit.SECONDS) >= 97, "Leaderboard should show the newly saved time");
                assertEquals(1, ArcadeRecords.results(player).join().size());
                Platform.exit();
            } catch (Throwable failure) {
                failure.printStackTrace();
                System.exit(1);
            }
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
                var responsive = new CompletableFuture<CompletableFuture<ArcadeRecords.SavedScore>>();
                Platform.startup(() -> {
                    var saving = ArcadeRecords.saveScore(result);
                    responsive.complete(saving);
                });
                var saving = responsive.get(5, TimeUnit.SECONDS);
                var pending = ArcadeRecords.afterPendingSaves(alice);
                assertFalse(pending.isDone(), "Dashboard refresh must wait for the outstanding HTTP write");
                assertTrue(ArcadeRecords.afterPendingSaves(GameResult.Player.guest()).isDone());
                try (var http = java.net.http.HttpClient.newHttpClient()) {
                    var entered = java.net.http.HttpRequest.newBuilder(java.net.URI.create(ArcadeApi.baseUrl()
                            + "/audit/entered")).build();
                    assertEquals(204, http.send(entered, java.net.http.HttpResponse.BodyHandlers.discarding()).statusCode());
                    var pulse = new CompletableFuture<Void>();
                    Platform.runLater(() -> pulse.complete(null));
                    pulse.get(3, TimeUnit.SECONDS);
                    assertFalse(saving.isDone(), "The JavaFX pulse ran while the HTTP write was pending");
                    var release = java.net.http.HttpRequest.newBuilder(java.net.URI.create(ArcadeApi.baseUrl()
                            + "/audit/release")).build();
                    assertEquals(204, http.send(release, java.net.http.HttpResponse.BodyHandlers.discarding()).statusCode());
                }
                assertEquals(400, saving.join().onlineBest().orElseThrow());
                pending.get(5, TimeUnit.SECONDS);
                assertEquals(result, HighScores.history(alice).join().getFirst());

                for (var abandonedMode : new HighScores.ArcadeMode[] {
                        HighScores.ArcadeMode.BLACKJACK_CLASSIC, HighScores.ArcadeMode.SNAKE_CLASSIC
                }) {
                    var unfinished = new ArcadeRun(abandonedMode, abandonedMode.gameId());
                    var duration = Duration.ofSeconds(5);
                    assertTrue(unfinished.finish(0, 1, 0, GameResult.Outcome.ABANDONED, duration)
                            .join().onlineBest().isEmpty());
                    assertTrue(unfinished.finish(400, 1, 1, GameResult.Outcome.VICTORY, duration)
                            .join().onlineBest().isEmpty());
                    var assisted = new ArcadeRun(abandonedMode, abandonedMode.gameId());
                    assisted.markAssisted();
                    assisted.finish(0, 1, 0, GameResult.Outcome.ABANDONED, duration).join();
                }
                var activity = ArcadeRecords.dashboardResults(alice).join();
                assertEquals(3, activity.size());
                assertTrue(activity.contains(result));
                assertEquals(2, activity.stream().filter(r -> r.outcome() == GameResult.Outcome.ABANDONED).count());
                var anotherPlayer = new GameResult.Player(GameResult.Identity.VERIFIED, "9", "Bob");
                assertTrue(ArcadeRecords.results(anotherPlayer).join().isEmpty());

                var offline = new GameResult(OFFLINE_RUN, alice, "bomberman", "Bomberman", "STORY", 125,
                        1, 0, GameResult.Outcome.DEFEAT, Duration.ofSeconds(1), Instant.now(), Map.of());
                assertTrue(ArcadeRecords.onlineSaveFailed(assertThrows(CompletionException.class,
                        () -> ArcadeRecords.saveScore(offline).join())));
                assertTrue(ArcadeRecords.results(alice).join().contains(offline));

                ArcadeApi.logout().join();
                assertEquals(401, ArcadeApi.status(assertThrows(CompletionException.class,
                        () -> HighScores.history(alice).join())));

                assertTrue(ArcadeApi.authenticate("JaskaranBhogal", "test-password", false).join());
                var dev = ArcadeApi.playerFor("JaskaranBhogal");
                ArcadeRecords.usePlayer(dev);
                var permissions = new DeveloperAccess();
                assertTrue(permissions.authorized());
                for (var assistedMode : new HighScores.ArcadeMode[] {
                        HighScores.ArcadeMode.PAC_CLASSIC, HighScores.ArcadeMode.PONG_EASY
                }) {
                    var run = new ArcadeRun(assistedMode, assistedMode.gameId());
                    permissions.enable(run);
                    permissions.disable();
                    assertTrue(run.finish(900, 1, 0, GameResult.Outcome.DEFEAT, Duration.ofSeconds(3))
                            .join().onlineBest().isEmpty());
                }
                ArcadeApi.onExpiration(player -> assertSame(dev, player));
                assertEquals(401, ArcadeApi.status(assertThrows(CompletionException.class,
                        () -> HighScores.best(dev, mode).join())));
                assertFalse(permissions.authorized());
                Platform.exit();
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
