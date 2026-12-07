package edu.farmingdale.csc311capstone.Database;

import edu.farmingdale.csc311capstone.ArcadeRecords;
import edu.farmingdale.csc311capstone.ArcadeRun;
import edu.farmingdale.csc311capstone.DeveloperAccess;
import edu.farmingdale.csc311capstone.GameResult;
import edu.farmingdale.csc311capstone.Database.HighScores.ArcadeMode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.sql.*;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletionException;

import static org.junit.jupiter.api.Assertions.*;

class ArcadeHistoryTest {
    private static final GameResult.Player ALICE = new GameResult.Player(GameResult.Identity.VERIFIED, "7", "Alice");
    private static final GameResult.Player BOB = new GameResult.Player(GameResult.Identity.VERIFIED, "9", "Bob");
    private final Map<String, Map<Integer, Object>> database = new HashMap<>();

    @AfterEach
    void reset() {
        HighScores.useConnections(DatabaseConnect::connect);
        DatabaseConnect.clearPlayer();
        ArcadeRecords.usePlayer(GameResult.Player.guest());
        System.clearProperty("csc311.developer.playerId");
    }

    @Test
    void historyRetryKeepsOriginalOwnerAndIsVisibleFromNewConnections() {
        var id = UUID.randomUUID();
        var metrics = Map.of(GameResult.Metric.GHOST_CAPTURES, 4L);
        var run = new GameResult(id, ALICE, "pacman", "Pac-Man", "CLASSIC", 920,
                2, 1, GameResult.Outcome.DEFEAT, Duration.ofMillis(125001), Instant.now(), metrics);

        HighScores.useConnections(() -> { throw new SQLException("offline"); });
        assertThrows(CompletionException.class, () -> HighScores.saveHistory(run).join());

        ArcadeRecords.usePlayer(BOB);
        HighScores.useConnections(this::connection);
        HighScores.saveHistory(run).join();
        HighScores.saveHistory(run).join();
        assertEquals(1, database.size());

        assertTrue(HighScores.history(BOB).join().isEmpty());
        assertEquals(List.of(run), HighScores.history(ALICE).join());
        var collision = new GameResult(id, BOB, run.gameId(), run.gameName(), run.mode(), run.finalScore(),
                run.highestLevel(), run.completedLevels(), run.outcome(), run.duration(), run.completedAt());
        assertThrows(CompletionException.class, () -> HighScores.saveHistory(collision).join());
        assertTrue(HighScores.history(BOB).join().isEmpty());
    }

    @Test
    void historyRejectsGuestUnresolvedAndAbandonedRunsBeforeJdbc() {
        HighScores.useConnections(() -> { throw new AssertionError("Unexpected JDBC"); });
        for (var player : List.of(GameResult.Player.guest(), GameResult.Player.unresolved("Alice"), ALICE)) {
            var outcome = player == ALICE ? GameResult.Outcome.ABANDONED : GameResult.Outcome.DEFEAT;
            var run = new GameResult(UUID.randomUUID(), player, "pong", "Pong", "EASY",
                    2, 1, 0, outcome, Duration.ofSeconds(15), Instant.EPOCH);
            assertThrows(CompletionException.class, () -> HighScores.saveHistory(run).join());
        }
    }

    @Test
    void registrationAndLoginUseTheSameExistingAccount() throws SQLException {
        Map<String, String> accounts = new HashMap<>();
        try (var connection = accountConnection(accounts, "31")) {
            assertTrue(DatabaseConnect.register(connection, "PresentationTest", "fixture-password"));
            var registered = DatabaseConnect.playerFor("PresentationTest");
            assertEquals(GameResult.Identity.VERIFIED, registered.identity());
            assertFalse(DatabaseConnect.register(connection, "PresentationTest", "different-password"));
            assertFalse(DatabaseConnect.login(connection, "PresentationTest", "different-password"));
            assertTrue(DatabaseConnect.login(connection, "PresentationTest", "fixture-password"));
            assertEquals(registered, DatabaseConnect.playerFor("PresentationTest"));
            assertEquals(1, accounts.size());
        }
    }

    @Test
    void onlyVerifiedDeveloperCanActivateAndAnAssistedRunCannotBeReenabledForRecords() throws SQLException {
        System.setProperty("csc311.developer.playerId", "17");
        var tools = new DeveloperAccess();
        assertFalse(tools.authorized());
        ArcadeRecords.usePlayer(new GameResult.Player(GameResult.Identity.VERIFIED, "17", "JaskaranBhogal"));
        assertFalse(tools.authorized(), "A Player object alone cannot authorize developer actions");
        ArcadeRecords.usePlayer(GameResult.Player.unresolved("JaskaranBhogal"));
        assertFalse(tools.authorized());

        authenticate("OtherPlayer", "18");
        assertFalse(tools.authorized());
        authenticate("JaskaranBhogal", "17");
        assertTrue(tools.authorized());
        assertFalse(tools.active());

        var assisted = new ArcadeRun(ArcadeMode.PONG_EASY, "Pong");
        tools.enable(assisted);
        assertTrue(tools.active());
        assertTrue(assisted.assisted());
        tools.disable();
        assertFalse(tools.active());
        assertTrue(assisted.assisted());
        HighScores.useConnections(() -> { throw new AssertionError("Assisted run reached JDBC"); });
        assertTrue(assisted.finish(7, 1, 1, GameResult.Outcome.VICTORY,
                Duration.ofSeconds(1)).join().onlineBest().isEmpty());

        var fresh = new ArcadeRun(ArcadeMode.PONG_EASY, "Pong");
        tools.begin(fresh);
        assertFalse(fresh.assisted());
        tools.enable(fresh);
        assertTrue(tools.active());
        DatabaseConnect.clearPlayer();
        ArcadeRecords.usePlayer(GameResult.Player.guest());
        assertFalse(tools.authorized());
        authenticate("JaskaranBhogal", "17");
        assertFalse(tools.active());
    }

    private static void authenticate(String username, String id) throws SQLException {
        try (var connection = accountConnection(Map.of(username, "test-only-password"), id)) {
            assertTrue(DatabaseConnect.login(connection, username, "test-only-password"));
        }
        ArcadeRecords.usePlayer(DatabaseConnect.playerFor(username));
    }

    private static Connection accountConnection(Map<String, String> accounts, String id) {
        return proxy(Connection.class, (p, m, a) -> switch (m.getName()) {
            case "getMetaData" -> proxy(DatabaseMetaData.class, (o, method, args) -> rows(
                    List.of(Map.of("COLUMN_NAME", "id"))));
            case "prepareStatement" -> accountStatement(accounts, id, (String) a[0]);
            default -> null;
        });
    }

    private static PreparedStatement accountStatement(Map<String, String> accounts, String id, String sql) {
        Map<Integer, String> values = new HashMap<>();
        return proxy(PreparedStatement.class, (p, m, a) -> switch (m.getName()) {
            case "setString" -> { values.put((int) a[0], (String) a[1]); yield null; }
            case "executeUpdate" -> {
                assertTrue(sql.startsWith("INSERT INTO dbo.player"));
                assertEquals(values.get(1), values.get(3));
                yield accounts.putIfAbsent(values.get(1), values.get(2)) == null ? 1 : 0;
            }
            case "executeQuery" -> {
                String name = values.get(1);
                if (!accounts.containsKey(name)) yield rows(List.of());
                if (sql.startsWith("SELECT passW")) yield rows(List.of(Map.of(1, accounts.get(name))));
                assertTrue(sql.startsWith("SELECT id, username"));
                yield rows(List.of(Map.of("id", id, "username", name)));
            }
            default -> null;
        });
    }

    private Connection connection() {
        return proxy(Connection.class, (p, m, a) -> m.getName().equals("prepareStatement")
                ? statement((String) a[0]) : null);
    }

    private PreparedStatement statement(String sql) {
        Map<Integer, Object> parameters = new HashMap<>();
        return proxy(PreparedStatement.class, (p, m, a) -> switch (m.getName()) {
            case "setString", "setInt", "setLong", "setTimestamp" -> { parameters.put((int) a[0], a[1]); yield null; }
            case "executeUpdate" -> {
                assertTrue(sql.contains("WITH (UPDLOCK, HOLDLOCK)") && sql.contains("WHERE run_id = ? AND player_id = ?"));
                assertEquals(parameters.get(1), parameters.get(12));
                assertEquals(parameters.get(2), parameters.get(13));
                String id = (String) parameters.get(1);
                var saved = database.get(id);
                if (saved == null) {
                    database.put(id, Map.copyOf(parameters));
                    yield 1;
                }
                if (!saved.get(2).equals(parameters.get(2))) throw new SQLException("Run ID collision");
                yield 0;
            }
            case "executeQuery" -> {
                assertTrue(sql.contains("FROM dbo.game_results WHERE player_id = ?"));
                yield rows(database.values().stream().filter(row -> row.get(2).equals(parameters.get(1)))
                        .map(row -> List.of(row.get(1), row.get(3), row.get(4), row.get(5), row.get(6),
                                row.get(7), row.get(8), row.get(9), row.get(10), row.get(11)))
                        .<Map<?, ?>>map(values -> {
                            Map<Integer, Object> result = new HashMap<>();
                            for (int i = 0; i < values.size(); i++) result.put(i + 1, values.get(i));
                            return result;
                        }).toList());
            }
            default -> null;
        });
    }

    private static ResultSet rows(List<? extends Map<?, ?>> data) {
        var cursor = data.iterator();
        return proxy(ResultSet.class, new InvocationHandler() {
            private Map<?, ?> row;

            @Override
            public Object invoke(Object proxy, java.lang.reflect.Method method, Object[] args) {
                return switch (method.getName()) {
                    case "next" -> {
                        row = cursor.hasNext() ? cursor.next() : null;
                        yield row != null;
                    }
                    case "getString", "getInt", "getLong", "getTimestamp" -> row.get(args[0]);
                    default -> null;
                };
            }
        });
    }

    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
    }
}
