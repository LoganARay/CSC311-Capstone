package edu.farmingdale.csc311capstone.dashboard;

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
    private String category = "All games";

    @FXML
    private void initialize() {
        featuredDescription.setText(GameCatalog.byId("pacman").description());
        featuredArt.getChildren().add(new ArcadeArt("featured"));
        searchIcon.getChildren().add(Icons.of("search"));
        quickStats
                .getChildren()
                .setAll(
                        Ui.stat("game", "Games played", "—", "Account history unavailable"),
                        Ui.stat("star", "Personal bests", "—", "Your records, per game"),
                        Ui.stat("clock", "Time played", "—", "Account history unavailable"),
                        Ui.stat("trophy", "Total points", "—", "No cross-game scoring defined"));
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
        if (recent.getChildren().isEmpty())
            recent.getChildren()
                    .add(
                            Ui.card(
                                    null,
                                    Ui.empty(
                                            "clock",
                                            "No recent sessions",
                                            "Session history is currently unavailable.")));
        refresh();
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
