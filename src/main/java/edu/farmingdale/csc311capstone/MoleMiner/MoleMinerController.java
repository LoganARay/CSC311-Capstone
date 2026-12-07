package edu.farmingdale.csc311capstone.MoleMiner;

import edu.farmingdale.csc311capstone.SceneSwitcher;
import javafx.fxml.FXML;
import javafx.scene.layout.StackPane;

/**
 * Opens Mole Miner from the arcade menu (moleminer-view.fxml). It puts the game in the window, and Esc on
 * the game's title screen goes back to the menu.
 */
public class MoleMinerController {

    /** Room left for the title bar and a small gap when the game is scaled to the screen. */
    private static final double WINDOW_EXTRA_HEIGHT = 60;

    @FXML
    private StackPane root;

    @FXML
    private void initialize() {
        MoleMinerView view = new MoleMinerView();
        view.setOnExit(() -> SceneSwitcher.showMenu(view));
        // Scaled up so the window reaches about from the top of the screen to the bottom. The game is still
        // drawn at its normal size, so nothing else changes.
        var monitor = javafx.stage.Screen.getPrimary().getVisualBounds();
        double scale = Math.min((monitor.getHeight() - WINDOW_EXTRA_HEIGHT) / MoleMinerView.CANVAS_HEIGHT,
                monitor.getWidth() / MoleMinerView.CANVAS_WIDTH);
        if (scale > 1.0) {
            view.getTransforms().add(new javafx.scene.transform.Scale(scale, scale));
            root.getChildren().add(new javafx.scene.Group(view));
            root.setPrefSize(javafx.scene.layout.Region.USE_COMPUTED_SIZE, javafx.scene.layout.Region.USE_COMPUTED_SIZE);
        } else {
            root.getChildren().add(view);
        }
    }
}
