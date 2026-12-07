package edu.farmingdale.arcade;

import edu.farmingdale.arcade.ArcadeData.Metric;
import edu.farmingdale.arcade.ArcadeData.Outcome;
import edu.farmingdale.arcade.ArcadeData.Ranking;
import edu.farmingdale.arcade.ArcadeData.Rankings;
import edu.farmingdale.arcade.ArcadeData.Run;
import edu.farmingdale.arcade.ArcadeData.Standing;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Calendar;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Repository
class ArcadeStore {
    private static final String SCORE_COLUMNS =
            String.join(", ", Arrays.stream(ArcadeMode.values()).map(ArcadeMode::column).toList());
    private static final String RUN_COLUMNS = """
            run_id, game_id, game_mode, final_score, highest_level, completed_levels, outcome,
            duration_ms, completed_at, metrics
            """;
    private static final TypeReference<Map<Metric, Long>> METRICS = new TypeReference<>() {};

    private final JdbcTemplate jdbc;
    private final JsonMapper json;

    ArcadeStore(JdbcTemplate jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    void verifySchema() {
        jdbc.query("SELECT TOP (0) id, username, passW, password_bcrypt, " + SCORE_COLUMNS
                + " FROM dbo.player", row -> {});
        jdbc.query("SELECT TOP (0) player_id, " + RUN_COLUMNS + " FROM dbo.game_results", row -> {});
    }

    Map<ArcadeMode, Integer> records(int id) {
        return jdbc.queryForObject("SELECT " + SCORE_COLUMNS + " FROM dbo.player WHERE id = ?", (row, i) -> {
            var values = new EnumMap<ArcadeMode, Integer>(ArcadeMode.class);
            for (ArcadeMode mode : ArcadeMode.values()) values.put(mode, row.getInt(mode.column()));
            return values;
        }, id);
    }

    int best(int id, ArcadeMode mode) {
        return jdbc.queryForObject("SELECT COALESCE(" + mode.column() + ", 0) FROM dbo.player WHERE id = ?",
                Integer.class, id);
    }

    @Transactional
    public int submit(int id, Run run) {
        if (!Boolean.TRUE.equals(run.eligible()) || run.outcome() == Outcome.ABANDONED
                || run.completedLevels() > run.highestLevel() || run.completedAt().isBefore(Instant.EPOCH)
                || run.completedAt().isAfter(Instant.now().plus(5, ChronoUnit.MINUTES))
                || (run.mode().lowerIsBetter() && run.finalScore() != blitzScore(run))) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY);
        }
        int inserted = jdbc.update(connection -> {
            var statement = connection.prepareStatement("""
                    INSERT INTO dbo.game_results (run_id, player_id, game_id, game_mode, final_score,
                        highest_level, completed_levels, outcome, duration_ms, completed_at, metrics)
                    SELECT ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?
                    WHERE NOT EXISTS (
                        SELECT 1 FROM dbo.game_results WITH (UPDLOCK, HOLDLOCK) WHERE run_id = ?
                    )
                    """);
            String runId = run.runId().toString();
            statement.setString(1, runId);
            statement.setInt(2, id);
            statement.setString(3, run.mode().gameId());
            statement.setString(4, run.mode().mode());
            statement.setLong(5, run.finalScore());
            statement.setInt(6, run.highestLevel());
            statement.setInt(7, run.completedLevels());
            statement.setString(8, run.outcome().name());
            statement.setLong(9, run.durationMs());
            statement.setTimestamp(10, Timestamp.from(run.completedAt()), utc());
            statement.setString(11, json.writeValueAsString(run.metrics()));
            statement.setString(12, runId);
            return statement;
        });
        if (inserted == 0) {
            Integer matchingRun = jdbc.queryForObject("""
                    SELECT COUNT(*) FROM dbo.game_results
                    WHERE run_id = ? AND player_id = ? AND game_id = ? AND game_mode = ?
                    """, Integer.class, run.runId().toString(), id, run.mode().gameId(), run.mode().mode());
            if (matchingRun == 0) throw new ResponseStatusException(HttpStatus.CONFLICT);
            return best(id, run.mode());
        }
        int score = (int) Math.min(Integer.MAX_VALUE, run.finalScore());
        if (score > 0 && (!run.mode().requiresVictory() || run.outcome() == Outcome.VICTORY)) {
            String column = run.mode().column();
            String better = run.mode().lowerIsBetter() ? " > ?" : " < ?";
            jdbc.update("UPDATE dbo.player SET " + column + " = ? WHERE id = ? AND (COALESCE("
                    + column + ", 0) <= 0 OR " + column + better + ")", score, id, score);
        }
        return best(id, run.mode());
    }

    private static long blitzScore(Run run) {
        return run.outcome() == Outcome.VICTORY ? Math.max(1, run.durationMs() / 1000) : 0;
    }

    List<Run> history(int id, boolean recentOnly) {
        String limit = recentOnly ? "TOP (20) " : "";
        return jdbc.query("SELECT " + limit + RUN_COLUMNS
                + " FROM dbo.game_results WHERE player_id = ? ORDER BY completed_at DESC, run_id", (row, i) -> {
            var mode = ArcadeMode.forRun(row.getString("game_id"), row.getString("game_mode"));
            return new Run(UUID.fromString(row.getString("run_id")), mode, row.getLong("final_score"),
                    row.getInt("highest_level"), row.getInt("completed_levels"),
                    Outcome.valueOf(row.getString("outcome")), row.getLong("duration_ms"),
                    row.getTimestamp("completed_at", utc()).toInstant(), json.readValue(row.getString("metrics"), METRICS),
                    true);
        }, id);
    }

    Standing standing(int id, ArcadeMode mode) {
        String column = mode.column();
        String better = mode.lowerIsBetter() ? " < " : " > ";
        String sql = "SELECT COALESCE(p." + column + ", 0), CASE WHEN p." + column
                + " > 0 THEN (SELECT COUNT(*) + 1 FROM dbo.player s WHERE s." + column
                + " > 0 AND s." + column + better + "p." + column + ") ELSE 0 END FROM dbo.player p WHERE p.id = ?";
        return jdbc.queryForObject(sql, (row, i) -> new Standing(row.getInt(2), row.getLong(1)), id);
    }

    Rankings leaderboard(ArcadeMode mode, Integer id, Instant since) {
        if (since != null) return datedLeaderboard(mode, id, since);
        String column = mode.column();
        String order = mode.lowerIsBetter() ? " ASC" : " DESC";
        String sql = "SELECT TOP (20) username, " + column + ", id, RANK() OVER (ORDER BY "
                + column + order + ") FROM dbo.player WHERE " + column + " > 0 ORDER BY " + column + order + ", id";
        List<Ranking> rows = jdbc.query(sql, (row, i) -> new Ranking(row.getInt(4), row.getString(1),
                mode.gameId(), mode.label(), row.getLong(2), null, Integer.toString(row.getInt(3))));
        return new Rankings(rows, id == null ? new Standing(0, 0) : standing(id, mode));
    }

    private Rankings datedLeaderboard(ArcadeMode mode, Integer id, Instant since) {
        String order = mode.lowerIsBetter() ? "ASC" : "DESC";
        String outcome = mode.requiresVictory() ? " AND outcome = 'VICTORY'" : "";
        String sql = """
                WITH eligible AS (
                    SELECT player_id, final_score, completed_at,
                           ROW_NUMBER() OVER (PARTITION BY player_id
                               ORDER BY final_score %s, completed_at DESC, run_id) AS account_row
                    FROM dbo.game_results
                    WHERE game_id = ? AND game_mode = ? AND completed_at >= ? AND final_score > 0%s
                ), ranked AS (
                    SELECT player_id, final_score, completed_at,
                           RANK() OVER (ORDER BY final_score %s) AS place,
                           ROW_NUMBER() OVER (ORDER BY final_score %s, player_id) AS display_row
                    FROM eligible WHERE account_row = 1
                )
                SELECT p.username, r.final_score, r.player_id, r.place, r.completed_at, r.display_row
                FROM ranked r JOIN dbo.player p ON p.id = r.player_id
                WHERE r.display_row <= 20 OR r.player_id = ?
                ORDER BY r.display_row
                """.formatted(order, outcome, order, order);
        record Row(Ranking ranking, boolean top) {}
        List<Row> rows = jdbc.query(connection -> {
            var statement = connection.prepareStatement(sql);
            statement.setString(1, mode.gameId());
            statement.setString(2, mode.mode());
            statement.setTimestamp(3, Timestamp.from(since), utc());
            if (id == null) statement.setNull(4, java.sql.Types.INTEGER);
            else statement.setInt(4, id);
            return statement;
        }, (row, i) -> new Row(new Ranking(row.getInt(4), row.getString(1), mode.gameId(), mode.label(),
                row.getLong(2), row.getTimestamp(5, utc()).toInstant().atOffset(ZoneOffset.UTC).toLocalDate(),
                Integer.toString(row.getInt(3))), row.getInt(6) <= 20));
        Standing personal = rows.stream().map(Row::ranking)
                .filter(ranking -> id != null && ranking.playerId().equals(id.toString()))
                .map(ranking -> new Standing(ranking.rank(), ranking.score())).findFirst().orElse(new Standing(0, 0));
        return new Rankings(rows.stream().filter(Row::top).map(Row::ranking).toList(), personal);
    }

    private static Calendar utc() {
        return Calendar.getInstance(TimeZone.getTimeZone("UTC"));
    }
}
