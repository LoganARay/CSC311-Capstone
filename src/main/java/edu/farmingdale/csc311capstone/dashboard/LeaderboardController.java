package edu.farmingdale.csc311capstone.dashboard;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.function.Function;

public final class LeaderboardController extends PageController {
    @FXML private FlowPane filterBar;
    @FXML private TilePane podium;
    @FXML private TableView<DashboardData.Ranking> rankings;
    @FXML private Label rankingCount, standing;
    private final Map<Integer, Label> podiumPlayers = new HashMap<>();
    private final Map<Integer, Label> podiumScores = new HashMap<>();
    private ComboBox<String> game;

    @FXML
    private void initialize() {
        game =
                Ui.combo(
                        java.util.stream.Stream.concat(
                                        java.util.stream.Stream.of("Overall · unavailable"),
                                        GameCatalog.GAMES.stream().map(GameDefinition::title))
                                .toList());
        game.setId("leaderboard-game");
        game.setAccessibleText("Leaderboard game");
        game.valueProperty().addListener((observable, previous, selected) -> onShown());
        ComboBox<String> mode = Ui.combo(List.of("All modes · unavailable"));
        mode.setDisable(true);
        ComboBox<String> period = Ui.combo(List.of("All time · unavailable"));
        period.setDisable(true);
        filterBar.getChildren().addAll(game, mode, period);
        for (int rank : new int[] {2, 1, 3}) {
            Label player = Ui.label("—", "secondary");
            Label score = Ui.label("—", "podium-score");
            player.setId("podium-player-" + rank);
            player.setMaxWidth(Double.MAX_VALUE);
            player.setAlignment(Pos.CENTER);
            score.setMaxWidth(Double.MAX_VALUE);
            score.setAlignment(Pos.CENTER);
            podiumPlayers.put(rank, player);
            podiumScores.put(rank, score);
            Label number = new Label(Integer.toString(rank));
            number.getStyleClass().add("podium-number");
            StackPane pedestal = new StackPane(number);
            pedestal.getStyleClass().add("podium-block");
            pedestal.setMinHeight(62 - 9 * rank);
            VBox box = new VBox(6, Icons.of(rank == 1 ? "trophy" : "mascot"), pedestal, player, score);
            box.setAlignment(Pos.BOTTOM_CENTER);
            box.getStyleClass()
                    .addAll("podium", rank == 1 ? "gold" : rank == 3 ? "bronze" : "silver");
            box.setMinWidth(0);
            box.setMaxWidth(Double.MAX_VALUE);
            podium.getChildren().add(box);
        }
        podium.widthProperty().addListener((o, a, b) -> Ui.sizeTiles(podium, 3, 150));
        column("Rank", 65, r -> "#" + r.rank());
        column("Player", 160, DashboardData.Ranking::username);
        column("Game", 130, r -> GameCatalog.byId(r.gameId()).title());
        column("Mode", 110, DashboardData.Ranking::mode);
        column("Score", 100, r -> DisplayFormats.number(r.score()));
        column("Date", 120, r -> r.date().toString());
        rankings.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        rankings.setRowFactory(table -> new TableRow<>() {
            @Override
            protected void updateItem(DashboardData.Ranking item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().remove("current-player");
                if (!empty && item != null && isCurrentPlayer(item)) getStyleClass().add("current-player");
            }
        });
    }

    private void column(String name, int width, Function<DashboardData.Ranking, String> value) {
        TableColumn<DashboardData.Ranking, String> col = new TableColumn<>(name);
        col.setPrefWidth(width);
        if (name.equals("Score")) col.getStyleClass().add("score-cell");
        col.setCellValueFactory(c -> new ReadOnlyStringWrapper(value.apply(c.getValue())));
        rankings.getColumns().add(col);
    }

    @Override
    protected void onShown() {
        if (shell == null) return;
        var data = shell.data();
        var selected = GameCatalog.GAMES.stream().filter(definition -> definition.title().equals(game.getValue()))
                .findFirst();
        rankings.getItems().setAll(data.rankingsAvailable() && selected.isPresent()
                ? data.rankings().stream()
                        .filter(row -> selected.get().id().equals(row.gameId()))
                        .toList()
                : List.of());
        int count = rankings.getItems().size();
        rankingCount.setText(count + (count == 1 ? " ranking" : " rankings"));
        String message = selected.isEmpty() ? "Choose a game to view its rankings."
                : data.rankingsAvailable() ? "No scores have been posted for this game."
                : "Ranking data is currently unavailable.";
        rankings.setPlaceholder(Ui.empty("trophy", "No rankings to show", message));
        podiumPlayers.forEach((rank, label) -> {
            var entry = rankings.getItems().stream().filter(row -> row.rank() == rank).findFirst();
            label.setText(entry.map(DashboardData.Ranking::username).orElse("—"));
            podiumScores.get(rank).setText(entry.map(row -> DisplayFormats.number(row.score())).orElse("—"));
        });
        standing.setText(data.player().isEmpty() ? "Sign in to see your standing when available."
                : rankings.getItems().stream().filter(this::isCurrentPlayer).findFirst()
                        .map(row -> "#" + row.rank() + "  ·  " + DisplayFormats.number(row.score()))
                        .orElse("No personal ranking available."));
    }

    private boolean isCurrentPlayer(DashboardData.Ranking row) {
        return shell != null && shell.data().player().map(DashboardData.Player::username)
                .filter(name -> name.equals(row.username())).isPresent();
    }

    @FXML
    private void statistics() {
        shell.showPage("Statistics");
    }
}
