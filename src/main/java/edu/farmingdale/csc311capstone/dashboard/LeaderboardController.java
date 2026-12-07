package edu.farmingdale.csc311capstone.dashboard;

import edu.farmingdale.csc311capstone.ArcadeRecords;
import edu.farmingdale.csc311capstone.Database.HighScores;
import edu.farmingdale.csc311capstone.GameResult;
import javafx.application.Platform;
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
    private ComboBox<HighScores.ArcadeMode> mode;
    private ComboBox<String> period;
    private boolean dateCapabilityChecked;
    private boolean supportsDates;
    private boolean updatingModes;
    private long queryVersion;

    @FXML
    private void initialize() {
        game =
                Ui.combo(
                        java.util.stream.Stream.concat(
                                        java.util.stream.Stream.of("Select a game"),
                                        GameCatalog.GAMES.stream().map(GameDefinition::title))
                                .toList());
        game.setId("leaderboard-game");
        game.setAccessibleText("Leaderboard game");
        game.valueProperty().addListener((observable, previous, selected) -> onShown());
        mode = Ui.combo(List.of());
        mode.setId("leaderboard-mode");
        mode.setAccessibleText("Leaderboard mode");
        mode.setPromptText("Select mode");
        mode.setDisable(true);
        mode.valueProperty().addListener((observable, previous, selected) -> {
            if (!updatingModes) onShown();
        });
        period = Ui.combo(List.of("All time", "Last 7 days", "Last 30 days"));
        period.getSelectionModel().selectFirst();
        period.setDisable(true);
        period.setAccessibleText("Ranking date range");
        period.valueProperty().addListener((o, a, b) -> onShown());
        filterBar.getChildren().addAll(game, mode, period);
        game.getSelectionModel().selectFirst();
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
        column("Score", 100, r -> DisplayFormats.recordValue(r.gameId(), r.mode(), r.score()));
        column("Date", 120, r -> r.date() == null ? "—" : r.date().toString());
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
        long version = ++queryVersion;
        var modes = selected.map(definition -> HighScores.ArcadeMode.forGame(definition.id())).orElse(List.of());
        if (!mode.getItems().equals(modes)) {
            updatingModes = true;
            mode.getItems().setAll(modes);
            if (modes.isEmpty()) mode.setValue(null);
            else mode.getSelectionModel().selectFirst();
            updatingModes = false;
        }
        mode.setDisable(modes.isEmpty());
        var player = ArcadeRecords.currentPlayer();
        if (modes.isEmpty() || mode.getValue() == null) {
            period.setDisable(true);
            display(List.of(), "Choose a game to view its rankings.");
            return;
        }
        if (data.rankingsAvailable() && player.identity() != GameResult.Identity.VERIFIED) {
            display(data.rankings().stream().filter(row -> selected.orElseThrow().id().equals(row.gameId())).toList(),
                    "No scores have been posted for this game.");
            return;
        }
        var selectedMode = mode.getValue();
        period.setDisable(!supportsDates);
        if (!dateCapabilityChecked) {
            dateCapabilityChecked = true;
            HighScores.supportsDatedRankings().thenAccept(supported -> Platform.runLater(() -> {
                supportsDates = supported;
                dateCapabilityChecked = supported;
                if (mode.getValue() != null) period.setDisable(!supported);
            }));
        }
        display(List.of(), "Loading online rankings…");
        boolean verified = player.identity() == GameResult.Identity.VERIFIED;
        if (verified) standing.setText("Loading your standing…");

        int dateRange = period.getSelectionModel().getSelectedIndex();
        var pending = ArcadeRecords.afterPendingSaves(player);
        if (dateRange > 0 && supportsDates) {
            var zone = java.time.ZoneId.systemDefault();
            int days = dateRange == 1 ? 7 : 30;
            var since = java.time.LocalDate.now(zone).minusDays(days - 1).atStartOfDay(zone).toInstant();
            pending.thenCompose(ignored -> HighScores.leaderboardSince(selectedMode, since, player))
                    .whenComplete((result, failure) -> Platform.runLater(() -> {
                        if (!isCurrent(version, player)) return;
                        showRankings(failure == null ? result.leaders() : List.of(), failure);
                        if (verified) showStanding(failure == null ? result.personal() : null);
                    }));
        } else {
            pending.thenCompose(ignored -> HighScores.leaderboard(selectedMode)).whenComplete((rows, failure) ->
                    Platform.runLater(() -> {
                        if (!isCurrent(version, player)) return;
                        showRankings(failure == null ? rows : List.of(), failure);
                        if (verified) loadStanding(selectedMode, version, player);
                    }));
        }
    }

    private void loadStanding(HighScores.ArcadeMode selectedMode, long version, GameResult.Player player) {
        HighScores.standing(player, selectedMode).whenComplete((result, failure) -> Platform.runLater(() -> {
            if (isCurrent(version, player)) showStanding(failure == null ? result : null);
        }));
    }

    private boolean isCurrent(long version, GameResult.Player player) {
        return queryVersion == version && player == ArcadeRecords.currentPlayer();
    }

    private void showRankings(List<DashboardData.Ranking> rows, Throwable failure) {
        display(rows, failure == null ? "No scores have been posted for this mode and date range."
                : "Online rankings unavailable. Try again.");
    }

    private void showStanding(HighScores.Standing result) {
        standing.setText(result == null ? "Personal standing unavailable."
                : result.rank() == 0 ? "No personal score posted for this mode and date range."
                : "#" + result.rank() + "  ·  " + DisplayFormats.recordValue(mode.getValue(), result.score()));
    }

    @Override public void onHidden() {
        queryVersion++;
    }

    private void display(List<DashboardData.Ranking> rows, String message) {
        rankings.getItems().setAll(rows);
        int count = rows.size();
        rankingCount.setText(count + (count == 1 ? " ranking" : " rankings"));
        rankings.setPlaceholder(Ui.empty("trophy", "No rankings to show", message));
        podiumPlayers.forEach((rank, label) -> {
            var entry = rankings.getItems().stream().skip(rank - 1L).findFirst();
            label.setText(entry.map(DashboardData.Ranking::username).orElse("—"));
            podiumScores.get(rank).setText(entry.map(row -> DisplayFormats.recordValue(row.gameId(), row.mode(), row.score())).orElse("—"));
        });
        standing.setText(shell.data().player().isEmpty() ? "Sign in to see your standing when available."
                : rankings.getItems().stream().filter(this::isCurrentPlayer).findFirst()
                        .map(row -> "#" + row.rank() + "  ·  " + DisplayFormats.recordValue(row.gameId(), row.mode(), row.score()))
                        .orElse("No personal ranking available."));
    }

    private boolean isCurrentPlayer(DashboardData.Ranking row) {
        if (row.playerId() != null) {
            var player = ArcadeRecords.currentPlayer();
            return player.identity() == GameResult.Identity.VERIFIED && row.playerId().equals(player.playerId());
        }
        return shell != null && shell.data().player().map(DashboardData.Player::username)
                .filter(name -> name.equals(row.username())).isPresent();
    }

    @FXML
    private void statistics() {
        shell.showPage("Statistics");
    }
}
