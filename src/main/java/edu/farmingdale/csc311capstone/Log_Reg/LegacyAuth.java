package edu.farmingdale.csc311capstone.Log_Reg;

import edu.farmingdale.csc311capstone.Database.ArcadeApi;
import edu.farmingdale.csc311capstone.SceneSwitcher;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;

final class LegacyAuth {
    private LegacyAuth() {}

    static void submit(TextField username, TextField password, Button submit, Button alternate, boolean register) {
        if (submit.isDisabled()) return;
        String name = username.getText();
        String secret = password.getText();
        submit.setDisable(true);
        alternate.setDisable(true);
        ArcadeApi.authenticate(name, secret, register).whenComplete((accepted, failure) -> Platform.runLater(() -> {
            password.clear();
            submit.setDisable(false);
            alternate.setDisable(false);
            if (submit.getScene() == null || submit.getScene().getWindow() == null) return;
            if (Boolean.TRUE.equals(accepted)) {
                SceneSwitcher.showSignedInMenu(submit, name);
                return;
            }
            String message = failure == null
                    ? (register ? "That username is already taken." : "The username or password was incorrect.")
                    : switch (ArcadeApi.status(failure)) {
                        case 400 -> "Check the username and password requirements.";
                        case 429 -> "Too many attempts. Wait a minute and try again.";
                        default -> "Account services are unavailable. Try again shortly.";
                    };
            var alert = new Alert(Alert.AlertType.WARNING, message);
            alert.initOwner(submit.getScene().getWindow());
            alert.show();
        }));
    }
}
