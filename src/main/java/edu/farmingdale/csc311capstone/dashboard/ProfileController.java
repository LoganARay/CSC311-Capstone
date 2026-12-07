package edu.farmingdale.csc311capstone.dashboard;

import edu.farmingdale.csc311capstone.Database.HighScores.ArcadeMode;
import edu.farmingdale.csc311capstone.GameResult;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/** Account records and activity from the dashboard's authenticated history. */
public final class ProfileController extends PageController {
    private static final int RECENT_RUNS = 5;
    private static final int FAVORITES = 3;
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.US);

    @FXML private TilePane summary, recordsAndFavorites;
    @FXML private VBox recent;
    @FXML private Label avatar, playerName, playerHandle, playerDescription, memberSince;
    @FXML private Button accountAction;
    private VBox records;
    private VBox favorites;
    private Map<ArcadeMode, Integer> personal = Map.of();
    private String recordStatus = "";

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
        summary.widthProperty().addListener((o, a, b) -> Ui.sizeStats(summary, 180));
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

        loadActivity();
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

    @Override
    protected void showHistory(List<GameResult> runs, String status) {
        boolean available = DashboardActivity.historyAvailable(status);
        long wins = runs.stream().filter(run -> run.outcome() == GameResult.Outcome.VICTORY).count();
        summary.getChildren().setAll(
                Ui.stat("game", "Games played", available ? DisplayFormats.number(runs.size()) : "—", status),
                Ui.stat("clock", "Time played", available
                        ? DisplayFormats.preciseDuration(DashboardActivity.playtime(runs)) : "—", status),
                Ui.stat("star", "Personal bests", personal.isEmpty() ? "—" : DisplayFormats.number(
                        personal.values().stream().filter(value -> value > 0).count()), recordStatus),
                Ui.stat("trophy", "Wins", available ? DisplayFormats.number(wins) : "—", "Completed games"));
        Ui.sizeStats(summary, 180);
        drawFavorites(runs, available ? "Your most-played games will show here once you finish a game." : status);
        drawRecent(runs, available ? "Finished games will show here." : status);
    }

    @Override
    protected void showRecords(Map<ArcadeMode, Integer> personal, String status) {
        this.personal = personal;
        recordStatus = status;
        records.getChildren().setAll(Ui.label("PERSONAL RECORDS", "section-title"), Ui.label(status, "small,muted"));
        for (GameDefinition game : GameCatalog.GAMES) {
            for (ArcadeMode mode : ArcadeMode.forGame(game.id())) {
                Integer best = personal.get(mode);
                String value = best == null && !personal.isEmpty() ? "Unavailable"
                        : best != null && best > 0 ? DisplayFormats.recordValue(mode, best) : "—";
                String title = game.id().equals("moleminer") ? game.title() : game.title() + "  ·  " + mode;
                records.getChildren().add(recordRow(game, title, value));
            }
        }
        if (summary.getChildren().size() == 4) {
            summary.getChildren().set(2, Ui.stat("star", "Personal bests", personal.isEmpty() ? "—"
                    : DisplayFormats.number(personal.values().stream().filter(value -> value > 0).count()), status));
        }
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
    private void drawFavorites(List<GameResult> runs, String emptyMessage) {
        favorites.getChildren().setAll(Ui.label("FAVORITE GAMES", "section-title"));
        if (runs.isEmpty()) {
            favorites.getChildren().add(Ui.empty("game", "No favorites available",
                    emptyMessage));
            return;
        }
        runs.stream().collect(Collectors.groupingBy(GameResult::gameId)).entrySet().stream()
                .sorted(Comparator.comparingInt((Map.Entry<String, List<GameResult>> e) -> e.getValue().size())
                        .reversed().thenComparing(Map.Entry::getKey))
                .limit(FAVORITES)
                .forEach(entry -> favorites.getChildren().add(recordRow(GameCatalog.byId(entry.getKey()),
                        GameCatalog.byId(entry.getKey()).title(),
                        entry.getValue().size() + (entry.getValue().size() == 1 ? " play" : " plays")
                                + "  ·  " + DisplayFormats.preciseDuration(DashboardActivity.playtime(entry.getValue())))));
    }

    /** The last few finished runs. */
    private void drawRecent(List<GameResult> runs, String emptyMessage) {
        if (runs.isEmpty()) {
            recent.getChildren().setAll(Ui.empty("clock", "No recent activity",
                    emptyMessage));
            return;
        }
        recent.getChildren().setAll(runs.stream().limit(RECENT_RUNS).map(run -> {
            GameDefinition game = GameCatalog.byId(run.gameId());
            String when = WHEN.format(run.completedAt().atZone(ZoneId.systemDefault()));
            return recordRow(game, game.title() + "  ·  " + DashboardActivity.modeLabel(run.gameId(), run.mode()) + "  ·  "
                    + DisplayFormats.outcome(run.outcome().name()) + "  ·  " + when,
                    run.eligibleScore() ? DisplayFormats.number(run.finalScore()) : "—");
        }).toList());
    }

}
