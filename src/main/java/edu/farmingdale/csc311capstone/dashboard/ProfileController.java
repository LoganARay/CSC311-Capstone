package edu.farmingdale.csc311capstone.dashboard;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public final class ProfileController extends PageController {
    @FXML private TilePane summary, recordsAndFavorites;
    @FXML private VBox recent;
    @FXML private Label avatar, playerName, playerHandle, playerDescription, memberSince;
    @FXML private Button accountAction;

    @FXML
    private void initialize() {
        Ui.statGrid(summary);
        VBox records = Ui.card("PERSONAL RECORDS");
        records.setSpacing(4);
        for (GameDefinition game : GameCatalog.GAMES) {
            ArcadeArt art = new ArcadeArt(game.id());
            art.setPrefSize(52, 30);
            art.setMaxSize(52, 30);
            Label title = Ui.label(game.title(), "secondary");
            title.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(title, Priority.ALWAYS);
            Label score = new Label("—");
            score.getStyleClass().add("score-cell");
            HBox row = Ui.row(art, title, score);
            row.getStyleClass().add("record-row");
            records.getChildren().add(row);
        }
        records.getChildren()
                .add(
                        Ui.label(
                                "Game and mode records will appear with account history.",
                                "small,muted"));
        VBox favorites = Ui.card(
                "FAVORITE GAMES",
                Ui.empty("game", "No favorites available", "Play counts require session history."));
        recordsAndFavorites.getChildren().addAll(records, favorites);
        recordsAndFavorites
                .widthProperty()
                .addListener((o, a, b) -> Ui.sizeTiles(recordsAndFavorites, 2, 320));
        recent.getChildren()
                .add(
                        Ui.empty(
                                "clock",
                                "No recent activity",
                                "Session history is currently unavailable."));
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
