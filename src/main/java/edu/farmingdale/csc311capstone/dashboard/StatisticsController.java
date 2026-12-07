package edu.farmingdale.csc311capstone.dashboard;

import edu.farmingdale.csc311capstone.Database.HighScores.ArcadeMode;
import edu.farmingdale.csc311capstone.GameResult;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;

public final class StatisticsController extends PageController {
    @FXML private TilePane summary, details, individualStats;
    @FXML private FlowPane filters, charts, individualFilters;
    @FXML private TableView<DashboardData.Match> history;
    private List<GameResult> runs = List.of();
    private Map<ArcadeMode, Integer> records = Map.of();
    private String historyStatus = "";
    private String recordStatus = "";
    private ComboBox<GameDefinition> game, individual;
    private ComboBox<ArcadeMode> mode, individualMode;
    private ComboBox<String> period;
    private CheckBox allGamesHistory;
    private AreaChart<String, Number> trend;
    private PieChart distribution;
    private BarChart<String, Number> frequency;
    private Label trendStatus, distributionStatus;
    private VBox mostPlayed, personalRecords;

    @FXML
    private void initialize() {
        Ui.statGrid(summary);
        game = Ui.combo(GameCatalog.GAMES);
        game.setId("statistics-game");
        game.setAccessibleText("Score history game");
        mode = Ui.combo(List.of());
        mode.setAccessibleText("Score history mode");
        period = Ui.combo(List.of("Last 7 days", "Last 30 days", "All time"));
        period.getSelectionModel().selectLast();
        allGamesHistory = new CheckBox("Show all games in match history");
        allGamesHistory.setSelected(true);
        allGamesHistory.selectedProperty().addListener((o, a, b) -> render());
        filters.getChildren().addAll(game, mode, period, allGamesHistory);
        game.getSelectionModel().select(GameCatalog.byId("pacman"));
        selectModes(game, mode);

        NumberAxis score = new NumberAxis();
        score.setLabel("Best score");
        CategoryAxis dates = new CategoryAxis();
        dates.setLabel("Session date");
        trend = new AreaChart<>(dates, score);
        trend.setLegendVisible(false);
        trend.setAnimated(false);
        trend.setPrefHeight(235);
        trendStatus = Ui.label("", "small,muted");
        VBox linePanel = Ui.card("SCORE HISTORY", trend, trendStatus);

        distribution = new PieChart();
        distribution.setAnimated(false);
        distribution.setLabelsVisible(false);
        distribution.setPrefHeight(200);
        distributionStatus = Ui.label("", "small,muted");
        VBox category = Ui.card("PLAYS BY GAME", distribution, distributionStatus);
        linePanel.setMinWidth(0);
        category.setMinWidth(0);
        charts.getChildren().addAll(linePanel, category);
        charts.widthProperty().addListener((o, a, b) -> {
            double width = b.doubleValue();
            boolean wide = width >= 680;
            linePanel.setPrefWidth(wide ? Math.floor((width - 24) * .64) : Math.floor(width));
            category.setPrefWidth(wide ? Math.floor((width - 24) * .36) : Math.floor(width));
        });

        CategoryAxis activeDates = new CategoryAxis();
        NumberAxis plays = new NumberAxis();
        plays.setLabel("Runs");
        frequency = new BarChart<>(activeDates, plays);
        frequency.setAnimated(false);
        frequency.setLegendVisible(false);
        frequency.setPrefHeight(155);
        mostPlayed = Ui.card("MOST-PLAYED GAMES", frequency);
        personalRecords = Ui.card("PERSONAL RECORDS");
        details.getChildren().addAll(mostPlayed, personalRecords);
        details.widthProperty().addListener((o, a, b) -> Ui.sizeTiles(details, 2, 320));
        individual = Ui.combo(GameCatalog.GAMES);
        individual.setId("individual-game");
        individual.setAccessibleText("Individual statistics game");
        individualMode = Ui.combo(List.of());
        individualMode.setAccessibleText("Individual statistics mode");
        individual.getSelectionModel().select(GameCatalog.byId("pacman"));
        selectModes(individual, individualMode);
        individualFilters.getChildren().addAll(individual, individualMode);
        individualStats.widthProperty().addListener((o, a, b) -> Ui.sizeStats(individualStats, 180));
        summary.widthProperty().addListener((o, a, b) -> Ui.sizeStats(summary, 180));
        game.valueProperty().addListener((o, a, b) -> selectModes(game, mode));
        individual.valueProperty().addListener((o, a, b) -> selectModes(individual, individualMode));
        mode.valueProperty().addListener((o, a, b) -> render());
        individualMode.valueProperty().addListener((o, a, b) -> render());
        period.valueProperty().addListener((o, a, b) -> render());

        column("Game", 125, m -> GameCatalog.byId(m.gameId()).title());
        column("Mode", 120, m -> DashboardActivity.modeLabel(m.gameId(), m.mode()));
        column("Score", 90, m -> DisplayFormats.number(m.score()));
        column("Outcome", 105, m -> DisplayFormats.outcome(m.outcome()));
        column("Reached", 85, m -> m.highestLevel() > 0 && tracksProgress(m.gameId()) ? Integer.toString(m.highestLevel()) : "—");
        column("Duration", 90, m -> DisplayFormats.preciseDuration(m.duration()));
        column("Date", 130, m -> DashboardActivity.DATE.format(m.playedAt()));
        history.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    private static void selectModes(ComboBox<GameDefinition> game, ComboBox<ArcadeMode> mode) {
        mode.getItems().setAll(game.getValue() == null ? List.of() : ArcadeMode.forGame(game.getValue().id()));
        mode.getSelectionModel().selectFirst();
    }

    private static boolean tracksProgress(String gameId) {
        return !gameId.equals("pong") && !gameId.equals("snake");
    }

    private void column(String title, int width, Function<DashboardData.Match, String> value) {
        TableColumn<DashboardData.Match, String> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        if (title.equals("Score")) column.getStyleClass().add("score-cell");
        column.setCellValueFactory(row -> new ReadOnlyStringWrapper(value.apply(row.getValue())));
        history.getColumns().add(column);
    }

    @Override protected void onShown() { loadActivity(); }

    @Override
    protected void showHistory(List<GameResult> runs, String status) {
        this.runs = runs;
        historyStatus = status;
        render();
    }

    @Override
    protected void showRecords(Map<ArcadeMode, Integer> records, String status) {
        this.records = records;
        recordStatus = status;
        render();
    }

    static List<GameResult> filter(List<GameResult> runs, ArcadeMode mode, Instant since) {
        return runs.stream().filter(run -> !run.completedAt().isBefore(since))
                .filter(run -> mode == null || (run.gameId().equals(mode.gameId()) && run.mode().equals(mode.mode())))
                .toList();
    }

    private void render() {
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone);
        Instant since = switch (period.getSelectionModel().getSelectedIndex()) {
            case 0 -> today.minusDays(6).atStartOfDay(zone).toInstant();
            case 1 -> today.minusDays(29).atStartOfDay(zone).toInstant();
            default -> Instant.MIN;
        };
        var inPeriod = filter(runs, null, since);
        var trendRuns = mode.getValue() == null ? List.<GameResult>of() : filter(inPeriod, mode.getValue(), since);
        var individualRuns = individualMode.getValue() == null ? List.<GameResult>of()
                : filter(inPeriod, individualMode.getValue(), since);
        boolean available = DashboardActivity.historyAvailable(historyStatus);
        Map<String, Long> byGame = DashboardActivity.plays(inPeriod);
        long daysPlayed = inPeriod.stream().map(run -> run.completedAt().atZone(zone).toLocalDate()).distinct().count();
        summary.getChildren().setAll(
                Ui.stat("game", "Completed games", available ? DisplayFormats.number(inPeriod.size()) : "—",
                        available ? byGame.size() + " different games" : historyStatus),
                Ui.stat("clock", "Time played", available ? DisplayFormats.preciseDuration(DashboardActivity.playtime(inPeriod)) : "—",
                        available ? daysPlayed + " active days" : historyStatus),
                Ui.stat("star", "Most-played game", DashboardActivity.mostPlayed(inPeriod), "Selected date range"),
                Ui.stat("trophy", "Wins / losses", available ? winsAndLosses(inPeriod) : "—", "Decided matches"));
        Ui.sizeStats(summary, 180);

        Map<LocalDate, Long> dailyBest = new TreeMap<>();
        for (var run : trendRuns) dailyBest.merge(run.completedAt().atZone(zone).toLocalDate(), run.finalScore(), Math::max);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        dailyBest.forEach((date, best) -> series.getData().add(new XYChart.Data<>(date.toString(), best)));
        trend.getData().clear();
        if (!dailyBest.isEmpty()) trend.getData().add(series);
        trendStatus.setText(dailyBest.isEmpty() ? (available ? "No scores for this mode and date range." : historyStatus)
                : "Best score per day · " + mode.getValue());
        distribution.getData().setAll(byGame.entrySet().stream()
                .map(entry -> new PieChart.Data(entry.getKey() + " · " + entry.getValue(), entry.getValue())).toList());
        distributionStatus.setText(byGame.isEmpty() ? (available ? "No sessions in this date range." : historyStatus)
                : inPeriod.size() + " completed runs across " + daysPlayed + " active days");

        Map<LocalDate, Long> dailyPlays = new TreeMap<>();
        for (var run : inPeriod) dailyPlays.merge(run.completedAt().atZone(zone).toLocalDate(), 1L, Long::sum);
        var playsSeries = new XYChart.Series<String, Number>();
        dailyPlays.forEach((date, count) -> playsSeries.getData().add(new XYChart.Data<>(date.toString(), count)));
        frequency.getData().clear();
        if (!dailyPlays.isEmpty()) frequency.getData().add(playsSeries);
        frequency.setVisible(!dailyPlays.isEmpty());
        frequency.setManaged(frequency.isVisible());
        mostPlayed.getChildren().remove(2, mostPlayed.getChildren().size());
        byGame.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .forEach(entry -> mostPlayed.getChildren().add(Ui.label(entry.getKey() + " · " + entry.getValue(), "secondary")));
        if (byGame.isEmpty()) mostPlayed.getChildren().add(Ui.label(available ? "No sessions yet." : historyStatus, "small,muted"));

        personalRecords.getChildren().remove(1, personalRecords.getChildren().size());
        Integer best = mode.getValue() == null ? null : records.get(mode.getValue());
        personalRecords.getChildren().add(Ui.label(best != null && best > 0
                ? mode.getValue() + " · " + DisplayFormats.number(best) : recordStatus, "secondary"));
        var progression = trendRuns.stream().mapToInt(GameResult::completedLevels).max();
        if (progression.isPresent() && tracksProgress(mode.getValue().gameId())) {
            personalRecords.getChildren().add(Ui.label("Most stages or rounds completed · " + progression.getAsInt(), "small,muted"));
        }

        Integer individualBest = individualMode.getValue() == null ? null : records.get(individualMode.getValue());
        var average = individualRuns.stream().mapToLong(GameResult::finalScore).average();
        var reached = individualRuns.stream().mapToInt(GameResult::highestLevel).max();
        var fastest = individualRuns.stream().filter(GameResult::eligibleCompletionTime).map(GameResult::duration)
                .min(java.time.Duration::compareTo);
        individualStats.getChildren().setAll(
                Ui.stat("game", "Completed runs", available ? DisplayFormats.number(individualRuns.size()) : "—", "Mode and date range"),
                Ui.stat("star", "Personal best", individualBest != null && individualBest > 0 ? DisplayFormats.number(individualBest) : "—", "All time"),
                Ui.stat("stats", "Average score", average.isPresent() ? DisplayFormats.number(Math.round(average.getAsDouble())) : "—", "Mode and date range"),
                Ui.stat("clock", "Time played", available ? DisplayFormats.preciseDuration(DashboardActivity.playtime(individualRuns)) : "—", "Mode and date range"),
                Ui.stat("game", "Highest level or round", reached.isPresent() && tracksProgress(individualMode.getValue().gameId())
                        ? Integer.toString(reached.getAsInt()) : "—", "Mode and date range"),
                Ui.stat("clock", "Fastest completion", fastest.map(DisplayFormats::preciseDuration).orElse("—"), "Winning completions"),
                Ui.stat("trophy", "Wins / losses", available ? winsAndLosses(individualRuns) : "—", "Decided matches"));
        Map<GameResult.Metric, Long> bestDetails = new java.util.EnumMap<>(GameResult.Metric.class);
        for (GameResult run : individualRuns) {
            run.metrics().forEach((metric, value) -> bestDetails.merge(metric, value, Math::max));
        }
        bestDetails.forEach((metric, value) -> individualStats.getChildren().add(
                Ui.stat("stats", metric.label(), DisplayFormats.number(value), "Most in one run")));
        Ui.sizeStats(individualStats, 180);

        var matches = allGamesHistory.isSelected() ? inPeriod : trendRuns;
        history.getItems().setAll(matches.stream().map(GameResult::toDashboardMatch).toList());
        history.setPlaceholder(Ui.label(available ? "No matches for the selected filters." : historyStatus, "secondary"));
    }

    private static String winsAndLosses(List<GameResult> runs) {
        long wins = runs.stream().filter(run -> run.outcome() == GameResult.Outcome.VICTORY).count();
        long losses = runs.stream().filter(run -> run.outcome() == GameResult.Outcome.DEFEAT).count();
        return wins + " / " + losses;
    }
}
