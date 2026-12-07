package edu.farmingdale.csc311capstone;

import edu.farmingdale.csc311capstone.dashboard.DashboardData;
import java.time.*;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;
import java.util.UUID;

/** A completed run, independent of its local or future SQL storage. */
public record GameResult(UUID runId, Player player, String gameId, String gameName, String mode,
                         long finalScore, int highestLevel, int completedLevels, Outcome outcome,
                         Duration duration, Instant completedAt, Map<Metric, Long> metrics) {
    public GameResult(UUID runId, Player player, String gameId, String gameName, String mode,
                      long finalScore, int highestLevel, int completedLevels, Outcome outcome,
                      Duration duration, Instant completedAt) {
        this(runId, player, gameId, gameName, mode, finalScore, highestLevel, completedLevels,
                outcome, duration, completedAt, Map.of());
    }

    public enum Metric {
        OPPONENT_POINTS("Opponent points"), PADDLE_HITS("Paddle hits"), LONGEST_RALLY("Longest rally"),
        GHOST_CAPTURES("Ghosts captured"), PELLETS("Pellets collected"), POWER_PELLETS("Power pellets"),
        TETRIS_LINES("Lines cleared"), HANDS_WON("Hands won"), HANDS_LOST("Hands lost");

        private final String label;
        Metric(String label) { this.label = label; }
        public String label() { return label; }
    }
    public enum Outcome { VICTORY, DEFEAT, DRAW, TIMEOUT, ABANDONED }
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
        metrics = Map.copyOf(metrics);
        if (metrics.values().stream().anyMatch(value -> value < 0)) throw new IllegalArgumentException("Invalid metric");
        if (gameId == null || gameId.isBlank() || gameName == null || gameName.isBlank() || mode == null || mode.isBlank())
            throw new IllegalArgumentException("Game and mode required");
        if (finalScore < 0 || highestLevel < 1 || completedLevels < 0 || completedLevels > highestLevel || duration.isNegative())
            throw new IllegalArgumentException("Invalid run result");
    }
    public String metricsJson() {
        var fields = new StringJoiner(",", "{", "}");
        metrics.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry ->
                fields.add("\"" + entry.getKey().name() + "\":" + entry.getValue()));
        return fields.toString();
    }

    /** The history codec accepts only flat, integral, allowlisted game metrics. */
    public static Map<Metric, Long> readMetrics(String json) {
        if (json == null || json.equals("{}")) return Map.of();
        if (!json.startsWith("{") || !json.endsWith("}")) throw new IllegalArgumentException("Invalid game metrics");
        Map<Metric, Long> metrics = new EnumMap<>(Metric.class);
        for (String field : json.substring(1, json.length() - 1).split(",")) {
            int separator = field.indexOf(':');
            String key = field.substring(0, separator).strip();
            if (!key.startsWith("\"") || !key.endsWith("\"")) throw new IllegalArgumentException("Invalid metric key");
            String name = key.substring(1, key.length() - 1);
            for (Metric metric : Metric.values()) {
                if (metric.name().equals(name)) metrics.put(metric, Long.parseLong(field.substring(separator + 1).strip()));
            }
        }
        return metrics;
    }

    public String playerId() { return player.playerId(); }
    public boolean eligibleCompletionTime() { return outcome == Outcome.VICTORY && !duration.isZero(); }
    public boolean eligibleScore() { return outcome != Outcome.ABANDONED; }
    public DashboardData.Match toDashboardMatch() {
        return new DashboardData.Match(gameId, mode, finalScore, outcome.name(), duration, completedAt, highestLevel, completedLevels);
    }
    public DashboardData.Ranking toDashboardRanking(int rank) {
        if (player.identity() != Identity.VERIFIED || !eligibleScore())
            throw new IllegalStateException("Eligible result and verified player required for rankings");
        return new DashboardData.Ranking(rank, player.username(), gameId, mode, finalScore, completedAt.atZone(ZoneOffset.UTC).toLocalDate());
    }
}
