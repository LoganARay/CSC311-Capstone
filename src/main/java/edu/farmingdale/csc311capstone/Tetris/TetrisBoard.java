package edu.farmingdale.csc311capstone.Tetris;

import edu.farmingdale.csc311capstone.ArcadeRecords;
import edu.farmingdale.csc311capstone.Database.HighScores;
import edu.farmingdale.csc311capstone.Database.HighScores.ArcadeMode;
import edu.farmingdale.csc311capstone.SceneSwitcher;
import edu.farmingdale.csc311capstone.dashboard.DashboardData.Ranking;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyLongWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class TetrisBoard {
    @FXML private TableView<Ranking> main;
    @FXML private TableView<Ranking> marathon;
    @FXML private TableView<Ranking> blitz;
    @FXML private Label endless;
    @FXML private Label mara;
    @FXML private Label bli;

    @FXML
    private void initialize() {
        loadTable(main, endless, 100, 190, ArcadeMode.TETRIS_STANDARD);
        loadTable(marathon, mara, 450, 520, ArcadeMode.TETRIS_MARATHON);
        loadTable(blitz, bli, 800, 890, ArcadeMode.TETRIS_BLITZ);
    }

    private void loadTable(TableView<Ranking> table, Label title, int tableX, int titleX, ArcadeMode mode) {
        title.setTranslateX(titleX);
        title.setTranslateY(80);
        table.setTranslateX(tableX);
        table.setTranslateY(150);

        TableColumn<Ranking, Number> rank = new TableColumn<>("Rank");
        rank.setCellValueFactory(row -> new ReadOnlyIntegerWrapper(row.getValue().rank()));
        rank.setPrefWidth(50);
        TableColumn<Ranking, String> username = new TableColumn<>("Username");
        username.setCellValueFactory(row -> new ReadOnlyStringWrapper(row.getValue().username()));
        username.setPrefWidth(150);
        TableColumn<Ranking, Number> score = new TableColumn<>(mode.lowerIsBetter() ? "Time (sec)" : "Score");
        score.setCellValueFactory(row -> new ReadOnlyLongWrapper(row.getValue().score()));
        score.setPrefWidth(100);
        List<TableColumn<Ranking, ?>> columns = List.of(rank, username, score);
        columns.forEach(column -> column.setSortable(false));
        table.getColumns().setAll(columns);

        Label status = new Label("Loading records…");
        table.setPlaceholder(status);
        var ready = mode == ArcadeMode.TETRIS_BLITZ
                ? ArcadeRecords.afterPendingSaves(ArcadeRecords.currentPlayer())
                : CompletableFuture.<Void>completedFuture(null);
        ready.thenCompose(ignored -> HighScores.leaderboard(mode)).whenComplete((rows, failure) -> Platform.runLater(() -> {
            if (failure != null) {
                status.setText("Records unavailable");
                return;
            }
            status.setText("No records yet");
            table.getItems().setAll(rows);
        }));
    }

    @FXML
    private void backHome(ActionEvent event) {
        SceneSwitcher.switchTo((Node) event.getSource(), "tetris-home.fxml", "Tetris");
    }
}
