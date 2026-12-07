package edu.farmingdale.csc311capstone.dashboard;

import java.time.*;
import java.util.*;

/** Immutable presentation data for the arcade shell. */
public record DashboardData(
        Optional<Player> player,
        List<Match> history,
        List<Ranking> rankings,
        boolean historyAvailable,
        boolean rankingsAvailable) {
    public DashboardData {
        player = Objects.requireNonNull(player);
        history = List.copyOf(history);
        rankings = List.copyOf(rankings);
    }

    public static DashboardData unavailable() {
        return new DashboardData(Optional.empty(), List.of(), List.of(), false, false);
    }

    public record Player(String displayName, String username, LocalDate memberSince, String bio) {}

    public record Match(
            String gameId,
            String mode,
            long score,
            String outcome,
            Duration duration,
            Instant playedAt,
            int highestLevel,
            int completedLevels) {
        public Match(String gameId, String mode, long score, String outcome, Duration duration, Instant playedAt) {
            this(gameId, mode, score, outcome, duration, playedAt, 0, 0);
        }
    }

    public record Ranking(
            int rank, String username, String gameId, String mode, long score, LocalDate date, String playerId) {
        public Ranking(int rank, String username, String gameId, String mode, long score, LocalDate date) {
            this(rank, username, gameId, mode, score, date, null);
        }
    }
}
