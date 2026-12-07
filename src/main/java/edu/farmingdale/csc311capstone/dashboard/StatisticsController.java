package edu.farmingdale.csc311capstone.dashboard;

import edu.farmingdale.csc311capstone.ArcadeRecords;
import edu.farmingdale.csc311capstone.GameResult;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The Statistics page. Everything on it comes from the runs saved on this device (ArcadeRecords) for the
 * signed-in player, so it covers the games that save their runs: Bomberman, Breakout, Space Invaders
 * (Planet Defense and Extermination) and Mole Miner.
 */
public final class StatisticsController extends PageController {
    /** Games whose finished runs are saved through ArcadeRecords. */
    private static final Set<String> RECORDED_GAMES = Set.of("bomberman", "breakout", "invaders", "moleminer",
            "blackjack", "snake");
    private static final String ALL_MODES = "All modes";
    /** Modes always listed for these games, even before they've been played. */
    private static final Map<String, List<String>> KNOWN_MODES = Map.of(
            "invaders", List.of("Planet Defense", "Extermination"),
            "moleminer", List.of("Classic"),
            "blackjack", java.util.Arrays.stream(edu.farmingdale.csc311capstone.BlackJack.BlackJackMechanics.Mode.values())
                    .map(edu.farmingdale.csc311capstone.BlackJack.BlackJackMechanics.Mode::displayName).toList(),
            "snake", java.util.Arrays.stream(edu.farmingdale.csc311capstone.Snake.SnakeMechanics.Mode.values())
                    .map(edu.farmingdale.csc311capstone.Snake.SnakeMechanics.Mode::displayName).toList());
    /** At most this many runs are drawn on the score chart (the newest ones). */
    private static final int CHART_POINTS = 30;
    private static final DateTimeFormatter CHART_DATE = DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.US);

    @FXML private TilePane summary, details, individualStats;
    @FXML private FlowPane filters, charts, individualFilters;
    @FXML private TableView<DashboardData.Match> history;
    private long historyRequest;

    // filled in by initialize() so onShown() can update them
    private ComboBox<GameDefinition> game;
    private ComboBox<String> mode;
    private ComboBox<String> period;
    private ComboBox<GameDefinition> individual;
    private ComboBox<String> individualMode;
    private AreaChart<String, Number> line;
    private VBox lineEmpty;
    private Label donutLabel;
    private VBox categoryList;
    private VBox mostPlayed;
    private VBox records;
    /** The signed-in player's saved runs, newest first. Empty until they load. */
    private List<GameResult> runs = List.of();
    private boolean updatingModes;
    private boolean pickedDefaultGame;

    @FXML
    private void initialize() {
        Ui.statGrid(summary);
        game = Ui.combo(GameCatalog.GAMES);
        game.getSelectionModel().select(GameCatalog.byId("pacman"));
        game.setId("statistics-game");
        period = Ui.combo(List.of("Last 7 days", "Last 30 days", "All time"));
        period.getSelectionModel().select(1);
        mode = Ui.combo(List.of("Modes unavailable"));
        mode.setDisable(true);
        game.valueProperty().addListener((o, a, b) -> refreshChart());
        mode.valueProperty().addListener((o, a, b) -> { if (!updatingModes) drawChart(); });
        period.valueProperty().addListener((o, a, b) -> drawChart());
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
        line = new AreaChart<>(x, y);
        line.setLegendVisible(false);
        line.setAnimated(false);
        line.setPrefHeight(235);
        line.setMinHeight(235);
        lineEmpty = Ui.empty("stats", "No score history", "Session history is currently unavailable.");
        VBox linePanel = Ui.card("SCORE HISTORY", new StackPane(line, lineEmpty));
        Circle ring = new Circle(61, Color.TRANSPARENT);
        ring.setStroke(Color.web("#515a7a"));
        ring.setStrokeWidth(19);
        donutLabel = Ui.label("—\nGames", "secondary");
        donutLabel.setAlignment(Pos.CENTER);
        donutLabel.setStyle("-fx-text-alignment: center;");
        StackPane donut = new StackPane(ring, donutLabel);
        donut.setPrefHeight(155);
        categoryList = new VBox(6, Ui.label("No category totals available.", "small,muted"));
        VBox category = Ui.card("PLAYS BY CATEGORY", donut, categoryList);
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
        mostPlayed = new VBox(8, Ui.empty("game", "No play counts",
                "Play counts and playtime will appear with account history."));
        records = new VBox(8, Ui.empty("star", "No personal records",
                "Your best results will stay specific to each game and mode."));
        details.getChildren().addAll(Ui.card("MOST-PLAYED GAMES", mostPlayed), Ui.card("PERSONAL RECORDS", records));
        details.widthProperty().addListener((o, a, b) -> Ui.sizeTiles(details, 2, 320));
        individual = Ui.combo(GameCatalog.GAMES);
        individual.setId("individual-game");
        individualMode = Ui.combo(List.of("Modes unavailable"));
        individualMode.setDisable(true);
        individual.valueProperty().addListener((o, a, b) -> refreshIndividual());
        individualMode.valueProperty().addListener((o, a, b) -> { if (!updatingModes) drawIndividual(); });
        individualFilters.getChildren().addAll(individual, individualMode);
        refreshIndividual();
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
        ArcadeRecords.results(player).whenComplete((loaded, failure) -> Platform.runLater(() -> {
            if (request != historyRequest || !player.sameOwner(ArcadeRecords.currentPlayer())) return;
            if (failure == null) {
                runs = loaded.stream().filter(run -> RECORDED_GAMES.contains(run.gameId())).toList();
                // Keep any history supplied by the dashboard separate from the local-only games.
                var matches = new java.util.ArrayList<>(snapshot.historyAvailable() ? snapshot.history() : List.<DashboardData.Match>of());
                var supplied = java.util.Set.copyOf(matches);
                runs.stream().map(GameResult::toDashboardMatch).filter(match -> !supplied.contains(match)).forEach(matches::add);
                matches.sort(java.util.Comparator.comparing(DashboardData.Match::playedAt).reversed());
                history.getItems().setAll(matches);
            } else {
                runs = List.of();
            }
            history.setPlaceholder(Ui.label(failure == null ? "No match history on this device."
                    : "Local history unavailable.", "secondary"));
            showStatistics();
        }));
    }

    @Override public void onHidden() {
        historyRequest++;
    }

    // ------------------------------------------------------------------ filling in the page

    /** Updates every part of the page from the loaded runs. */
    private void showStatistics() {
        if (!pickedDefaultGame && !runs.isEmpty()) {
            // Open on the game played most recently instead of one with no history.
            pickedDefaultGame = true;
            GameDefinition latest = GameCatalog.byId(runs.getFirst().gameId());
            game.setValue(latest);
            individual.setValue(latest);
        }
        drawSummary();
        refreshChart();
        drawCategories();
        drawMostPlayed();
        drawRecords();
        refreshIndividual();
    }

    /** The four numbers at the top: runs, time played, personal bests, wins. */
    private void drawSummary() {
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

    /** Refills the mode list for the chosen game, then redraws the chart. */
    private void refreshChart() {
        List<String> modes = modesOf(game.getValue());
        updatingModes = true;
        if (modes.isEmpty()) {
            mode.getItems().setAll("Modes unavailable");
            mode.getSelectionModel().selectFirst();
            mode.setDisable(true);
        } else {
            String keep = mode.getValue();
            List<String> items = new ArrayList<>();
            items.add(ALL_MODES);
            items.addAll(modes);
            mode.getItems().setAll(items);
            mode.setValue(items.contains(keep) ? keep : ALL_MODES);
            mode.setDisable(false);
        }
        updatingModes = false;
        drawChart();
    }

    /** Score of each run of the chosen game, mode and time period, oldest on the left. */
    private void drawChart() {
        if (line == null || game == null) return;
        String chosenMode = mode.isDisabled() ? null : mode.getValue();
        Instant since = switch (period.getValue() == null ? "" : period.getValue()) {
            case "Last 7 days" -> Instant.now().minus(Duration.ofDays(7));
            case "Last 30 days" -> Instant.now().minus(Duration.ofDays(30));
            default -> Instant.MIN;
        };
        List<GameResult> shown = gameRuns(game.getValue()).stream()
                .filter(run -> chosenMode == null || chosenMode.equals(ALL_MODES) || run.mode().equals(chosenMode))
                .filter(run -> run.completedAt().isAfter(since))
                .limit(CHART_POINTS)
                .sorted(Comparator.comparing(GameResult::completedAt))
                .toList();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        Set<String> used = new HashSet<>();
        for (GameResult run : shown) {
            String label = CHART_DATE.format(run.completedAt().atZone(ZoneId.systemDefault()));
            // Two runs in the same minute would share a spot on the axis, so number the extra ones.
            String unique = label;
            for (int n = 2; !used.add(unique); n++) unique = label + " (" + n + ")";
            series.getData().add(new XYChart.Data<>(unique, run.finalScore()));
        }
        line.getData().setAll(List.of(series));
        line.setVisible(!shown.isEmpty());
        lineEmpty.setVisible(shown.isEmpty());
        if (shown.isEmpty()) {
            ((Label) lineEmpty.getChildren().get(2)).setText(runs.isEmpty()
                    ? "Play a game while signed in and your scores will show here."
                    : "No runs of " + game.getValue().title() + " in this time period.");
        }
    }

    /** How many runs were played in each game category (Action, Arcade, ...). */
    private void drawCategories() {
        donutLabel.setText((runs.isEmpty() ? "—" : DisplayFormats.number(runs.size())) + "\nGames");
        if (runs.isEmpty()) {
            categoryList.getChildren().setAll(Ui.label("No category totals available.", "small,muted"));
            return;
        }
        Map<String, Long> byCategory = runs.stream().collect(Collectors.groupingBy(
                run -> GameCatalog.byId(run.gameId()).category(), TreeMap::new, Collectors.counting()));
        categoryList.getChildren().setAll(byCategory.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(entry -> statRow(entry.getKey(), DisplayFormats.number(entry.getValue())
                        + (entry.getValue() == 1 ? " play" : " plays")))
                .toList());
    }

    /** Games with the most runs, with how long they were played. */
    private void drawMostPlayed() {
        if (runs.isEmpty()) {
            mostPlayed.getChildren().setAll(Ui.empty("game", "No play counts",
                    "Play counts and playtime will appear once you finish a game."));
            return;
        }
        Map<String, List<GameResult>> byGame = runs.stream().collect(Collectors.groupingBy(GameResult::gameId));
        mostPlayed.getChildren().setAll(byGame.entrySet().stream()
                .sorted(Comparator.comparingInt((Map.Entry<String, List<GameResult>> e) -> e.getValue().size()).reversed())
                .limit(5)
                .map(entry -> statRow(GameCatalog.byId(entry.getKey()).title(),
                        entry.getValue().size() + (entry.getValue().size() == 1 ? " play" : " plays")
                                + "  ·  " + playtime(total(entry.getValue()))))
                .toList());
    }

    /** The best score for each game and mode. */
    private void drawRecords() {
        if (runs.isEmpty()) {
            records.getChildren().setAll(Ui.empty("star", "No personal records",
                    "Your best results will stay specific to each game and mode."));
            return;
        }
        Map<String, GameResult> best = new TreeMap<>();
        for (GameResult run : runs) {
            String key = GameCatalog.byId(run.gameId()).title() + "  ·  " + run.mode();
            best.merge(key, run, (a, b) -> b.finalScore() > a.finalScore() ? b : a);
        }
        records.getChildren().setAll(best.entrySet().stream()
                .map(entry -> statRow(entry.getKey(), DisplayFormats.number(entry.getValue().finalScore())))
                .toList());
    }

    /** Refills the mode list under GAME STATISTICS for the chosen game, then redraws its numbers. */
    private void refreshIndividual() {
        List<String> modes = modesOf(individual.getValue());
        updatingModes = true;
        if (modes.isEmpty()) {
            individualMode.getItems().setAll("Modes unavailable");
            individualMode.getSelectionModel().selectFirst();
            individualMode.setDisable(true);
        } else {
            String keep = individualMode.getValue();
            individualMode.getItems().setAll(modes);
            List<GameResult> played = gameRuns(individual.getValue());
            String latest = played.isEmpty() ? modes.getFirst() : played.getFirst().mode();
            individualMode.setValue(modes.contains(keep) ? keep : latest);
            individualMode.setDisable(false);
        }
        updatingModes = false;
        drawIndividual();
    }

    /**
     * The four numbers for the game and mode picked under GAME STATISTICS. Each mode is counted on its own,
     * since scores from different modes (like Planet Defense and Extermination) aren't comparable.
     */
    private void drawIndividual() {
        String pickedMode = individualMode == null || individualMode.isDisabled() ? null : individualMode.getValue();
        List<GameResult> picked = gameRuns(individual.getValue()).stream()
                .filter(run -> pickedMode == null || run.mode().equals(pickedMode)).toList();
        if (picked.isEmpty()) {
            boolean saves = individual.getValue() != null && RECORDED_GAMES.contains(individual.getValue().id());
            String note = saves ? "No runs yet" : "History unavailable";
            individualStats.getChildren().setAll(
                    Ui.stat("game", "Games played", saves ? "0" : "—", note),
                    Ui.stat("star", "Best score", "—", "Game-specific record"),
                    Ui.stat("stats", "Average score", "—", "Mode-specific, where meaningful"),
                    Ui.stat("clock", "Total playtime", "—", note));
        } else {
            long best = picked.stream().mapToLong(GameResult::finalScore).max().orElse(0);
            long average = Math.round(picked.stream().mapToLong(GameResult::finalScore).average().orElse(0));
            long wins = picked.stream().filter(run -> run.outcome() == GameResult.Outcome.VICTORY).count();
            individualStats.getChildren().setAll(
                    Ui.stat("game", "Games played", DisplayFormats.number(picked.size()),
                            wins + (wins == 1 ? " win" : " wins") + ", " + (picked.size() - wins)
                                    + (picked.size() - wins == 1 ? " loss" : " losses")),
                    Ui.stat("star", "Best score", DisplayFormats.number(best), "Best in " + pickedMode),
                    Ui.stat("stats", "Average score", DisplayFormats.number(average), "Average in " + pickedMode),
                    Ui.stat("clock", "Total playtime", playtime(total(picked)), "Runs saved on this device"));
        }
        Ui.sizeStats(individualStats, 180);
    }

    // ------------------------------------------------------------------ helpers

    /** The loaded runs of one game, newest first. */
    private List<GameResult> gameRuns(GameDefinition definition) {
        if (definition == null) return List.of();
        return runs.stream().filter(run -> run.gameId().equals(definition.id())).toList();
    }

    /** The game's known modes first (in menu order), then any other mode found in its saved runs. */
    private List<String> modesOf(GameDefinition definition) {
        if (definition == null) return List.of();
        LinkedHashSet<String> modes = new LinkedHashSet<>(KNOWN_MODES.getOrDefault(definition.id(), List.of()));
        gameRuns(definition).stream().map(GameResult::mode).sorted().forEach(modes::add);
        return List.copyOf(modes);
    }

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

    /** One line in a card: a name on the left and its number on the right. */
    private static HBox statRow(String name, String value) {
        Label left = Ui.label(name, "secondary");
        Label right = Ui.label(value, "stat-value");
        right.setWrapText(false);
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox row = Ui.row(left, gap, right);
        row.setMinWidth(0);
        return row;
    }
}
