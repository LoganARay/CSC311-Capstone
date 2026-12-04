package edu.farmingdale.csc311capstone;

import edu.farmingdale.csc311capstone.dashboard.ArcadeShellController;
import javafx.application.Application;
import javafx.stage.Stage;

public class HelloApplication extends Application {
    public static String username = "no_user";
    private Stage primaryStage;

    @Override
    public void start(Stage stage) {
        primaryStage = stage;
        SceneSwitcher.showLogin(stage);
        stage.show();
    }

    @Override
    public void stop() {
        ArcadeAudio.stopAll();
        if (primaryStage == null || primaryStage.getScene() == null) return;
        if (primaryStage.getScene().getRoot().getUserData() instanceof ArcadeShellController shell) {
            shell.suspend();
        }
        primaryStage.setScene(null);
    }

    public static void main(String[] args) {
        launch();
    }
}
