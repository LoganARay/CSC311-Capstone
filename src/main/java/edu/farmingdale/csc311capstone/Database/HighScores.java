package edu.farmingdale.csc311capstone.Database;

import edu.farmingdale.csc311capstone.GameResult;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import edu.farmingdale.csc311capstone.dashboard.DashboardData;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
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
            "dig_h", "space_hpd", "space_he",
            "bomb_hs", "bomb_hts", "bomb_hbr", "break_h", "break_hmb", "break_hta", "break_hp");

    /** The published modes and their existing columns on dbo.player. */
    public enum ArcadeMode {
        STORY("bomberman", "STORY", "Story", "bomb_hs"),
        BOMBERMAN_TIME_ATTACK("bomberman", "TIME_ATTACK", "Time Attack", "bomb_hts"),
        BOSS_RUSH("bomberman", "BOSS_RUSH", "Boss Rush", "bomb_hbr"),
        NORMAL("breakout", "NORMAL", "Normal", "break_h"),
        MULTI_BALL("breakout", "MULTI_BALL", "Multi-Ball", "break_hmb"),
        BREAKOUT_TIME_ATTACK("breakout", "TIME_ATTACK", "Time Attack", "break_hta"),
        POWER_UP("breakout", "POWER_UP", "Power-Up", "break_hp"),
        PLANET_DEFENSE("invaders", "Planet Defense", "Planet Defense", "space_hpd"),
        EXTERMINATION("invaders", "Extermination", "Extermination", "space_he"),
        MOLE_MINER("moleminer", "Classic", "Classic", "dig_h"),
        // Blackjack: score = most chips held during a run (mode = BlackJackMechanics.Mode name)
        BLACKJACK_CLASSIC("blackjack", "CLASSIC", "Classic", "bj_hc"),
        BLACKJACK_SPEED("blackjack", "SPEED", "Speed", "bj_hsp"),
        BLACKJACK_DOUBLE_EXPOSURE("blackjack", "DOUBLE_EXPOSURE", "Double Exposure", "bj_hde"),
        BLACKJACK_SURVIVAL("blackjack", "SURVIVAL", "Survival", "bj_hsv"),
        // Snake (mode = SnakeMechanics.Mode name)
        SNAKE_CLASSIC("snake", "CLASSIC", "Classic", "snake_hc"),
        SNAKE_WRAP_AROUND("snake", "WRAP_AROUND", "Wrap-Around", "snake_hwa"),
        SNAKE_SPEED_RUSH("snake", "SPEED_RUSH", "Speed Rush", "snake_hsr"),
        SNAKE_OBSTACLES("snake", "OBSTACLES", "Obstacles", "snake_ho"),
        SNAKE_TIME_ATTACK("snake", "TIME_ATTACK", "Time Attack", "snake_hta");

        private final String gameId, mode, label, column;

        ArcadeMode(String gameId, String mode, String label, String column) {
            this.gameId = gameId;
            this.mode = mode;
            this.label = label;
            this.column = column;
        }

        @Override public String toString() { return label; }

        /** The dbo.player column holding this mode's personal bests. */
        public String column() { return column; }

        public static List<ArcadeMode> forGame(String gameId) {
            return Arrays.stream(values()).filter(mode -> mode.gameId.equals(gameId)).toList();
        }

        public static ArcadeMode forRun(String gameId, String mode) {
            return forGame(gameId).stream().filter(candidate -> candidate.mode.equals(mode))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown arcade mode"));
        }
    }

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
                raiseBest(connection, id, column, score);
                return read(connection, id, column);
            } catch (SQLException failure) {
                throw new CompletionException(failure);
            }
        }, WORKER);
    }

    public static CompletableFuture<Integer> best(GameResult.Player player, ArcadeMode mode) {
        return withAccount(player, (connection, id) -> read(connection, id, mode.column, true));
    }

    public static CompletableFuture<Integer> submit(GameResult result, ArcadeMode mode) {
        if (!mode.gameId.equals(result.gameId()) || !mode.mode.equals(result.mode()) || !result.eligibleScore()) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Result does not match an eligible mode"));
        }
        return withAccount(result.player(), (connection, id) -> {
            int score = Math.toIntExact(result.finalScore());
            if (score > 0) raiseBest(connection, id, mode.column, score);
            return read(connection, id, mode.column, true);
        });
    }

    /** One ranked personal best per account, limited to the selected mode. */
    public static CompletableFuture<List<DashboardData.Ranking>> leaderboard(ArcadeMode mode) {
        return CompletableFuture.supplyAsync(() -> {
            String sql = "SELECT TOP (20) username, " + mode.column + ", id FROM dbo.player WHERE "
                    + mode.column + " > ? ORDER BY " + mode.column + " DESC, id ASC";
            try (Connection connection = connections.open();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setQueryTimeout(10);
                statement.setInt(1, 0);
                try (ResultSet rows = statement.executeQuery()) {
                    List<DashboardData.Ranking> result = new ArrayList<>();
                    int index = 0, rank = 0;
                    int previousScore = -1;
                    while (rows.next()) {
                        int score = rows.getInt(2);
                        index++;
                        if (score != previousScore) rank = index;
                        previousScore = score;
                        result.add(new DashboardData.Ranking(rank, rows.getString(1), mode.gameId, mode.label, score, null, Integer.toString(rows.getInt(3))));
                    }
                    return List.copyOf(result);
                }
            } catch (SQLException failure) {
                throw new CompletionException(failure);
            }
        }, WORKER);
    }

    @FunctionalInterface
    private interface AccountQuery {
        int run(Connection connection, int id) throws SQLException;
    }

    private static CompletableFuture<Integer> withAccount(GameResult.Player player, AccountQuery query) {
        Integer id = databaseId(player);
        if (id == null || id <= 0) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("A verified database player is required"));
        }
        return CompletableFuture.supplyAsync(() -> {
            try (Connection connection = connections.open()) {
                return query.run(connection, id);
            } catch (SQLException failure) {
                throw new CompletionException(failure);
            }
        }, WORKER);
    }

    private static void raiseBest(Connection connection, int id, String column, int score) throws SQLException {
        // The predicate and update are a single statement. A retry cannot insert another row,
        // and a lower or older submission cannot reduce a stored best.
        String sql = "UPDATE dbo.player SET " + column + " = ? WHERE id = ? AND ("
                + column + " IS NULL OR " + column + " < ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setQueryTimeout(10);
            statement.setInt(1, score);
            statement.setInt(2, id);
            statement.setInt(3, score);
            statement.executeUpdate();
        }
    }

    private static int read(Connection connection, int id, String column) throws SQLException {
        return read(connection, id, column, false);
    }

    private static int read(Connection connection, int id, String column, boolean requirePlayer) throws SQLException {
        String sql = "SELECT " + column + " FROM dbo.player WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setQueryTimeout(10);
            statement.setInt(1, id);
            try (ResultSet row = statement.executeQuery()) {
                if (row.next()) return row.getInt(1); // getInt gives 0 for NULL.
                if (requirePlayer) throw new SQLException("The verified player row no longer exists");
                return 0;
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
