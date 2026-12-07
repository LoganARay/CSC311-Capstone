package edu.farmingdale.csc311capstone.dashboard;

import edu.farmingdale.csc311capstone.ArcadeRecords;
import edu.farmingdale.csc311capstone.GameResult;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.util.List;
import java.util.function.Function;

public final class StatisticsController extends PageController {
    @FXML private TilePane summary, details, individualStats;
    @FXML private FlowPane filters, charts, individualFilters;
    @FXML private TableView<DashboardData.Match> history;
    private long historyRequest;
    private ComboBox<GameDefinition> individual;
    private List<GameResult> localRuns = List.of();   // this player's runs saved on this computer

    @FXML
    private void initialize() {
        Ui.statGrid(summary);
        ComboBox<GameDefinition> game = Ui.combo(GameCatalog.GAMES);
        game.getSelectionModel().select(GameCatalog.byId("pacman"));
        game.setId("statistics-game");
        ComboBox<String> period = Ui.combo(List.of("Last 7 days", "Last 30 days", "All time"));
        period.getSelectionModel().select(1);
        ComboBox<String> mode = Ui.combo(List.of("Modes unavailable"));
        mode.setDisable(true);
        filters.getChildren()
                .addAll(
                        game,
                        mode,
                        period,
                        Ui.label("Scores stay within each game’s scale.", "small,muted"));
        NumberAxis y = new NumberAxis();
        y.setLabel("Score");
        y.setForceZeroInRange(true);
        CategoryAxis x = new CategoryAxis();
        x.setLabel("Session date");
        AreaChart<String, Number> line = new AreaChart<>(x, y);
        line.setLegendVisible(false);
        line.setAnimated(false);
        line.setPrefHeight(235);
        line.setMinHeight(235);
        VBox linePanel =
                Ui.card(
                        "SCORE HISTORY",
                        new StackPane(
                                line,
                                Ui.empty(
                                        "stats",
                                        "No score history",
                                        "Session history is currently unavailable.")));
        Circle ring = new Circle(61, Color.TRANSPARENT);
        ring.setStroke(Color.web("#515a7a"));
        ring.setStrokeWidth(19);
        StackPane donut = new StackPane(ring, Ui.label("—\nGames", "secondary"));
        donut.setPrefHeight(155);
        VBox category =
                Ui.card(
                        "PLAYS BY CATEGORY",
                        donut,
                        Ui.label(
                                "No category totals available.",
                                "small,muted"));
        linePanel.setMinWidth(0);
        category.setMinWidth(0);
        charts.getChildren().addAll(linePanel, category);
        charts.widthProperty()
                .addListener(
                        (o, a, b) -> {
                            double w = b.doubleValue();
                            boolean wide = w >= 680;
                            linePanel.setPrefWidth(
                                    wide ? Math.floor((w - 24) * .64) : Math.floor(w));
                            category.setPrefWidth(
                                    wide ? Math.floor((w - 24) * .36) : Math.floor(w));
                        });
        details.getChildren()
                .addAll(
                        Ui.card(
                                "MOST-PLAYED GAMES",
                                Ui.empty(
                                        "game",
                                        "No play counts",
                                        "Play counts and playtime will appear with account"
                                            + " history.")),
                        Ui.card(
                                "PERSONAL RECORDS",
                                Ui.empty(
                                        "star",
                                        "No personal records",
                                        "Your best results will stay specific to each game and"
                                            + " mode.")));
        details.widthProperty().addListener((o, a, b) -> Ui.sizeTiles(details, 2, 320));
        individual = Ui.combo(GameCatalog.GAMES);
        individual.setId("individual-game");
        individual.getSelectionModel().selectFirst();
        individual.valueProperty().addListener((o, previous, selected) -> showIndividualStats());
        individualFilters.getChildren().add(individual);
        showIndividualStats();
        individualStats
                .widthProperty()
                .addListener((o, a, b) -> Ui.sizeStats(individualStats, 180));
        individualFilters
                .getChildren()
                .add(
                        Ui.label(
                                "Wins, losses and game-specific records appear when supported.",
                                "small,muted"));
        column("Game", 140, m -> GameCatalog.byId(m.gameId()).title());
        column("Mode", 120, DashboardData.Match::mode);
        column("Score", 90, m -> DisplayFormats.number(m.score()));
        column("Outcome", 110, m -> DisplayFormats.outcome(m.outcome()));
        column("Duration", 90, m -> DisplayFormats.duration(m.duration()));
        column("Date", 150, m -> m.playedAt().toString());
        history.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        history.setPlaceholder(
                Ui.label("No match history available.", "secondary"));
    }

    private void column(String title, int width, Function<DashboardData.Match, String> value) {
        TableColumn<DashboardData.Match, String> c = new TableColumn<>(title);
        c.setPrefWidth(width);
        if (title.equals("Score")) c.getStyleClass().add("score-cell");
        c.setCellValueFactory(r -> new ReadOnlyStringWrapper(value.apply(r.getValue())));
        history.getColumns().add(c);
    }

    @Override
    protected void onShown() {
        if (shell == null) return;
        var player = ArcadeRecords.currentPlayer();
        var snapshot = shell.data();
        long request = ++historyRequest;
        history.getItems().setAll(snapshot.historyAvailable() ? snapshot.history() : List.of());
        history.setPlaceholder(Ui.label("Loading run history on this device…", "secondary"));
        ArcadeRecords.results(player).whenComplete((runs, failure) -> Platform.runLater(() -> {
            if (request != historyRequest || !player.sameOwner(ArcadeRecords.currentPlayer())) return;
            if (failure == null) {
                // Keep any history supplied by the dashboard separate from the local-only games.
                var matches = new java.util.ArrayList<>(snapshot.historyAvailable() ? snapshot.history() : List.<DashboardData.Match>of());
                var supplied = java.util.Set.copyOf(matches);
                localRuns = runs;
                showIndividualStats();
                runs.stream().filter(run -> java.util.Set.of("bomberman", "breakout", "blackjack", "snake").contains(run.gameId()))
                        .map(GameResult::toDashboardMatch).filter(match -> !supplied.contains(match)).forEach(matches::add);
                matches.sort(java.util.Comparator.comparing(DashboardData.Match::playedAt).reversed());
                history.getItems().setAll(matches);
            }
            history.setPlaceholder(Ui.label(failure == null ? "No match history on this device."
                    : "Local history unavailable.", "secondary"));
        }));
    }

    @Override public void onHidden() {
        historyRequest++;
    }

    /** The boxes for the game picked under the individual game filter, from the runs on this computer. */
    private void showIndividualStats() {
        GameDefinition selected = individual.getValue();
        RunStats stats = selected == null ? null : RunStats.of(localRuns, selected.id());
        if (stats == null || stats.gamesPlayed() == 0) {
            String note = selected == null ? "Choose a game" : "No runs on this computer yet";
            individualStats.getChildren().setAll(
                    Ui.stat("game", "Games played", "0", note),
                    Ui.stat("star", "Best score", "—", "Game-specific record"),
                    Ui.stat("stats", "Average score", "—", "Across finished runs"),
                    Ui.stat("clock", "Total playtime", "—", note));
            Ui.sizeStats(individualStats, 180);
            return;
        }
        individualStats.getChildren().setAll(
                Ui.stat("game", "Games played", DisplayFormats.number(stats.gamesPlayed()), "On this computer"),
                Ui.stat("star", "Best score",
                        stats.bestScore().isPresent() ? DisplayFormats.number(stats.bestScore().getAsLong()) : "—",
                        "Best run, any mode"),
                Ui.stat("stats", "Average score",
                        stats.averageScore().isPresent()
                                ? DisplayFormats.number(Math.round(stats.averageScore().getAsDouble())) : "—",
                        "Across " + stats.scoredRuns() + (stats.scoredRuns() == 1 ? " finished run" : " finished runs")),
                Ui.stat("clock", "Total playtime", DisplayFormats.duration(stats.playtime()), "All runs"));
        Ui.sizeStats(individualStats, 180);
    }
}
