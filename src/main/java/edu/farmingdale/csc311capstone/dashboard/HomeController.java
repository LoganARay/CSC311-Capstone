package edu.farmingdale.csc311capstone.dashboard;

import edu.farmingdale.csc311capstone.GameResult;
import edu.farmingdale.csc311capstone.Database.HighScores.ArcadeMode;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.*;

public final class HomeController extends PageController {
    @FXML private FlowPane filters;
    @FXML private StackPane featuredArt, searchIcon;
    @FXML private TilePane quickStats, library;
    @FXML private TextField search;
    @FXML private ComboBox<String> sort;
    @FXML private Label resultCount, featuredDescription;
    @FXML private VBox noResults, recent;
    private List<GameResult> runs = List.of();
    private Map<ArcadeMode, Integer> records = Map.of();
    private String historyStatus = "";
    private String recordStatus = "";
    private String category = "All games";

    @FXML
    private void initialize() {
        featuredDescription.setText(GameCatalog.byId("pacman").description());
        featuredArt.getChildren().add(new ArcadeArt("featured"));
        searchIcon.getChildren().add(Icons.of("search"));
        sort.getItems().setAll("Featured order", "Name A–Z", "Name Z–A");
        sort.getSelectionModel().selectFirst();
        ToggleGroup group = new ToggleGroup();
        for (String value : GameCatalog.CATEGORIES) {
            ToggleButton b = new ToggleButton(value);
            b.setToggleGroup(group);
            b.getStyleClass().add("filter");
            b.setId("filter-" + value.toLowerCase(Locale.ROOT).replace(' ', '-'));
            b.setSelected(value.equals(category));
            b.setOnAction(
                    e -> {
                        if (!b.isSelected()) b.setSelected(true);
                        category = value;
                        refresh();
                    });
            filters.getChildren().add(b);
        }
        search.textProperty().addListener((o, a, b) -> refresh());
        sort.valueProperty().addListener((o, a, b) -> refresh());
        library.widthProperty().addListener((o, a, b) -> Ui.sizeTiles(library, library.getPrefColumns(), 225));
        quickStats.widthProperty().addListener((o, a, b) -> Ui.sizeStats(quickStats, 184));
        noResults
                .getChildren()
                .add(Ui.empty("search", "No games found", "Try another title or category."));
        noResults
                .getChildren()
                .add(
                        Ui.button(
                                "Reset filters",
                                () -> {
                                    category = "All games";
                                    ((ToggleButton) filters.getChildren().getFirst())
                                            .setSelected(true);
                                    search.clear();
                                    refresh();
                                }));
    }

    @Override
    protected void onShown() {
        loadActivity();
        refresh();
    }

    @Override
    protected void showHistory(List<GameResult> runs, String status) {
        this.runs = runs;
        historyStatus = status;
        recent.getChildren().setAll(DashboardActivity.recent(runs,
                DashboardActivity.historyAvailable(status)
                        ? "Play a game to start your history." : status));
        renderSummary();
    }

    @Override
    protected void showRecords(Map<ArcadeMode, Integer> records, String status) {
        this.records = records;
        recordStatus = status;
        renderSummary();
    }

    private void renderSummary() {
        boolean available = DashboardActivity.historyAvailable(historyStatus);
        long bests = records.values().stream().filter(value -> value > 0).count();
        quickStats.getChildren().setAll(
                Ui.stat("game", "Games played", available ? DisplayFormats.number(runs.size()) : "—",
                        available ? DashboardActivity.plays(runs).size() + " different games" : historyStatus),
                Ui.stat("star", "Personal bests", records.isEmpty() ? "—" : Long.toString(bests), recordStatus),
                Ui.stat("clock", "Time played", available ? DisplayFormats.preciseDuration(DashboardActivity.playtime(runs)) : "—",
                        historyStatus),
                Ui.stat("trophy", "Most-played game", DashboardActivity.mostPlayed(runs), historyStatus));
        Ui.sizeStats(quickStats, 184);
    }

    private void refresh() {
        var games = GameCatalog.search(search.getText(), category, sort.getValue());
        library.getChildren()
                .setAll(games.stream().map(g -> new GameCard(g, () -> shell.launch(g))).toList());
        library.setManaged(!games.isEmpty());
        library.setVisible(!games.isEmpty());
        noResults.setVisible(games.isEmpty());
        noResults.setManaged(games.isEmpty());
        resultCount.setText(games.size() + " / " + GameCatalog.GAMES.size() + " GAMES");
        Ui.sizeTiles(library, library.getPrefColumns(), 225);
    }

    @FXML
    private void clearSearch() {
        search.clear();
        search.requestFocus();
    }

    @FXML
    private void playFeatured() {
        shell.launch(GameCatalog.byId("pacman"));
    }

    @FXML
    private void surprise() {
        shell.launch(GameCatalog.random(new Random()));
    }

    @FXML
    private void viewHistory() {
        shell.showPage("Statistics");
    }
}
