package edu.farmingdale.arcade;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class ArcadeData {
    private ArcadeData() {}

    record Account(int id, String username, boolean developer) {}
    record Login(@NotBlank @Size(max = 20) String username,
                 @NotBlank @Size(max = 72) String password) {
        @Override public String toString() { return "Login[redacted]"; }
    }
    record Session(String token, Instant expiresAt, Account account) {
        @Override public String toString() { return "Session[redacted]"; }
    }

    enum Outcome { VICTORY, DEFEAT, DRAW, TIMEOUT, ABANDONED }
    enum Metric {
        OPPONENT_POINTS, PADDLE_HITS, LONGEST_RALLY, GHOST_CAPTURES, PELLETS,
        POWER_PELLETS, TETRIS_LINES, HANDS_WON, HANDS_LOST
    }
    record Run(@NotNull UUID runId, @NotNull ArcadeMode mode, @PositiveOrZero long finalScore,
               @Positive int highestLevel, @PositiveOrZero int completedLevels, @NotNull Outcome outcome,
               @PositiveOrZero long durationMs, @NotNull Instant completedAt,
               @NotNull @Size(max = 9) Map<Metric, @NotNull @PositiveOrZero Long> metrics,
               @NotNull Boolean eligible) {}
    record Saved(int best) {}
    record Ranking(int rank, String username, String gameId, String mode, long score, LocalDate achievedOn,
                   String playerId) {}
    record Standing(int rank, long score) {}
    record Rankings(List<Ranking> leaders, Standing personal) {}
    record Statistics(long runs, long wins, long losses, long playtimeMs, int highestLevel,
                      List<Run> history) {}
}
