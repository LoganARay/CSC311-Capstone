package edu.farmingdale.csc311capstone.Database;

import edu.farmingdale.csc311capstone.GameResult;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Per-mode high scores stored as columns on dbo.player in the Azure database
 * (for example bj_hc = Blackjack Classic, snake_hta = Snake Time Attack).
 *
 * Only signed-in (VERIFIED) players have a database row, so guests and unresolved
 * accounts are skipped and get 0 back. All database work runs on one background
 * thread, so the game loop never waits on the network.
 */
public final class HighScores {

    /** Opens a database connection. Tests swap this for a fake. */
    @FunctionalInterface
    interface ConnectionSource {
        Connection open() throws SQLException;
    }

    /**
     * Every column this class may touch. Column names can't be sent as query parameters,
     * so they are checked against this list before they go into the SQL text.
     */
    private static final Set<String> COLUMNS = Set.of(
            "bj_hc", "bj_hsp", "bj_hde", "bj_hsv",
            "snake_hc", "snake_hwa", "snake_hsr", "snake_ho", "snake_hta",
            "dig_h", "space_hpd", "space_he");

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "high-scores");
        thread.setDaemon(true);   // never keeps the app open after the window closes
        return thread;
    });

    private static volatile ConnectionSource connections = DatabaseConnect::connect;

    private HighScores() { }

    /** Test hook: use another connection source. */
    static void useConnections(ConnectionSource source) {
        connections = Objects.requireNonNull(source);
    }

    /** The player's stored best in 'column', or 0 for guests. */
    public static CompletableFuture<Integer> best(GameResult.Player player, String column) {
        checkColumn(column);
        Integer id = databaseId(player);
        if (id == null) {
            return CompletableFuture.completedFuture(0);
        }
        return CompletableFuture.supplyAsync(() -> {
            try (Connection connection = connections.open()) {
                return read(connection, id, column);
            } catch (SQLException failure) {
                throw new CompletionException(failure);
            }
        }, WORKER);
    }

    /**
     * Saves 'score' if it beats the stored best, then returns the stored best
     * (the new score, or the older higher one). Guests get 'score' back and nothing is saved.
     */
    public static CompletableFuture<Integer> submit(GameResult.Player player, String column, int score) {
        checkColumn(column);
        Integer id = databaseId(player);
        if (id == null || score <= 0) {
            return CompletableFuture.completedFuture(Math.max(0, score));
        }
        return CompletableFuture.supplyAsync(() -> {
            try (Connection connection = connections.open()) {
                // Only ever raises the value, so an older, lower score sent late can't overwrite a newer best.
                String sql = "UPDATE dbo.player SET " + column + " = ? WHERE id = ? AND ("
                        + column + " IS NULL OR " + column + " < ?)";
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setQueryTimeout(10);
                    statement.setInt(1, score);
                    statement.setInt(2, id);
                    statement.setInt(3, score);
                    statement.executeUpdate();
                }
                return read(connection, id, column);
            } catch (SQLException failure) {
                throw new CompletionException(failure);
            }
        }, WORKER);
    }

    private static int read(Connection connection, int id, String column) throws SQLException {
        String sql = "SELECT " + column + " FROM dbo.player WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setQueryTimeout(10);
            statement.setInt(1, id);
            try (ResultSet row = statement.executeQuery()) {
                return row.next() ? row.getInt(1) : 0;   // getInt gives 0 for NULL
            }
        }
    }

    private static void checkColumn(String column) {
        if (!COLUMNS.contains(column)) {
            throw new IllegalArgumentException("Not a high-score column: " + column);
        }
    }

    /** dbo.player.id for a signed-in player, or null for guests and unresolved accounts. */
    private static Integer databaseId(GameResult.Player player) {
        if (player == null || player.identity() != GameResult.Identity.VERIFIED) {
            return null;
        }
        try {
            return Integer.valueOf(player.playerId().trim());
        } catch (NumberFormatException notAnId) {
            return null;
        }
    }
}
