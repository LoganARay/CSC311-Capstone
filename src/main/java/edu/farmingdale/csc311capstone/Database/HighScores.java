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
import java.util.EnumMap;
import java.util.Map;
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

    /** The published modes and their existing columns on dbo.player. */
    public enum ArcadeMode {
        PONG_EASY("pong", "EASY", "AI · Easy", "pong_he"),
        PONG_MEDIUM("pong", "MEDIUM", "AI · Medium", "pong_hm"),
        PONG_HARD("pong", "HARD", "AI · Hard", "pong_hh"),
        PONG_LOCAL("pong", "LOCAL_MULTIPLAYER", "Local Multiplayer", "pong_hlm"),
        PONG_BLITZ("pong", "BLITZ", "Blitz · Human", "pong_hb"),
        PONG_BLITZ_EASY("pong", "BLITZ_EASY", "Blitz · AI Easy", "pong_hbe"),
        PONG_BLITZ_MEDIUM("pong", "BLITZ_MEDIUM", "Blitz · AI Medium", "pong_hbm"),
        PONG_BLITZ_HARD("pong", "BLITZ_HARD", "Blitz · AI Hard", "pong_hbh"),
        PAC_CLASSIC("pacman", "CLASSIC", "Classic", "pac_hc"),
        PAC_TIME_ATTACK("pacman", "TIME_ATTACK", "Time Attack", "pac_hta"),
        PAC_SPEED_UP("pacman", "SPEED_UP", "Speed-Up", "pac_hsu"),
        PAC_HARD("pacman", "HARD", "Hard Mode", "pac_hh"),
        PAC_GHOST_CHALLENGE("pacman", "GHOST_CHALLENGE", "Ghost Challenge", "pac_hgc"),
        TETRIS_STANDARD("tetris", "STANDARD", "Base Tetris", "tetris_h"),
        SNAKE_CLASSIC("snake", "CLASSIC", "Classic", "snake_hc"),
        SNAKE_WRAP("snake", "WRAP_AROUND", "Wrap Around", "snake_hwa"),
        SNAKE_RUSH("snake", "SPEED_RUSH", "Speed Rush", "snake_hsr"),
        SNAKE_OBSTACLES("snake", "OBSTACLES", "Obstacles", "snake_ho"),
        SNAKE_TIME_ATTACK("snake", "TIME_ATTACK", "Time Attack", "snake_hta"),
        BLACKJACK_CLASSIC("blackjack", "CLASSIC", "Classic", "bj_hc"),
        BLACKJACK_SPEED("blackjack", "SPEED", "Speed", "bj_hsp"),
        BLACKJACK_DOUBLE("blackjack", "DOUBLE_EXPOSURE", "Double Exposure", "bj_hde"),
        BLACKJACK_SURVIVAL("blackjack", "SURVIVAL", "Survival", "bj_hsv"),
        INVADERS_DEFENSE("invaders", "Planet Defense", "Planet Defense", "space_hpd"),
        INVADERS_EXTERMINATION("invaders", "Extermination", "Extermination", "space_he"),
        MOLE_MINER("moleminer", "Classic", "Classic", "dig_h"),
        STORY("bomberman", "STORY", "Story", "bomb_hs"),
        BOMBERMAN_TIME_ATTACK("bomberman", "TIME_ATTACK", "Time Attack", "bomb_hts"),
        BOSS_RUSH("bomberman", "BOSS_RUSH", "Boss Rush", "bomb_hbr"),
        NORMAL("breakout", "NORMAL", "Normal", "break_h"),
        MULTI_BALL("breakout", "MULTI_BALL", "Multi-Ball", "break_hmb"),
        BREAKOUT_TIME_ATTACK("breakout", "TIME_ATTACK", "Time Attack", "break_hta"),
        POWER_UP("breakout", "POWER_UP", "Power-Up", "break_hp");

        private final String gameId, mode, label, column;

        ArcadeMode(String gameId, String mode, String label, String column) {
            this.gameId = gameId;
            this.mode = mode;
            this.label = label;
            this.column = column;
        }

        public String gameId() { return gameId; }
        public String mode() { return mode; }
        public String column() { return column; }

        @Override public String toString() { return label; }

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
    public static CompletableFuture<Integer> personalBest(GameResult.Player player, ArcadeMode mode) {
        return player.identity() == GameResult.Identity.VERIFIED
                ? best(player, mode) : CompletableFuture.completedFuture(0);
    }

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
            int score = (int) Math.min(Integer.MAX_VALUE, result.finalScore());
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

    public static CompletableFuture<Boolean> supportsDatedRankings() {
        return CompletableFuture.supplyAsync(() -> {
            try (var connection = connections.open();
                 var statement = connection.prepareStatement("SELECT TOP (0) run_id FROM dbo.game_results")) {
                statement.setQueryTimeout(10);
                try (var rows = statement.executeQuery()) {
                    return true;
                }
            } catch (SQLException unavailable) {
                return false;
            }
        }, WORKER);
    }

    public record PeriodRankings(List<DashboardData.Ranking> leaders, Standing personal) {}

    public static CompletableFuture<PeriodRankings> leaderboardSince(
            ArcadeMode mode, java.time.Instant since, GameResult.Player player) {
        Integer id = databaseId(player);
        return CompletableFuture.supplyAsync(() -> {
            String sql = """
                    WITH eligible AS (
                        SELECT player_id, final_score, completed_at,
                               ROW_NUMBER() OVER (PARTITION BY player_id
                                   ORDER BY final_score DESC, completed_at DESC, run_id) AS account_row
                        FROM dbo.game_results
                        WHERE game_id = ? AND game_mode = ? AND completed_at >= ? AND final_score > 0
                    ), ranked AS (
                        SELECT player_id, final_score, completed_at,
                               RANK() OVER (ORDER BY final_score DESC) AS place,
                               ROW_NUMBER() OVER (ORDER BY final_score DESC, player_id) AS display_row
                        FROM eligible WHERE account_row = 1
                    )
                    SELECT p.username, r.final_score, r.player_id, r.place, r.completed_at, r.display_row
                    FROM ranked r JOIN dbo.player p ON p.id = r.player_id
                    WHERE r.display_row <= 20 OR r.player_id = ?
                    ORDER BY r.display_row
                    """;
            try (var connection = connections.open(); var statement = connection.prepareStatement(sql)) {
                statement.setQueryTimeout(10);
                statement.setString(1, mode.gameId);
                statement.setString(2, mode.mode);
                statement.setTimestamp(3, java.sql.Timestamp.from(since), utcCalendar());
                if (id == null) statement.setNull(4, java.sql.Types.INTEGER);
                else statement.setInt(4, id);
                try (var rows = statement.executeQuery()) {
                    var leaders = new ArrayList<DashboardData.Ranking>();
                    Standing personal = new Standing(0, 0);
                    while (rows.next()) {
                        String playerId = Integer.toString(rows.getInt(3));
                        long score = rows.getLong(2);
                        int place = rows.getInt(4);
                        if (playerId.equals(player.playerId())) personal = new Standing(place, score);
                        if (rows.getInt(6) > 20) continue;
                        var date = rows.getTimestamp(5, utcCalendar()).toInstant()
                                .atZone(java.time.ZoneId.systemDefault()).toLocalDate();
                        leaders.add(new DashboardData.Ranking(place, rows.getString(1),
                                mode.gameId, mode.label, score, date, playerId));
                    }
                    return new PeriodRankings(List.copyOf(leaders), personal);
                }
            } catch (SQLException failure) {
                throw new CompletionException(failure);
            }
        }, WORKER);
    }

    public static CompletableFuture<Map<ArcadeMode, Integer>> personalRecords(GameResult.Player player) {
        return withAccount(player, (connection, id) -> {
            var columns = new java.util.HashSet<String>();
            try (var statement = connection.prepareStatement(
                    "SELECT name FROM sys.columns WHERE object_id = OBJECT_ID(N'dbo.player')")) {
                statement.setQueryTimeout(10);
                try (var rows = statement.executeQuery()) {
                    while (rows.next()) columns.add(rows.getString(1));
                }
            }
            var modes = Arrays.stream(ArcadeMode.values()).filter(mode -> columns.contains(mode.column)).toList();
            if (modes.isEmpty()) throw new SQLException("No arcade score columns available");
            String selection = String.join(", ", modes.stream().map(ArcadeMode::column).toList());
            var records = new EnumMap<ArcadeMode, Integer>(ArcadeMode.class);
            try (var statement = connection.prepareStatement("SELECT " + selection + " FROM dbo.player WHERE id = ?")) {
                statement.setQueryTimeout(10);
                statement.setInt(1, id);
                try (var row = statement.executeQuery()) {
                    if (!row.next()) throw new SQLException("The verified player row no longer exists");
                    for (int i = 0; i < modes.size(); i++) records.put(modes.get(i), row.getInt(i + 1));
                }
            }
            return Map.copyOf(records);
        });
    }

    public record Standing(int rank, long score) {}

    public static CompletableFuture<Standing> standing(GameResult.Player player, ArcadeMode mode) {
        return withAccount(player, (connection, id) -> {
            String column = mode.column;
            String sql = "SELECT COALESCE(p." + column + ", 0), CASE WHEN p." + column
                    + " > 0 THEN (SELECT COUNT(*) + 1 FROM dbo.player s WHERE s." + column
                    + " > p." + column + ") ELSE 0 END FROM dbo.player p WHERE p.id = ?";
            try (var statement = connection.prepareStatement(sql)) {
                statement.setQueryTimeout(10);
                statement.setInt(1, id);
                try (var row = statement.executeQuery()) {
                    if (!row.next()) throw new SQLException("The verified player row no longer exists");
                    return new Standing(row.getInt(2), row.getInt(1));
                }
            }
        });
    }

    public static CompletableFuture<Void> saveHistory(GameResult result) {
        ArcadeMode.forRun(result.gameId(), result.mode());
        if (!result.eligibleScore() || databaseId(result.player()) == null) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Verified completed run required"));
        }
        return withAccount(result.player(), (connection, id) -> {
            String sql = """
                    INSERT INTO dbo.game_results (run_id, player_id, game_id, game_mode, final_score,
                        highest_level, completed_levels, outcome, duration_ms, completed_at, metrics)
                    SELECT ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?
                    WHERE NOT EXISTS (
                        SELECT 1 FROM dbo.game_results WITH (UPDLOCK, HOLDLOCK)
                        WHERE run_id = ? AND player_id = ?
                    )
                    """;
            try (var statement = connection.prepareStatement(sql)) {
                statement.setQueryTimeout(10);
                String runId = result.runId().toString();
                statement.setString(1, runId);
                statement.setInt(2, id);
                statement.setString(3, result.gameId());
                statement.setString(4, result.mode());
                statement.setLong(5, result.finalScore());
                statement.setInt(6, result.highestLevel());
                statement.setInt(7, result.completedLevels());
                statement.setString(8, result.outcome().name());
                statement.setLong(9, result.duration().toMillis());
                statement.setTimestamp(10, java.sql.Timestamp.from(result.completedAt()), utcCalendar());
                statement.setString(11, result.metricsJson());
                statement.setString(12, runId);
                statement.setInt(13, id);
                statement.executeUpdate();
            }
            return null;
        });
    }

    public static CompletableFuture<List<GameResult>> history(GameResult.Player player) {
        return withAccount(player, (connection, id) -> {
            String sql = """
                    SELECT run_id, game_id, game_mode, final_score, highest_level, completed_levels,
                        outcome, duration_ms, completed_at, metrics
                    FROM dbo.game_results WHERE player_id = ? ORDER BY completed_at DESC, run_id
                    """;
            try (var statement = connection.prepareStatement(sql)) {
                statement.setQueryTimeout(10);
                statement.setInt(1, id);
                try (var rows = statement.executeQuery()) {
                    var results = new ArrayList<GameResult>();
                    while (rows.next()) {
                        String game = rows.getString(2);
                        if (ArcadeMode.forGame(game).isEmpty()) continue;
                        var definition = edu.farmingdale.csc311capstone.dashboard.GameCatalog.byId(game);
                        var date = rows.getTimestamp(9, utcCalendar());
                        results.add(new GameResult(java.util.UUID.fromString(rows.getString(1)), player,
                                game, definition.title(), rows.getString(3), rows.getLong(4),
                                rows.getInt(5), rows.getInt(6), GameResult.Outcome.valueOf(rows.getString(7)),
                                java.time.Duration.ofMillis(rows.getLong(8)), date.toInstant(), GameResult.readMetrics(rows.getString(10))));
                    }
                    return List.copyOf(results);
                }
            }
        });
    }

    private static java.util.Calendar utcCalendar() {
        return java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
    }

    @FunctionalInterface
    private interface AccountQuery<T> {
        T run(Connection connection, int id) throws SQLException;
    }

    private static <T> CompletableFuture<T> withAccount(GameResult.Player player, AccountQuery<T> query) {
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
        if (Arrays.stream(ArcadeMode.values()).noneMatch(mode -> mode.column.equals(column))) {
            throw new IllegalArgumentException("Not an arcade high-score column");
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
