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
