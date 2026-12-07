package edu.farmingdale.csc311capstone.dashboard;

import edu.farmingdale.csc311capstone.SceneSwitcher;
import edu.farmingdale.csc311capstone.Database.ArcadeApi;

import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;

public abstract class AuthController {
    @FXML protected ScrollPane root;
    @FXML private HBox layout, brand;
    @FXML private VBox copy, formArea;
    @FXML private StackPane artwork;
    @FXML protected TextField username;
    @FXML protected PasswordField password, confirm;
    @FXML protected TextField visiblePassword, visibleConfirm;
    @FXML protected Label feedback;
    @FXML private Button showPassword, showConfirm, submitButton;
    @FXML private ProgressIndicator loading;
    private Task<Boolean> request;

    @FunctionalInterface
    interface AccountRequest {
        boolean submit(String username, String password, boolean registration) throws Exception;
    }

    AccountRequest accountRequest = (name, secret, registration) ->
            ArcadeApi.authenticate(name, secret, registration).join();

    @FXML
    private void initialize() {
        root.setUserData(this);
        Ui.brand(brand);
        artwork.getChildren().add(new ArcadeArt("cabinet"));
        configureVisibility(password, visiblePassword, showPassword);
        if (confirm != null) configureVisibility(confirm, visibleConfirm, showConfirm);
        layout.widthProperty()
                .addListener(
                        (o, a, b) -> {
                            double w = b.doubleValue();
                            double left = Math.floor(w * (w < 1100 ? .38 : .5));
                            copy.setPrefWidth(left);
                            copy.setMinWidth(0);
                            copy.setMaxWidth(left);
                            formArea.setPrefWidth(w - left);
                            formArea.setMinWidth(0);
                            formArea.setMaxWidth(w - left);
                        });
    }

    private void configureVisibility(PasswordField hidden, TextField visible, Button button) {
        visible.textProperty().bindBidirectional(hidden.textProperty());
        button.setOnAction(
                e -> {
                    boolean show = !visible.isVisible();
                    visible.setVisible(show);
                    visible.setManaged(show);
                    hidden.setVisible(!show);
                    hidden.setManaged(!show);
                    button.setText(show ? "Hide" : "Show");
                    button.setAccessibleText(show ? "Hide password" : "Show password");
                    if (show) visible.requestFocus();
                    else hidden.requestFocus();
                });
    }

    public void setBusy(boolean busy) {
        submitButton.setDisable(busy);
        showPassword.setDisable(busy);
        if (showConfirm != null) showConfirm.setDisable(busy);
        loading.setVisible(busy);
        loading.setManaged(busy);
        username.setDisable(busy);
        password.setDisable(busy);
        visiblePassword.setDisable(busy);
        if (confirm != null) {
            confirm.setDisable(busy);
            visibleConfirm.setDisable(busy);
        }
    }

    public void showAuthenticationError(String message) {
        setBusy(false);
        feedback.getStyleClass().remove("error");
        feedback.getStyleClass().add("error");
        feedback.setText(message);
    }

    @FXML
    protected void submit() {
        if (request != null) return;
        String name = username.getText();
        String secret = password.getText();
        boolean registration = confirm != null;
        List<String> errors = registration
                ? FormValidation.registration(name, secret, confirm.getText())
                : FormValidation.login(name, secret);
        feedback.getStyleClass().remove("error");
        if (!errors.isEmpty()) {
            showAuthenticationError(String.join("\n", errors));
            return;
        }
        if (registration && (name.length() < 4 || name.length() > 20
                || secret.length() < 8 || secret.length() > 20)) {
            showAuthenticationError("Use 4–20 characters for your username and 8–20 for your password.");
            return;
        }

        Scene scene = root.getScene();
        Task<Boolean> task = new Task<>() {
            @Override
            protected Boolean call() throws Exception {
                return accountRequest.submit(name, secret, registration);
            }
        };
        request = task;
        setBusy(true);
        feedback.setText(registration ? "Creating your account…" : "Signing in…");
        task.setOnSucceeded(event -> {
            request = null;
            if (scene.getWindow() == null) return;
            setBusy(false);
            clearSecrets();
            if (task.getValue()) SceneSwitcher.showSignedInMenu(root, name);
            else showAuthenticationError(registration
                    ? "That username is already taken."
                    : "The username or password was incorrect.");
        });
        task.setOnFailed(event -> {
            request = null;
            if (scene.getWindow() == null) return;
            clearSecrets();
            int status = ArcadeApi.status(task.getException());
            showAuthenticationError(switch (status) {
                case 400 -> "Check the username and password requirements and try again.";
                case 429 -> "Too many attempts. Wait a minute and try again.";
                default -> "Account services may be starting up or unavailable. Try again or continue as a guest.";
            });
        });
        Thread.ofVirtual().name("arcade-authentication").start(task);
    }

    @FXML
    protected void guest() {
        if (request != null) return;
        clearSecrets();
        javafx.stage.Stage stage = (javafx.stage.Stage) root.getScene().getWindow();
        SceneSwitcher.showMenu(root);
        if (stage.getScene().getRoot().getUserData() instanceof ArcadeShellController shell) shell.signOut();
    }

    protected boolean isSubmitting() {
        return request != null;
    }

    protected void clearSecrets() {
        password.clear();
        if (confirm != null) confirm.clear();
    }
}
