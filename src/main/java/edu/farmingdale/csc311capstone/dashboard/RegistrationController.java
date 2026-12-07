package edu.farmingdale.csc311capstone.dashboard;

import edu.farmingdale.csc311capstone.SceneSwitcher;

import javafx.fxml.FXML;
import javafx.stage.Stage;

public final class RegistrationController extends AuthController {
    @FXML
    private void login() {
        if (isSubmitting()) return;
        clearSecrets();
        SceneSwitcher.showLogin((Stage) root.getScene().getWindow());
    }
}
