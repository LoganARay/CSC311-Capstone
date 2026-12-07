package edu.farmingdale.csc311capstone.dashboard;

import edu.farmingdale.csc311capstone.SceneSwitcher;
import edu.farmingdale.csc311capstone.HelloApplication;

import javafx.animation.FadeTransition;
import javafx.fxml.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.*;
import java.util.*;

public final class ArcadeShellController {
    private static final Map<String, String> PAGE_ICONS = Map.of(
            "Home", "home", "Leaderboards", "trophy", "Statistics", "stats",
            "Profile", "profile", "Settings", "settings");
    @FXML private BorderPane root;
    @FXML private VBox sidebar, navigation;
    @FXML private HBox brand;
    @FXML private ScrollPane scroll;
    @FXML private StackPane pageHost;
    @FXML private Label pageTitle, pageDescription, sidebarMark;
    @FXML private Button accountButton;
    private final Map<String, Button> nav = new LinkedHashMap<>();
    private final Map<String, Parent> pages = new HashMap<>();
    private final Map<String, PageController> controllers = new HashMap<>();
    private final DashboardPreferences preferences;

    public ArcadeShellController() {
        this(new DashboardPreferences());
    }

    ArcadeShellController(DashboardPreferences preferences) {
        this.preferences = preferences;
    }

    private DashboardData data = DashboardData.unavailable();
    private String active;
    private FadeTransition transition;

    @FXML
    private void initialize() {
        root.setUserData(this);
        Ui.brand(brand);
        sidebarMark.setGraphic(Icons.of("mascot"));
        String[] names = {"Home", "Leaderboards", "Statistics", "Profile", "Settings"};
        for (int i = 0; i < names.length; i++) {
            String name = names[i];
            Button b = Ui.button(name, () -> showPage(name), "nav-button");
            b.setId("nav-" + name.toLowerCase(Locale.ROOT));
            b.setGraphic(Icons.of(PAGE_ICONS.get(name)));
            b.setMaxWidth(Double.MAX_VALUE);
            nav.put(name, b);
            navigation.getChildren().add(b);
        }
        updateAccount();
        root.widthProperty()
                .addListener((o, a, b) -> sidebar.setPrefWidth(b.doubleValue() < 1150 ? 168 : 180));
        showPage("Home");
    }

    public void showPage(String name) {
        try {
            if (!pages.containsKey(name)) {
                String file = name.toLowerCase(Locale.ROOT) + "-view.fxml";
                var resource = getClass().getResource(file);
                if (resource == null) throw new FileNotFoundException(file);
                FXMLLoader loader = new FXMLLoader(resource);
                Parent page = loader.load();
                pages.put(name, page);
                controllers.put(name, loader.getController());
            }
            if (transition != null) transition.stop();
            if (active != null) controllers.get(active).onHidden();
            pageHost.getChildren().setAll(pages.get(name));
            active = name;
            controllers.get(name).attach(this);
            nav.forEach(
                    (key, b) -> {
                        b.getStyleClass().remove("selected");
                        if (key.equals(name)) b.getStyleClass().add("selected");
                        b.setAccessibleText(key.equals(name) ? key + ", current page" : key);
                    });
            pageTitle.setGraphic(Icons.of(PAGE_ICONS.get(name)));
            pageTitle.setText(name.equals("Leaderboards") ? "HIGH SCORES" : name.toUpperCase(Locale.ROOT));
            pageDescription.setText(switch (name) {
                case "Home" -> data.player().map(p -> "Welcome back, " + p.displayName() + ".")
                        .orElse("Browse the arcade library.");
                case "Leaderboards" -> "Rankings by game";
                case "Statistics" -> "Session history and game records";
                case "Profile" -> "Player identity and personal scores";
                default -> "Arcade preferences and account controls";
            });
            scroll.setVvalue(0);
            pageHost.setOpacity(1);
            if (preferences.animate()) {
                transition = new FadeTransition(Duration.millis(160), pageHost);
                transition.setFromValue(.6);
                transition.setToValue(1);
                transition.play();
            }
        } catch (IOException ex) {
            if (active == null) {
                pageHost.getChildren().setAll(
                        Ui.empty("game", "This page could not open", "Return Home and try again."));
            }
            ex.printStackTrace();
        }
    }

    public void launch(GameDefinition game) {
        try {
            SceneSwitcher.switchTo(root, game.route(), game.title());
        } catch (RuntimeException failure) {
            failure.printStackTrace();
            Alert a =
                    new Alert(
                            Alert.AlertType.ERROR,
                            "Could not open " + game.title() + ". Please try again.",
                            ButtonType.OK);
            a.initOwner(root.getScene().getWindow());
            a.getDialogPane().getStyleClass().add("arcade-root");
            a.getDialogPane()
                    .getStylesheets()
                    .add(getClass().getResource("arcade-theme.css").toExternalForm());
            a.showAndWait();
        }
    }

    @FXML
    public void openAccount() {
        if (data.player().isPresent()) showPage("Profile");
        else SceneSwitcher.showLogin((Stage) root.getScene().getWindow());
    }

    public void signIn(String username) {
        edu.farmingdale.csc311capstone.ArcadeRecords.usePlayer(
                edu.farmingdale.csc311capstone.Database.ArcadeApi.playerFor(username));
        edu.farmingdale.csc311capstone.Database.ArcadeApi.onExpiration(player -> javafx.application.Platform.runLater(() -> {
            if (edu.farmingdale.csc311capstone.ArcadeRecords.currentPlayer() != player) return;
            signOut();
            pageDescription.setText("Your session expired. Sign in again to use online records.");
        }));
        String verifiedName = edu.farmingdale.csc311capstone.ArcadeRecords.currentPlayer().username();
        HelloApplication.username = verifiedName;
        setData(new DashboardData(Optional.of(new DashboardData.Player(verifiedName, verifiedName, null, "")),
                List.of(), List.of(), false, false));
    }

    public void signOut() {
        edu.farmingdale.csc311capstone.Database.ArcadeApi.logout();
        edu.farmingdale.csc311capstone.ArcadeRecords.usePlayer(edu.farmingdale.csc311capstone.GameResult.Player.guest());
        HelloApplication.username = "no_user";
        setData(new DashboardData(Optional.empty(), List.of(), data.rankings(),
                false, data.rankingsAvailable()));
    }

    public DashboardPreferences preferences() {
        return preferences;
    }

    public DashboardData data() {
        return data;
    }

    /** Replaces the presentation snapshot and refreshes the current page. */
    public void setData(DashboardData snapshot) {
        data = Objects.requireNonNull(snapshot);
        updateAccount();
        if (active != null) showPage(active);
    }

    private void updateAccount() {
        Label avatar = Ui.label("", "small-avatar");
        avatar.setGraphic(Icons.player(data.player().isEmpty(), 1));
        accountButton.setGraphic(avatar);
        accountButton.setText(data.player().map(p -> "Player · " + p.displayName()).orElse("Guest · Sign in"));
        accountButton.setTooltip(Ui.tooltip(data.player().map(p -> "Open profile for " + p.username())
                .orElse("Sign in to " + SceneSwitcher.MENU_TITLE)));
    }

    public BorderPane root() {
        return root;
    }

    public void suspend() {
        if (transition != null) transition.stop();
        pageHost.setOpacity(1);
        if (active != null) controllers.get(active).onHidden();
    }

    public void resume() {
        if (active != null) controllers.get(active).attach(this);
    }
}
