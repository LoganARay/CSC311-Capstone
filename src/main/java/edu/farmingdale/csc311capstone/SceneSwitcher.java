package edu.farmingdale.csc311capstone;

import edu.farmingdale.csc311capstone.dashboard.ArcadeShellController;
import edu.farmingdale.csc311capstone.dashboard.DashboardPreferences;

import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.*;
import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.*;

import java.io.*;

/** Scene-level navigation. Dashboard state belongs to the Stage and survives game round trips. */
public final class SceneSwitcher {
    public static final String MENU_VIEW = "hello-view.fxml";
    public static final String MENU_TITLE = "CSC311 Arcade";
    private static final String LOGIN_VIEW = "dashboard/login-view.fxml";
    private static final String LOGIN_TITLE = "Arcade · Log in";
    private static final String STATE_KEY = SceneSwitcher.class.getName() + ".dashboard";

    private static final class DashboardWindow {
        private Scene scene;
        private Rectangle2D windowedBounds;
        private boolean maximized;
        private boolean tracking;
        private boolean capturePending;
        private boolean restorePending;

        DashboardWindow(Stage stage, Scene scene) {
            this.scene = scene;
            capture(stage);
            InvalidationListener geometryChanged = observable -> {
                if (!tracking || capturePending) return;
                capturePending = true;
                // Coalesce native bounds updates with a maximize or restore notification.
                Platform.runLater(() -> {
                    capturePending = false;
                    if (tracking && !restorePending && !stage.isMaximized()) capture(stage);
                });
            };
            stage.widthProperty().addListener(geometryChanged);
            stage.heightProperty().addListener(geometryChanged);
            stage.xProperty().addListener(geometryChanged);
            stage.yProperty().addListener(geometryChanged);
            stage.maximizedProperty().addListener((observable, before, after) -> {
                if (!tracking || after) return;
                restorePending = true;
                // JavaFX 25 on macOS can still report maximized bounds after restoring.
                Platform.runLater(() -> {
                    if (!restorePending) return;
                    restorePending = false;
                    if (tracking && !stage.isMaximized()) setBounds(stage, windowedBounds);
                });
            });
        }

        private void capture(Stage stage) {
            windowedBounds = new Rectangle2D(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight());
        }

        void leave(Stage stage) {
            maximized = stage.isMaximized();
            if (!maximized && !restorePending) capture(stage);
            tracking = false;
            restorePending = false;
        }

        void restore(Stage stage) {
            Parent root = scene.getRoot();
            var stylesheets = java.util.List.copyOf(scene.getStylesheets());
            // A fresh scene reapplies CSS after the dashboard has been off the stage.
            scene.setRoot(new Group());
            scene = new Scene(root);
            scene.getStylesheets().setAll(stylesheets);
            stage.setScene(scene);
            stage.setTitle(MENU_TITLE);
            setDashboardMinimum(stage, screenFor(stage));
            setBounds(stage, windowedBounds);
            if (maximized) stage.setMaximized(true);
            tracking = true;
        }
    }

    private SceneSwitcher() {}

    public static void switchTo(Node source, String fxml, String title) {
        switchTo((Stage) source.getScene().getWindow(), fxml, title);
    }

    public static void showLogin(Stage stage) {
        switchTo(stage, LOGIN_VIEW, LOGIN_TITLE);
    }

    private static void switchTo(Stage stage, String fxml, String title) {
        if (MENU_VIEW.equals(fxml)
                && stage.getProperties().get(STATE_KEY) instanceof DashboardWindow state) {
            if (stage.getScene() == state.scene) return;
            if (stage.isMaximized()) stage.setMaximized(false);
            state.restore(stage);
            ((ArcadeShellController) state.scene.getRoot().getUserData()).resume();
            state.scene.getRoot().requestFocus();
            return;
        }
        var resource = SceneSwitcher.class.getResource(fxml);
        if (resource == null) throw new IllegalArgumentException("Missing FXML resource: " + fxml);
        FXMLLoader loader = new FXMLLoader(resource);
        Parent root;
        try {
            root = loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not load " + fxml, e);
        }
        // Load first so a broken destination never destroys the current scene.
        if (stage.getScene() != null
                && stage.getScene().getRoot().getUserData() instanceof ArcadeShellController shell) {
            shell.suspend();
            if (stage.getProperties().get(STATE_KEY) instanceof DashboardWindow state) {
                state.leave(stage);
            }
        }
        if ("tetris-home.fxml".equals(fxml) || "tetris-view.fxml".equals(fxml)) {
            Button back = new Button("← Back to Arcade");
            back.setId("tetris-back-to-arcade");
            back.setOnAction(e -> showMenu(back));
            HBox toolbar = new HBox(back);
            toolbar.setStyle("-fx-padding: 10; -fx-background-color: #111421;");
            back.setStyle(
                    "-fx-background-color: #302544; -fx-text-fill: #F2F2F7; -fx-padding: 8 14;");
            BorderPane frame = new BorderPane(root);
            frame.setTop(toolbar);
            root = frame;
        }
        if (stage.isMaximized()) stage.setMaximized(false);
        boolean dashboard = MENU_VIEW.equals(fxml);
        boolean auth = fxml.startsWith("dashboard/");
        stage.setMinWidth(0);
        stage.setMinHeight(0);
        Scene scene = new Scene(root);
        if (dashboard || auth) {
            // Keep the theme registered when the cached dashboard scene is detached and reattached.
            scene.getStylesheets().setAll(root.getStylesheets());
            root.getStylesheets().clear();
        }
        stage.setScene(scene);
        stage.setTitle(dashboard ? MENU_TITLE : title);
        if (dashboard) {
            ArcadeShellController shell = loader.getController();
            var preferences = shell.preferences().current();
            applyDashboardSize(stage, preferences.size());
            DashboardWindow state = new DashboardWindow(stage, scene);
            stage.getProperties().put(STATE_KEY, state);
            if (preferences.startMaximized()) stage.setMaximized(true);
            state.tracking = true;
        } else if (auth) {
            applyDashboardSize(stage, DashboardPreferences.DEFAULTS.size());
        } else {
            stage.sizeToScene();
            stage.centerOnScreen();
        }
        root.requestFocus();
    }

    public static void showMenu(Node source) {
        switchTo(source, MENU_VIEW, MENU_TITLE);
    }

    public static void showSignedInMenu(Node source, String username) {
        Stage stage = (Stage) source.getScene().getWindow();
        switchTo(stage, MENU_VIEW, MENU_TITLE);
        ArcadeShellController shell = (ArcadeShellController) stage.getScene().getRoot().getUserData();
        shell.signIn(username);
    }

    public static void applyDashboardSize(Stage stage, String size) {
        if (stage.isMaximized()) stage.setMaximized(false);
        String[] dimensions = size.split(" × ");
        Rectangle2D screen = screenFor(stage);
        setDashboardMinimum(stage, screen);
        double width = Math.min(Integer.parseInt(dimensions[0]), screen.getWidth());
        double height = Math.min(Integer.parseInt(dimensions[1]), screen.getHeight());
        Rectangle2D bounds = new Rectangle2D(
                screen.getMinX() + (screen.getWidth() - width) / 2,
                screen.getMinY() + (screen.getHeight() - height) / 2, width, height);
        if (stage.getProperties().get(STATE_KEY) instanceof DashboardWindow state && state.tracking) {
            state.windowedBounds = bounds;
            state.restorePending = false;
        }
        setBounds(stage, bounds);
    }

    private static Rectangle2D screenFor(Stage stage) {
        if (Double.isFinite(stage.getX()) && Double.isFinite(stage.getY())) {
            var screens = Screen.getScreensForRectangle(stage.getX(), stage.getY(),
                    Math.max(1, stage.getWidth()), Math.max(1, stage.getHeight()));
            if (!screens.isEmpty()) return screens.getFirst().getVisualBounds();
        }
        return Screen.getPrimary().getVisualBounds();
    }

    private static void setDashboardMinimum(Stage stage, Rectangle2D screen) {
        stage.setMinWidth(Math.min(900, screen.getWidth()));
        stage.setMinHeight(Math.min(650, screen.getHeight()));
    }

    private static void setBounds(Stage stage, Rectangle2D bounds) {
        stage.setWidth(bounds.getWidth());
        stage.setHeight(bounds.getHeight());
        stage.setX(bounds.getMinX());
        stage.setY(bounds.getMinY());
    }
}
