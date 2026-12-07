package edu.farmingdale.csc311capstone.dashboard;

import edu.farmingdale.csc311capstone.ArcadeRecords;
import edu.farmingdale.csc311capstone.GameResult;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * The Profile page. The name and handle come from the signed-in account; the numbers, records, favorites
 * and recent activity come from the runs saved on this device (ArcadeRecords) for that player.
 */
public final class ProfileController extends PageController {
    /** Games whose finished runs are saved through ArcadeRecords. */
    private static final Set<String> RECORDED_GAMES = Set.of("bomberman", "breakout", "invaders", "moleminer",
            "blackjack", "snake");
    private static final int RECENT_RUNS = 5;
    private static final int FAVORITES = 3;
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.US);

    @FXML private TilePane summary, recordsAndFavorites;
    @FXML private VBox recent;
    @FXML private Label avatar, playerName, playerHandle, playerDescription, memberSince;
    @FXML private Button accountAction;
    private VBox records;
    private VBox favorites;
    private long runsRequest;

    @FXML
    private void initialize() {
        Ui.statGrid(summary);
        records = Ui.card("PERSONAL RECORDS");
        records.setSpacing(4);
        favorites = Ui.card("FAVORITE GAMES");
        recordsAndFavorites.getChildren().addAll(records, favorites);
        recordsAndFavorites
                .widthProperty()
                .addListener((o, a, b) -> Ui.sizeTiles(recordsAndFavorites, 2, 320));
        showRuns(List.of());
    }

    @Override
    protected void onShown() {
        var player = shell.data().player();
        playerName.setText(player.map(DashboardData.Player::displayName).orElse("Guest player"));
        playerHandle.setText(player.map(p -> "@" + p.username()).orElse("Guest session"));
        playerDescription.setText(player.isPresent()
                ? "Manage your arcade session in Account Settings."
                : "Sign in to your Arcade account or keep playing as a guest.");
        avatar.setGraphic(Icons.player(player.isEmpty(), 6));
        var joined = player.map(DashboardData.Player::memberSince);
        memberSince.setText(joined.map(date -> "Member since " + date).orElse(""));
        memberSince.setVisible(joined.isPresent());
        memberSince.setManaged(joined.isPresent());
        accountAction.setText(player.isPresent() ? "Settings  →" : "Sign in  →");

        var owner = ArcadeRecords.currentPlayer();
        long request = ++runsRequest;
        ArcadeRecords.results(owner).whenComplete((loaded, failure) -> Platform.runLater(() -> {
            if (request != runsRequest || !owner.sameOwner(ArcadeRecords.currentPlayer())) return;
            showRuns(failure == null
                    ? loaded.stream().filter(run -> RECORDED_GAMES.contains(run.gameId())).toList()
                    : List.of());
        }));
    }

    @Override public void onHidden() {
        runsRequest++;
    }

    @FXML
    private void signIn() {
        if (shell.data().player().isPresent()) shell.showPage("Settings");
        else shell.openAccount();
    }

    @FXML
    private void history() {
        shell.showPage("Statistics");
    }

    // ------------------------------------------------------------------ filling in the page

    /** Fills in every part of the page from the player's saved runs (newest first). */
    private void showRuns(List<GameResult> runs) {
        drawSummary(runs);
        drawRecords(runs);
        drawFavorites(runs);
        drawRecent(runs);
    }

    /** The four numbers under the name: runs, time played, personal bests, wins. */
    private void drawSummary(List<GameResult> runs) {
        if (runs.isEmpty()) {
            Ui.statGrid(summary);
            return;
        }
        long bests = runs.stream().map(run -> run.gameId() + "/" + run.mode()).distinct().count();
        long wins = runs.stream().filter(run -> run.outcome() == GameResult.Outcome.VICTORY).count();
        summary.getChildren().setAll(
                Ui.stat("game", "Games played", DisplayFormats.number(runs.size()), "Runs saved on this device"),
                Ui.stat("clock", "Time played", playtime(total(runs)), "Across your arcade sessions"),
                Ui.stat("star", "Personal bests", DisplayFormats.number(bests), "One per game and mode played"),
                Ui.stat("trophy", "Wins", DisplayFormats.number(wins), "For games with win outcomes"));
        Ui.sizeStats(summary, 210);
    }

    /**
     * One row per game with its best score. A game played in more than one mode gets one row per mode,
     * since scores from different modes (like Planet Defense and Extermination) aren't comparable.
     */
    private void drawRecords(List<GameResult> runs) {
        records.getChildren().setAll(Ui.label("PERSONAL RECORDS", "section-title"));
        for (GameDefinition game : GameCatalog.GAMES) {
            Map<String, Long> bestByMode = runs.stream().filter(run -> run.gameId().equals(game.id()))
                    .collect(Collectors.toMap(GameResult::mode, GameResult::finalScore, Math::max, TreeMap::new));
            if (bestByMode.isEmpty()) {
                records.getChildren().add(recordRow(game, game.title(), "—"));
            } else {
                bestByMode.forEach((mode, best) -> records.getChildren().add(recordRow(game,
                        bestByMode.size() == 1 && game.id().equals("moleminer") ? game.title()
                                : game.title() + "  ·  " + mode,
                        DisplayFormats.number(best))));
            }
        }
        records.getChildren().add(Ui.label(runs.isEmpty()
                ? "Game and mode records will appear once you finish a game."
                : "Best score in each game and mode, from runs on this device.", "small,muted"));
    }

    private static HBox recordRow(GameDefinition game, String name, String value) {
        ArcadeArt art = new ArcadeArt(game.id());
        art.setPrefSize(52, 30);
        art.setMaxSize(52, 30);
        Label title = Ui.label(name, "secondary");
        title.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(title, Priority.ALWAYS);
        Label score = new Label(value);
        score.getStyleClass().add("score-cell");
        HBox row = Ui.row(art, title, score);
        row.getStyleClass().add("record-row");
        return row;
    }

    /** The games played the most, with how many runs and how long. */
    private void drawFavorites(List<GameResult> runs) {
        favorites.getChildren().setAll(Ui.label("FAVORITE GAMES", "section-title"));
        if (runs.isEmpty()) {
            favorites.getChildren().add(Ui.empty("game", "No favorites available",
                    "Your most-played games will show here once you finish a game."));
            return;
        }
        runs.stream().collect(Collectors.groupingBy(GameResult::gameId)).entrySet().stream()
                .sorted(Comparator.comparingInt((Map.Entry<String, List<GameResult>> e) -> e.getValue().size()).reversed())
                .limit(FAVORITES)
                .forEach(entry -> favorites.getChildren().add(recordRow(GameCatalog.byId(entry.getKey()),
                        GameCatalog.byId(entry.getKey()).title(),
                        entry.getValue().size() + (entry.getValue().size() == 1 ? " play" : " plays")
                                + "  ·  " + playtime(total(entry.getValue())))));
    }

    /** The last few finished runs. */
    private void drawRecent(List<GameResult> runs) {
        if (runs.isEmpty()) {
            recent.getChildren().setAll(Ui.empty("clock", "No recent activity",
                    "Finished games will show here."));
            return;
        }
        recent.getChildren().setAll(runs.stream().limit(RECENT_RUNS).map(run -> {
            GameDefinition game = GameCatalog.byId(run.gameId());
            String when = WHEN.format(run.completedAt().atZone(ZoneId.systemDefault()));
            return recordRow(game, game.title() + "  ·  " + run.mode() + "  ·  "
                    + DisplayFormats.outcome(run.outcome().name()) + "  ·  " + when,
                    DisplayFormats.number(run.finalScore()));
        }).toList());
    }

    // ------------------------------------------------------------------ helpers

    private static Duration total(List<GameResult> list) {
        return list.stream().map(GameResult::duration).reduce(Duration.ZERO, Duration::plus);
    }

    /** Like DisplayFormats.duration, but short games show seconds instead of "0m". */
    private static String playtime(Duration duration) {
        long seconds = Math.max(0, duration.toSeconds());
        if (seconds < 60) return seconds + "s";
        if (seconds < 3600) return seconds / 60 + "m " + seconds % 60 + "s";
        return DisplayFormats.duration(duration);
    }
}
