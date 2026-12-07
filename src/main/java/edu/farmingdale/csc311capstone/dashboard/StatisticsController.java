package edu.farmingdale.csc311capstone.dashboard;

import edu.farmingdale.csc311capstone.ArcadeRecords;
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
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class StatisticsController extends PageController {
    private static final int CHART_POINTS = 30;
    private static final DateTimeFormatter CHART_DATE = DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.US);
    private GameResult.Player selectionOwner;
    private boolean pickedDefaultGame;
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
    private VBox mostPlayed, personalRecords, categoryList;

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
        categoryList = new VBox(6);
        VBox category = Ui.card("PLAYS BY CATEGORY", distribution, categoryList, distributionStatus);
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
        column("Score", 90, m -> GameResult.Outcome.ABANDONED.name().equals(m.outcome()) ? "—"
                : DisplayFormats.recordValue(m.gameId(), m.mode(), m.score()));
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

    @Override
    protected void onShown() {
        var player = ArcadeRecords.currentPlayer();
        if (selectionOwner != player) {
            selectionOwner = player;
            pickedDefaultGame = false;
        }
        loadActivity();
    }

    @Override
    protected void showHistory(List<GameResult> runs, String status) {
        this.runs = runs;
        historyStatus = status;
        if (!pickedDefaultGame && !runs.isEmpty()) {
            pickedDefaultGame = true;
            var latest = runs.getFirst();
            var latestGame = GameCatalog.byId(latest.gameId());
            game.setValue(latestGame);
            individual.setValue(latestGame);
            selectRunMode(mode, latest);
            selectRunMode(individualMode, latest);
        }
        render();
    }

    @Override
    protected void showRecords(Map<ArcadeMode, Integer> records, String status) {
        this.records = records;
        recordStatus = status;
        render();
    }

    private static void selectRunMode(ComboBox<ArcadeMode> modes, GameResult run) {
        modes.getItems().stream().filter(mode -> mode.mode().equals(run.mode()))
                .findFirst().ifPresent(modes::setValue);
    }

    static List<GameResult> filter(List<GameResult> runs, ArcadeMode mode, Instant since) {
        return runs.stream().filter(run -> !run.completedAt().isBefore(since))
                .filter(run -> mode == null || (run.gameId().equals(mode.gameId()) && run.mode().equals(mode.mode())))
                .toList();
    }

    static List<GameResult> scoredRuns(List<GameResult> runs, boolean timed) {
        return runs.stream().filter(GameResult::eligibleScore)
                .filter(run -> !timed || run.outcome() == GameResult.Outcome.VICTORY).toList();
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
                Ui.stat("game", "Games played", available ? DisplayFormats.number(inPeriod.size()) : "—",
                        available ? byGame.size() + " different games" : historyStatus),
                Ui.stat("clock", "Time played", available ? DisplayFormats.preciseDuration(DashboardActivity.playtime(inPeriod)) : "—",
                        available ? daysPlayed + " active days" : historyStatus),
                Ui.stat("star", "Personal bests", records.isEmpty() ? "—" : DisplayFormats.number(
                        records.values().stream().filter(value -> value > 0).count()), "All time"),
                Ui.stat("trophy", "Wins / losses", available ? winsAndLosses(inPeriod) : "—", "Decided matches"));
        Ui.sizeStats(summary, 180);

        var selectedMode = mode.getValue();
        boolean timed = selectedMode != null && selectedMode.lowerIsBetter();
        ((NumberAxis) trend.getYAxis()).setLabel(timed ? "Time (seconds)" : "Score");
        var shown = scoredRuns(trendRuns, timed).stream()
                .limit(CHART_POINTS).sorted(Comparator.comparing(GameResult::completedAt)).toList();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        Map<String, Integer> labelCounts = new java.util.HashMap<>();
        for (var run : shown) {
            String date = CHART_DATE.format(run.completedAt().atZone(zone));
            int count = labelCounts.merge(date, 1, Integer::sum);
            series.getData().add(new XYChart.Data<>(count == 1 ? date : date + " (" + count + ")", run.finalScore()));
        }
        trend.getData().clear();
        if (!shown.isEmpty()) trend.getData().add(series);
        trendStatus.setText(shown.isEmpty() ? (available ? "No scores for this mode and date range." : historyStatus)
                : "Most recent " + shown.size() + (shown.size() == 1 ? " run · " : " runs · ") + selectedMode);

        var categories = inPeriod.stream().collect(Collectors.groupingBy(
                run -> GameCatalog.byId(run.gameId()).category(), TreeMap::new, Collectors.counting()));
        distribution.getData().setAll(categories.entrySet().stream()
                .map(entry -> new PieChart.Data(entry.getKey() + " · " + entry.getValue(), entry.getValue())).toList());
        categoryList.getChildren().setAll(categories.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(entry -> Ui.label(entry.getKey() + " · " + DisplayFormats.number(entry.getValue()), "secondary"))
                .toList());
        distributionStatus.setText(categories.isEmpty() ? (available ? "No sessions in this date range." : historyStatus)
                : inPeriod.size() + " runs across " + daysPlayed + " active days");

        Map<LocalDate, Long> dailyPlays = new TreeMap<>();
        for (var run : inPeriod) dailyPlays.merge(run.completedAt().atZone(zone).toLocalDate(), 1L, Long::sum);
        var playsSeries = new XYChart.Series<String, Number>();
        dailyPlays.forEach((date, count) -> playsSeries.getData().add(new XYChart.Data<>(date.toString(), count)));
        frequency.getData().clear();
        if (!dailyPlays.isEmpty()) frequency.getData().add(playsSeries);
        frequency.setVisible(!dailyPlays.isEmpty());
        frequency.setManaged(frequency.isVisible());
        mostPlayed.getChildren().remove(2, mostPlayed.getChildren().size());
        var playtimeByGame = inPeriod.stream().collect(Collectors.groupingBy(GameResult::gameName,
                Collectors.mapping(GameResult::duration, Collectors.reducing(java.time.Duration.ZERO, java.time.Duration::plus))));
        byGame.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed()).limit(5)
                .forEach(entry -> mostPlayed.getChildren().add(Ui.label(entry.getKey() + " · " + entry.getValue()
                        + " · " + DisplayFormats.preciseDuration(playtimeByGame.get(entry.getKey())), "secondary")));
        if (byGame.isEmpty()) mostPlayed.getChildren().add(Ui.label(available ? "No sessions yet." : historyStatus, "small,muted"));

        personalRecords.getChildren().remove(1, personalRecords.getChildren().size());
        Integer best = mode.getValue() == null ? null : records.get(mode.getValue());
        personalRecords.getChildren().add(Ui.label(best != null && best > 0
                ? mode.getValue() + " · " + DisplayFormats.recordValue(mode.getValue(), best) : recordStatus, "secondary"));
        var progression = trendRuns.stream().filter(GameResult::eligibleScore).mapToInt(GameResult::completedLevels).max();
        if (progression.isPresent() && tracksProgress(mode.getValue().gameId())) {
            personalRecords.getChildren().add(Ui.label("Most stages or rounds completed · " + progression.getAsInt(), "small,muted"));
        }

        Integer individualBest = individualMode.getValue() == null ? null : records.get(individualMode.getValue());
        boolean individualTimed = individualMode.getValue() != null && individualMode.getValue().lowerIsBetter();
        var average = scoredRuns(individualRuns, individualTimed).stream()
                .mapToLong(GameResult::finalScore).average();
        var reached = individualRuns.stream().filter(GameResult::eligibleScore).mapToInt(GameResult::highestLevel).max();
        var fastest = individualRuns.stream().filter(GameResult::eligibleCompletionTime).map(GameResult::duration)
                .min(java.time.Duration::compareTo);
        individualStats.getChildren().setAll(
                Ui.stat("game", "Runs played", available ? DisplayFormats.number(individualRuns.size()) : "—", "Mode and date range"),
                Ui.stat("star", "Personal best", individualBest != null && individualBest > 0 ? DisplayFormats.recordValue(individualMode.getValue(), individualBest) : "—", "All time"),
                Ui.stat("stats", individualTimed ? "Average time" : "Average score", average.isPresent()
                        ? DisplayFormats.recordValue(individualMode.getValue(), Math.round(average.getAsDouble())) : "—",
                        "Mode and date range"),
                Ui.stat("clock", "Time played", available ? DisplayFormats.preciseDuration(DashboardActivity.playtime(individualRuns)) : "—", "Mode and date range"),
                Ui.stat("game", "Highest level or round", reached.isPresent() && tracksProgress(individualMode.getValue().gameId())
                        ? Integer.toString(reached.getAsInt()) : "—", "Mode and date range"),
                Ui.stat("clock", "Fastest completion", fastest.map(DisplayFormats::preciseDuration).orElse("—"), "Winning completions"),
                Ui.stat("trophy", "Wins / losses", available ? winsAndLosses(individualRuns) : "—", "Decided matches"));
        Map<GameResult.Metric, Long> bestDetails = new java.util.EnumMap<>(GameResult.Metric.class);
        for (GameResult run : individualRuns) {
            if (!run.eligibleScore()) continue;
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
