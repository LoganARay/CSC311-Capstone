package edu.farmingdale.csc311capstone.MoleMiner;

import edu.farmingdale.csc311capstone.SceneSwitcher;
import javafx.fxml.FXML;
import javafx.scene.layout.StackPane;

/**
 * Opens Mole Miner from the arcade menu (moleminer-view.fxml). It puts the game in the window, and Esc on
 * the game's title screen goes back to the menu.
 */
public class MoleMinerController {

    @FXML
    private StackPane root;

    @FXML
    private void initialize() {
        MoleMinerView view = new MoleMinerView();
        view.setOnExit(() -> SceneSwitcher.showMenu(view));
        root.getChildren().add(view);
    }
}
