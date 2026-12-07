package edu.farmingdale.csc311capstone.dashboard;

import edu.farmingdale.csc311capstone.Database.HighScores.ArcadeMode;

import java.time.Duration;
import java.util.Locale;

public final class DisplayFormats {
    private DisplayFormats() {}

    public static String number(long value) {
        return String.format(Locale.US, "%,d", value);
    }

    public static String recordValue(ArcadeMode mode, long value) {
        return recordValue(mode.gameId(), mode.mode(), value);
    }

    public static String recordValue(String game, String mode, long value) {
        if ("tetris".equals(game) && "blitz".equalsIgnoreCase(mode)) {
            return value > 0 ? preciseDuration(Duration.ofSeconds(value)) : "—";
        }
        return number(value);
    }

    public static String duration(Duration duration) {
        if (duration == null) return "—";
        long minutes = Math.max(0, duration.toMinutes());
        return minutes >= 60 ? minutes / 60 + "h " + minutes % 60 + "m" : minutes + "m";
    }

    public static String preciseDuration(Duration duration) {
        if (duration == null) return "—";
        long minutes = Math.max(0, duration.toMinutes());
        if (minutes >= 60) return duration(duration);
        long seconds = Math.max(0, duration.toSeconds()) % 60;
        return minutes == 0 ? seconds + "s" : minutes + "m " + seconds + "s";
    }

    public static String outcome(String value) {
        return value == null || value.isBlank() ? "Completed" : value;
    }
}
