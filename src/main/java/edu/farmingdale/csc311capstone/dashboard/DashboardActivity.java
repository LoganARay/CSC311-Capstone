package edu.farmingdale.csc311capstone.dashboard;

import edu.farmingdale.csc311capstone.GameResult;
import edu.farmingdale.csc311capstone.Database.HighScores.ArcadeMode;
import javafx.scene.Node;

import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

final class DashboardActivity {
    static final String ONLINE_WITH_ABANDONED = "Online history plus abandoned runs from this device";
    static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, yyyy")
            .withZone(ZoneId.systemDefault());

    private DashboardActivity() {}

    static Map<String, Long> plays(List<GameResult> runs) {
        return runs.stream().collect(Collectors.groupingBy(GameResult::gameName, TreeMap::new, Collectors.counting()));
    }

    static boolean historyAvailable(String status) {
        return status.equals("Online history") || status.equals(ONLINE_WITH_ABANDONED)
                || status.equals("Guest history on this device");
    }

    static String mostPlayed(List<GameResult> runs) {
        return plays(runs).entrySet().stream().max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey).orElse("—");
    }

    static Duration playtime(List<GameResult> runs) {
        return runs.stream().map(GameResult::duration).reduce(Duration.ZERO, Duration::plus);
    }

    static String modeLabel(String game, String mode) {
        return ArcadeMode.forGame(game).stream().filter(item -> item.mode().equals(mode)).findFirst()
                .map(ArcadeMode::toString).orElse(mode);
    }

    static List<Node> recent(List<GameResult> runs, String message) {
        if (runs.isEmpty()) return List.of(Ui.empty("clock", "Recent activity", message));
        return runs.stream().sorted(Comparator.comparing(GameResult::completedAt).reversed()).limit(5)
                .<Node>map(run -> Ui.card(null, Ui.label(run.gameName() + " · " + modeLabel(run.gameId(), run.mode()),
                                "secondary"),
                        Ui.label((run.eligibleScore() ? DisplayFormats.recordValue(run.gameId(), run.mode(), run.finalScore()) : "—")
                                + " · " + run.outcome() + " · "
                                + DATE.format(run.completedAt()), "small,muted"))).toList();
    }
}
