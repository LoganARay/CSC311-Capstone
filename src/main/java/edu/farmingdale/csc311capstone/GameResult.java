package edu.farmingdale.csc311capstone;

import edu.farmingdale.csc311capstone.dashboard.DashboardData;
import java.time.*;
import java.util.Objects;
import java.util.UUID;

/** A completed run, independent of its local or future SQL storage. */
public record GameResult(UUID runId, Player player, String gameId, String gameName, String mode,
                         long finalScore, int highestLevel, int completedLevels, Outcome outcome,
                         Duration duration, Instant completedAt) {
    public enum Outcome { VICTORY, DEFEAT, TIMEOUT, ABANDONED }
    public enum Identity { GUEST, VERIFIED, UNRESOLVED }

    public record Player(Identity identity, String playerId, String username) {
        public Player {
            Objects.requireNonNull(identity);
            if (identity == Identity.GUEST) {
                if (playerId != null || username != null) throw new IllegalArgumentException("Guests have no account identity");
            } else {
                if (username == null || username.isBlank()) throw new IllegalArgumentException("Account name required");
                if (identity == Identity.VERIFIED && (playerId == null || playerId.isBlank()))
                    throw new IllegalArgumentException("Verified database player ID required");
                if (identity == Identity.UNRESOLVED && playerId != null)
                    throw new IllegalArgumentException("Unresolved accounts cannot claim a player ID");
            }
        }
        public static Player guest() { return new Player(Identity.GUEST, null, null); }
        public static Player unresolved(String username) { return new Player(Identity.UNRESOLVED, null, username); }
        public boolean sameOwner(Player other) {
            if (other == null || identity != other.identity) return false;
            return switch (identity) {
                case GUEST -> true;
                case VERIFIED -> playerId.equals(other.playerId);
                case UNRESOLVED -> username.equals(other.username);
            };
        }
    }

    public GameResult {
        Objects.requireNonNull(runId); Objects.requireNonNull(player); Objects.requireNonNull(outcome);
        Objects.requireNonNull(duration); Objects.requireNonNull(completedAt);
        if (gameId == null || gameId.isBlank() || gameName == null || gameName.isBlank() || mode == null || mode.isBlank())
            throw new IllegalArgumentException("Game and mode required");
        if (finalScore < 0 || highestLevel < 1 || completedLevels < 0 || completedLevels > highestLevel || duration.isNegative())
            throw new IllegalArgumentException("Invalid run result");
    }
    public String playerId() { return player.playerId(); }
    public boolean eligibleCompletionTime() { return outcome == Outcome.VICTORY && completedLevels > 0 && !duration.isZero(); }
    public boolean eligibleScore() { return outcome != Outcome.ABANDONED; }
    public DashboardData.Match toDashboardMatch() {
        return new DashboardData.Match(gameId, mode, finalScore, outcome.name(), duration, completedAt);
    }
    public DashboardData.Ranking toDashboardRanking(int rank) {
        if (player.identity() != Identity.VERIFIED || !eligibleScore())
            throw new IllegalStateException("Eligible result and verified player required for rankings");
        return new DashboardData.Ranking(rank, player.username(), gameId, mode, finalScore, completedAt.atZone(ZoneOffset.UTC).toLocalDate());
    }
}
