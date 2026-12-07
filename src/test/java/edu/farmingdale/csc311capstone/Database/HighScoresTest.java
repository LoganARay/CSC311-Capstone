package edu.farmingdale.csc311capstone.Database;

import edu.farmingdale.csc311capstone.GameResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Runs HighScores against a tiny in-memory stand-in for dbo.player; no Azure connection needed. */
class HighScoresTest {

    /** dbo.player rows: id -> (column -> value). */
    private final Map<Integer, Map<String, Integer>> table = new HashMap<>();
    private final List<String> sql = new ArrayList<>();
    private int connectionsOpened;

    private static final GameResult.Player ALICE = new GameResult.Player(GameResult.Identity.VERIFIED, "7", "alice");

    @BeforeEach
    void fakeDatabase() {
        table.put(7, new HashMap<>(Map.of("snake_hc", 12, "bj_hc", 0)));
        HighScores.useConnections(() -> { connectionsOpened++; return fakeConnection(); });
    }

    @AfterEach
    void realDatabase() {
        HighScores.useConnections(DatabaseConnect::connect);
    }

    @Test
    void readsTheSavedBest() {
        assertEquals(12, HighScores.best(ALICE, "snake_hc").join());
    }

    @Test
    void higherScoreReplacesTheBest() {
        assertEquals(30, HighScores.submit(ALICE, "snake_hc", 30).join());
        assertEquals(30, table.get(7).get("snake_hc"));
    }

    @Test
    void lowerScoreKeepsTheBest() {
        assertEquals(12, HighScores.submit(ALICE, "snake_hc", 5).join());
        assertEquals(12, table.get(7).get("snake_hc"));
    }

    @Test
    void guestsNeverTouchTheDatabase() {
        assertEquals(0, HighScores.best(GameResult.Player.guest(), "snake_hc").join());
        assertEquals(40, HighScores.submit(GameResult.Player.guest(), "snake_hc", 40).join());
        assertEquals(0, HighScores.submit(GameResult.Player.unresolved("bob"), "bj_hc", 0).join());
        assertEquals(0, connectionsOpened);
    }

    @Test
    void onlyKnownColumnsAreAccepted() {
        assertThrows(IllegalArgumentException.class, () -> HighScores.best(ALICE, "passW"));
        assertThrows(IllegalArgumentException.class, () -> HighScores.submit(ALICE, "snake_hc; DROP TABLE x", 1));
    }

    @Test
    void valuesAreSentAsParameters() {
        HighScores.submit(ALICE, "bj_hc", 900).join();
        assertTrue(sql.stream().allMatch(s -> !s.contains("900") && !s.contains("7")), sql.toString());
        assertEquals(900, table.get(7).get("bj_hc"));
    }

    @Test
    void databaseErrorsReachTheCaller() {
        HighScores.useConnections(() -> { throw new SQLException("offline"); });
        assertThrows(CompletionException.class, () -> HighScores.submit(ALICE, "snake_hc", 50).join());
    }

    @Test
    void everyPublishedModeUsesItsExistingAzureColumnAndRetriesAreIdempotent() {
        var mappings = List.of(
                new String[]{"pong", "EASY", "pong_he"},
                new String[]{"pong", "MEDIUM", "pong_hm"},
                new String[]{"pong", "HARD", "pong_hh"},
                new String[]{"pong", "LOCAL_MULTIPLAYER", "pong_hlm"},
                new String[]{"pong", "BLITZ", "pong_hb"},
                new String[]{"pong", "BLITZ_EASY", "pong_hbe"},
                new String[]{"pong", "BLITZ_MEDIUM", "pong_hbm"},
                new String[]{"pong", "BLITZ_HARD", "pong_hbh"},
                new String[]{"pacman", "CLASSIC", "pac_hc"},
                new String[]{"pacman", "TIME_ATTACK", "pac_hta"},
                new String[]{"pacman", "SPEED_UP", "pac_hsu"},
                new String[]{"pacman", "HARD", "pac_hh"},
                new String[]{"pacman", "GHOST_CHALLENGE", "pac_hgc"},
                new String[]{"tetris", "STANDARD", "tetris_h"},
                new String[]{"snake", "CLASSIC", "snake_hc"},
                new String[]{"snake", "WRAP_AROUND", "snake_hwa"},
                new String[]{"snake", "SPEED_RUSH", "snake_hsr"},
                new String[]{"snake", "OBSTACLES", "snake_ho"},
                new String[]{"snake", "TIME_ATTACK", "snake_hta"},
                new String[]{"blackjack", "CLASSIC", "bj_hc"},
                new String[]{"blackjack", "SPEED", "bj_hsp"},
                new String[]{"blackjack", "DOUBLE_EXPOSURE", "bj_hde"},
                new String[]{"blackjack", "SURVIVAL", "bj_hsv"},
                new String[]{"invaders", "Planet Defense", "space_hpd"},
                new String[]{"invaders", "Extermination", "space_he"},
                new String[]{"moleminer", "Classic", "dig_h"},
                new String[]{"bomberman", "STORY", "bomb_hs"},
                new String[]{"bomberman", "TIME_ATTACK", "bomb_hts"},
                new String[]{"bomberman", "BOSS_RUSH", "bomb_hbr"},
                new String[]{"breakout", "NORMAL", "break_h"},
                new String[]{"breakout", "MULTI_BALL", "break_hmb"},
                new String[]{"breakout", "TIME_ATTACK", "break_hta"},
                new String[]{"breakout", "POWER_UP", "break_hp"});
        assertEquals(HighScores.ArcadeMode.values().length, mappings.size());
        for (var entry : mappings) {
            var mode = HighScores.ArcadeMode.forRun(entry[0], entry[1]);
            GameResult run = run(ALICE, entry[0], entry[1], 755, GameResult.Outcome.DEFEAT);
            assertEquals(755, HighScores.submit(run, mode).join());
            assertEquals(755, HighScores.submit(run, mode).join());
            assertEquals(755, HighScores.submit(run(ALICE, entry[0], entry[1], 700, GameResult.Outcome.TIMEOUT), mode).join());
            assertEquals(755, HighScores.best(ALICE, mode).join()); // Fresh connections.
            assertEquals(755, table.get(7).get(entry[2]));
            assertEquals(1, table.size());
        }
    }

    @Test
    void incomingRunKeepsItsOriginalAccountAfterSignOutOrSwitch() throws Exception {
        var bob = new GameResult.Player(GameResult.Identity.VERIFIED, "9", "bob");
        table.put(9, new HashMap<>());
        var original = edu.farmingdale.csc311capstone.ArcadeRecords.currentPlayer();
        var entered = new java.util.concurrent.CountDownLatch(1);
        var proceed = new java.util.concurrent.CountDownLatch(1);
        HighScores.useConnections(() -> {
            entered.countDown();
            try {
                if (!proceed.await(5, TimeUnit.SECONDS)) throw new SQLException("Test latch timed out");
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new SQLException(exception);
            }
            return fakeConnection();
        });
        try {
            var mode = HighScores.ArcadeMode.STORY;
            var save = HighScores.submit(run(ALICE, "bomberman", "STORY", 88, GameResult.Outcome.VICTORY), mode);
            assertTrue(entered.await(5, TimeUnit.SECONDS));
            edu.farmingdale.csc311capstone.ArcadeRecords.usePlayer(bob);
            proceed.countDown();
            assertEquals(88, save.get(5, TimeUnit.SECONDS));
            assertEquals(88, table.get(7).get("bomb_hs"));
            assertNull(table.get(9).get("bomb_hs"));
        } finally {
            proceed.countDown();
            edu.farmingdale.csc311capstone.ArcadeRecords.usePlayer(original);
        }
    }

    @Test
    void rejectsMismatchedModeUnverifiedOwnerAndAbandonedRunsWithoutOpeningConnection() {
        var story = HighScores.ArcadeMode.STORY;
        assertThrows(CompletionException.class, () -> HighScores.submit(
                run(ALICE, "breakout", "NORMAL", 10, GameResult.Outcome.DEFEAT), story).join());
        assertThrows(CompletionException.class, () -> HighScores.submit(
                run(ALICE, "bomberman", "STORY", 10, GameResult.Outcome.ABANDONED), story).join());
        assertThrows(CompletionException.class, () -> HighScores.submit(
                run(GameResult.Player.guest(), "bomberman", "STORY", 10, GameResult.Outcome.DEFEAT), story).join());
        assertThrows(CompletionException.class, () -> HighScores.best(GameResult.Player.unresolved("alice"), story).join());
        assertEquals(0, connectionsOpened);
    }

    @Test
    void databaseFailureDoesNotBecomeASuccessfulSave() {
        var story = HighScores.ArcadeMode.STORY;
        var run = run(ALICE, "bomberman", "STORY", 550, GameResult.Outcome.VICTORY);
        table.clear();
        assertThrows(CompletionException.class, () -> HighScores.submit(run, story).join());
        HighScores.useConnections(() -> { throw new SQLException("offline"); });
        assertThrows(CompletionException.class, () -> HighScores.submit(run, story).join());
    }

    @Test
    void leaderboardReturnsPerModeRowsWithStableIdsAndTiesAndClosesResources() {
        var closed = new ArrayList<String>();
        var handlers = new ArrayList<String>();
        int[] row = {-1};
        int[] boundFloor = {-1};
        int[] scores = {88, 88, 50};
        HighScores.useConnections(() -> proxy(Connection.class, (method, args) -> switch (method) {
            case "prepareStatement" -> {
                handlers.add((String) args[0]);
                yield proxy(PreparedStatement.class, (call, params) -> switch (call) {
                    case "setInt" -> { boundFloor[0] = (int) params[1]; yield null; }
                    case "executeQuery" -> proxy(ResultSet.class, (read, column) -> switch (read) {
                        case "next" -> ++row[0] < scores.length;
                        case "getString" -> "player" + row[0];
                        case "getInt" -> (int) column[0] == 2 ? scores[row[0]] : 11 + row[0];
                        case "close" -> { closed.add("rows"); yield null; }
                        default -> null;
                    });
                    case "close" -> { closed.add("statement"); yield null; }
                    default -> null;
                });
            }
            case "close" -> { closed.add("connection"); yield null; }
            default -> null;
        }));
        var ranks = HighScores.leaderboard(HighScores.ArcadeMode.BREAKOUT_TIME_ATTACK).join();
        assertEquals(0, boundFloor[0]);
        assertTrue(handlers.getFirst().contains("break_hta"));
        assertEquals(List.of(1, 1, 3), ranks.stream().map(r -> r.rank()).toList());
        assertEquals(List.of("11", "12", "13"), ranks.stream().map(r -> r.playerId()).toList());
        assertTrue(ranks.stream().allMatch(r -> r.gameId().equals("breakout") && r.date() == null));
        assertEquals(List.of("rows", "statement", "connection"), closed);
    }

    private static GameResult run(GameResult.Player player, String game, String mode,
                                  int score, GameResult.Outcome outcome) {
        return new GameResult(UUID.randomUUID(), player, game, game, mode, score, 1, 0,
                outcome, Duration.ofMinutes(1), Instant.now());
    }

    // ------------------------------------------------------------------ fake JDBC

    private Connection fakeConnection() {
        return proxy(Connection.class, (method, args) -> switch (method) {
            case "prepareStatement" -> fakeStatement((String) args[0]);
            default -> null;   // close() and friends
        });
    }

    private PreparedStatement fakeStatement(String text) {
        sql.add(text);
        Map<Integer, Integer> params = new HashMap<>();
        String column = text.split("\\s+")[text.startsWith("UPDATE") ? 3 : 1];
        return proxy(PreparedStatement.class, (method, args) -> switch (method) {
            case "setInt" -> { params.put((Integer) args[0], (Integer) args[1]); yield null; }
            case "executeUpdate" -> {
                Map<String, Integer> row = table.get(params.get(2));
                if (row == null || row.getOrDefault(column, 0) >= params.get(3)) yield 0;
                row.put(column, params.get(1));
                yield 1;
            }
            case "executeQuery" -> fakeRow(table.get(params.get(1)), column);
            default -> null;
        });
    }

    private ResultSet fakeRow(Map<String, Integer> row, String column) {
        boolean[] read = {false};
        return proxy(ResultSet.class, (method, args) -> switch (method) {
            case "next" -> { boolean has = row != null && !read[0]; read[0] = true; yield has; }
            case "getInt" -> row.getOrDefault(column, 0);
            default -> null;
        });
    }

    private interface Handler { Object handle(String method, Object[] args) throws Exception; }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, Handler handler) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                (self, method, args) -> handler.handle(method.getName(), args));
    }
}
