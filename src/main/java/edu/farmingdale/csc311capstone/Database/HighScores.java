package edu.farmingdale.csc311capstone.Database;

import com.fasterxml.jackson.core.type.TypeReference;
import edu.farmingdale.csc311capstone.GameResult;
import edu.farmingdale.csc311capstone.dashboard.DashboardData;
import edu.farmingdale.csc311capstone.dashboard.GameCatalog;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** Arcade modes and the desktop adapter for online records. */
public final class HighScores {
    private static final System.Logger LOG = System.getLogger(HighScores.class.getName());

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
        TETRIS_MARATHON("tetris", "MARATHON", "Marathon", "tetris_h6"),
        TETRIS_BLITZ("tetris", "BLITZ", "Blitz", "tetris_hl"),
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

        public boolean lowerIsBetter() { return this == TETRIS_BLITZ; }
        public boolean requiresVictory() { return this == TETRIS_BLITZ || this == TETRIS_MARATHON; }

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

    private record Saved(int best) {}
    private record Run(UUID runId, ArcadeMode mode, long finalScore, int highestLevel, int completedLevels,
                       GameResult.Outcome outcome, long durationMs, String completedAt,
                       Map<GameResult.Metric, Long> metrics, boolean eligible) {
        GameResult resultFor(GameResult.Player player) {
            return new GameResult(runId, player, mode.gameId(), GameCatalog.byId(mode.gameId()).title(), mode.mode(),
                    finalScore, highestLevel, completedLevels, outcome, Duration.ofMillis(durationMs),
                    Instant.parse(completedAt), metrics);
        }
    }
    private record Statistics(long runs, long wins, long losses, long playtimeMs, int highestLevel, List<Run> history) {}
    private record ApiRanking(int rank, String username, String gameId, String mode, long score, String achievedOn,
                              String playerId) {
        DashboardData.Ranking display() {
            return new DashboardData.Ranking(rank, username, gameId, mode, score,
                    achievedOn == null ? null : LocalDate.parse(achievedOn), playerId);
        }
    }
    private record Rankings(List<ApiRanking> leaders, Standing personal) {
        PeriodRankings display() {
            return new PeriodRankings(leaders.stream().map(ApiRanking::display).toList(), personal);
        }
    }
    public record Standing(int rank, long score) {}
    public record PeriodRankings(List<DashboardData.Ranking> leaders, Standing personal) {}

    private HighScores() {}

    public static CompletableFuture<Integer> best(GameResult.Player player, ArcadeMode mode) {
        return ArcadeApi.get("/high-scores/" + mode.name(), player, new TypeReference<Saved>() {})
                .thenApply(Saved::best);
    }

    public static CompletableFuture<Integer> personalBest(GameResult.Player player, ArcadeMode mode) {
        return player.identity() == GameResult.Identity.VERIFIED
                ? best(player, mode) : CompletableFuture.completedFuture(0);
    }

    public static CompletableFuture<Integer> submit(GameResult result, ArcadeMode mode) {
        if (result.player().identity() != GameResult.Identity.VERIFIED || !result.eligibleScore()
                || !mode.gameId().equals(result.gameId()) || !mode.mode().equals(result.mode())) {
            return CompletableFuture.failedFuture(new IllegalArgumentException("Verified eligible run required"));
        }
        var run = new Run(result.runId(), mode, result.finalScore(), result.highestLevel(), result.completedLevels(),
                result.outcome(), result.duration().toMillis(), result.completedAt().toString(), result.metrics(), true);
        var submission = ArcadeApi.post("/results", run, result.player(), new TypeReference<Saved>() {})
                .thenApply(Saved::best);
        if (mode != ArcadeMode.TETRIS_BLITZ) return submission;
        return submission.whenComplete((best, failure) -> {
            if (failure == null) return;
            int status = ArcadeApi.status(failure);
            Throwable cause = failure;
            while (cause instanceof CompletionException && cause.getCause() != null) {
                cause = cause.getCause();
            }
            String reason = status == 0 ? cause.getClass().getSimpleName() : "HTTP " + status;
            LOG.log(System.Logger.Level.WARNING, "Tetris Blitz {0} result submission failed ({1})",
                    result.outcome(), reason);
        });
    }

    public static CompletableFuture<Map<ArcadeMode, Integer>> personalRecords(GameResult.Player player) {
        return ArcadeApi.get("/high-scores?expandedModes=true", player, new TypeReference<>() {});
    }

    public static CompletableFuture<Standing> standing(GameResult.Player player, ArcadeMode mode) {
        return ArcadeApi.get("/high-scores/" + mode.name() + "/standing", player, new TypeReference<>() {});
    }

    public static CompletableFuture<List<GameResult>> history(GameResult.Player player) {
        return ArcadeApi.get("/statistics?expandedModes=true", player, new TypeReference<Statistics>() {})
                .thenApply(response -> response.history().stream().map(run -> run.resultFor(player)).toList());
    }

    public static CompletableFuture<List<DashboardData.Ranking>> leaderboard(ArcadeMode mode) {
        return leaderboardRequest(mode, null, null).thenApply(PeriodRankings::leaders);
    }

    public static CompletableFuture<PeriodRankings> leaderboardSince(
            ArcadeMode mode, Instant since, GameResult.Player player) {
        return leaderboardRequest(mode, since, player);
    }

    private static CompletableFuture<PeriodRankings> leaderboardRequest(
            ArcadeMode mode, Instant since, GameResult.Player player) {
        String path = "/leaderboards?mode=" + mode.name();
        if (since != null) path += "&since=" + since;
        return ArcadeApi.get(path, player, new TypeReference<Rankings>() {}).thenApply(Rankings::display);
    }

    public static CompletableFuture<Boolean> supportsDatedRankings() {
        return ArcadeApi.get("/leaderboards/dated", null, new TypeReference<Boolean>() {})
                .exceptionally(failure -> false);
    }
}
