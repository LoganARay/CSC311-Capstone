package edu.farmingdale.csc311capstone.dashboard;

import java.util.Locale;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public final class GameCard extends VBox {
    public GameCard(GameDefinition game, Runnable launch) {
        getStyleClass().add("game-card");
        setStyle("-cabinet-accent: " + game.accent() + ";");
        setId("card-" + game.id());
        setMinWidth(0);
        setMaxWidth(Double.MAX_VALUE);
        ArcadeArt art = new ArcadeArt(game.id());
        StackPane display = new StackPane(art);
        display.getStyleClass().add("cabinet-display");
        display.setPrefHeight(112);
        display.setMaxHeight(112);
        Label name = Ui.label(game.title().toUpperCase(Locale.ROOT), "game-title");
        Label category = Ui.label(game.category(), "category-label");
        Label description = Ui.label(game.description(), "card-description");
        description.setMinHeight(32);
        Button play = Ui.button("PLAY", launch, "play-button");
        play.setId("play-" + game.id());
        play.setAccessibleText("Play " + game.title());
        play.setTooltip(Ui.tooltip("Launch " + game.title()));
        play.setMaxWidth(Double.MAX_VALUE);
        VBox copy = new VBox(5, name, category, description, play);
        copy.getStyleClass().add("card-copy");
        getChildren().addAll(display, copy);
    }
}
