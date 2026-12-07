package edu.farmingdale.csc311capstone;

import edu.farmingdale.csc311capstone.Database.HighScores.ArcadeMode;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Ownership, timing and one-time completion for a single game run. */
public final class ArcadeRun {
    private final UUID id = UUID.randomUUID();
    private final GameResult.Player player = ArcadeRecords.currentPlayer();
    private final long startedAt = System.nanoTime();
    private final ArcadeMode mode;
    private final String gameName;
    private boolean assisted;
    private boolean finished;

    public ArcadeRun(ArcadeMode mode, String gameName) {
        this.mode = mode;
        this.gameName = gameName;
    }

    public GameResult.Player player() { return player; }
    public ArcadeMode mode() { return mode; }
    public boolean assisted() { return assisted; }
    public void markAssisted() { assisted = true; }
    public Duration elapsed() { return Duration.ofNanos(System.nanoTime() - startedAt); }

    public CompletableFuture<ArcadeRecords.SavedScore> finish(
            long score, int reached, int completed, GameResult.Outcome outcome, Duration duration) {
        return finish(score, reached, completed, outcome, duration, Map.of());
    }

    public CompletableFuture<ArcadeRecords.SavedScore> finish(
            long score, int reached, int completed, GameResult.Outcome outcome, Duration duration,
            Map<GameResult.Metric, Long> metrics) {
        if (assisted || finished) {
            return CompletableFuture.completedFuture(new ArcadeRecords.SavedScore(OptionalInt.empty()));
        }
        finished = true;
        return ArcadeRecords.saveScore(new GameResult(id, player, mode.gameId(), gameName, mode.mode(),
                score, reached, completed, outcome, duration, Instant.now(), metrics));
    }
}
