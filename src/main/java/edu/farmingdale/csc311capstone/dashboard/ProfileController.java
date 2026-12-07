package edu.farmingdale.csc311capstone.dashboard;

import edu.farmingdale.csc311capstone.GameResult;
import edu.farmingdale.csc311capstone.Database.HighScores.ArcadeMode;
import javafx.fxml.FXML;
import java.util.List;
import java.util.Map;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public final class ProfileController extends PageController {
    @FXML private TilePane summary, recordsAndFavorites;
    @FXML private VBox recent;
    @FXML private Label avatar, playerName, playerHandle, playerDescription, memberSince;
    @FXML private Button accountAction;
    private VBox records;

    @FXML
    private void initialize() {
        Ui.statGrid(summary);
        records = Ui.card("PERSONAL RECORDS");
        records.setSpacing(4);
        VBox favorites = Ui.card("FAVORITE GAMES",
                Ui.empty("game", "No favorites available", "This account has no stored favorite games."));
        recordsAndFavorites.getChildren().addAll(records, favorites);
        recordsAndFavorites
                .widthProperty()
                .addListener((o, a, b) -> Ui.sizeTiles(recordsAndFavorites, 2, 320));
        summary.widthProperty().addListener((o, a, b) -> Ui.sizeStats(summary, 180));
    }

    @Override
    protected void showRecords(Map<ArcadeMode, Integer> personal, String status) {
        records.getChildren().remove(1, records.getChildren().size());
        records.getChildren().add(Ui.label(status, "small,muted"));
        for (GameDefinition game : GameCatalog.GAMES) {
            Label heading = Ui.label(game.title(), "secondary");
            records.getChildren().add(heading);
            for (ArcadeMode mode : ArcadeMode.forGame(game.id())) {
                Label title = Ui.label(mode.toString(), "small,muted");
                title.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(title, Priority.ALWAYS);
                Integer value = personal.get(mode);
                String scoreText = value == null && !personal.isEmpty() ? "Unavailable"
                        : value != null && value > 0 ? DisplayFormats.number(value) : "—";
                Label score = new Label(scoreText);
                score.getStyleClass().add("score-cell");
                HBox row = Ui.row(title, score);
                row.getStyleClass().add("record-row");
                records.getChildren().add(row);
            }
        }
    }

    @Override
    protected void showHistory(List<GameResult> runs, String status) {
        boolean available = DashboardActivity.historyAvailable(status);
        summary.getChildren().setAll(
                Ui.stat("game", "Games played", available ? DisplayFormats.number(runs.size()) : "—", status),
                Ui.stat("clock", "Time played", available ? DisplayFormats.preciseDuration(DashboardActivity.playtime(runs)) : "—", status),
                Ui.stat("star", "Most-played game", DashboardActivity.mostPlayed(runs), status));
        Ui.sizeStats(summary, 180);
        recent.getChildren().setAll(DashboardActivity.recent(runs, available ? "No completed runs yet." : status));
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
}
