package edu.farmingdale.csc311capstone.MoleMiner;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Runs Mole Miner by itself in its own window, for testing before it is added to the arcade menu.
 * (It starts JavaFX with Platform.startup, so it works without being listed in module-info.java.)
 */
public final class MoleMinerLauncher {
    private MoleMinerLauncher() { }

    public static void main(String[] args) {
        Platform.startup(() -> {
            Stage stage = new Stage();
            MoleMinerView view = new MoleMinerView();
            view.setOnExit(Platform::exit);
            stage.setScene(new Scene(view, MoleMinerView.CANVAS_WIDTH, MoleMinerView.CANVAS_HEIGHT));
            stage.setTitle("Mole Miner");
            stage.setResizable(false);
            stage.setOnCloseRequest(e -> Platform.exit());
            stage.show();
        });
    }
}
