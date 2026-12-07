package edu.farmingdale.csc311capstone.dashboard;

import edu.farmingdale.csc311capstone.*;

import javafx.animation.PauseTransition;
import javafx.application.*;
import javafx.geometry.Rectangle2D;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Screen;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.function.BooleanSupplier;

import javax.imageio.ImageIO;

/**
 * Runs real controls, CSS and scene transitions on an undisplayed stage in a separate JVM.
 */
public final class DashboardSceneProbe {
    public static void main(String[] args) {
        Application.launch(ProbeApp.class, args);
        if (ProbeApp.failed) System.exit(1);
    }

    public static final class ProbeApp extends Application {
        private Stage stage;
        private Parent dashboard;
        private ArcadeShellController shell;
        private final Deque<Runnable> steps = new ArrayDeque<>();
        private static boolean failed;
        private Path output;
        private int checks;
        private int nextDelay = 220;

        @Override
        public void start(Stage stage) throws Exception {
            this.stage = stage;
            Platform.setImplicitExit(false);
            Thread.currentThread().setUncaughtExceptionHandler((t, e) -> fail(e));
            String screenshots = System.getProperty("arcade.screenshots");
            if (screenshots != null) {
                output = Path.of(screenshots);
                Files.createDirectories(output);
            }
            new DashboardPreferences().save(
                    new DashboardPreferences.Values(false, true, true, "1024 × 768"));
            SceneSwitcher.showLogin(stage);
            findButton(stage.getScene().getRoot(), "Continue as guest").fire();
            dashboard = stage.getScene().getRoot();
            shell = (ArcadeShellController) dashboard.getUserData();
            check(!stage.isShowing(), "Stage is undisplayed");
            check(stage.isMaximized(), "Saved maximize preference applied on entry");
            stage.setMaximized(false);
            check(Math.abs(stage.getWidth() - preferredWidth(1024)) < 3,
                    "Saved windowed size applied on entry");
            shell.preferences().reset();
            steps.add(
                    () -> {
                        shot(dashboard, "home", 1440, 900);
                        check(
                                dashboard.lookupAll(".game-card").size() == GameCatalog.GAMES.size(),
                                "Entire game catalog rendered");
                        var grid = (TilePane) dashboard.lookup("#library");
                        check(columns(grid) == 3, "Three columns at 1440");
                        shot(dashboard, "home-1280", 1280, 800);
                        check(columns(grid) == 3, "Three columns at 1280");
                        shot(dashboard, "home-1024", 1024, 768);
                        check(columns(grid) == 3, "Three columns at 1024");
                        shot(dashboard, "home-900", 900, 650);
                        check(columns(grid) == 2, "Two columns at 900");
                        check(
                                dashboard.lookup("#nav-settings").isVisible(),
                                "Sidebar accessible at minimum size");
                    });
            steps.add(
                    () -> {
                        TextField search = (TextField) dashboard.lookup("#search");
                        search.setText("PaC-MaN");
                        check(
                                dashboard.lookupAll(".game-card").size() == 1,
                                "Search is case insensitive");
                        shot(dashboard, "home-search", 1440, 900);
                        search.setText("zzzz");
                        check(dashboard.lookupAll(".game-card").isEmpty(), "No results state");
                        shot(dashboard, "home-no-results", 1024, 768);
                        findButton(dashboard, "Reset filters").fire();
                        check(
                                search.getText().isEmpty()
                                        && dashboard.lookupAll(".game-card").size() == GameCatalog.GAMES.size(),
                                "Reset search and filters action");
                        search.setText("Pong");
                        findButton(dashboard, "×").fire();
                        check(search.getText().isEmpty(), "Clear search action");
                        ((ToggleButton) dashboard.lookup("#filter-puzzle")).fire();
                        check(dashboard.lookupAll(".game-card").size() == 1, "Puzzle filter");
                        ((ToggleButton) dashboard.lookup("#filter-all-games")).fire();
                        ((ComboBox<?>) dashboard.lookup("#sort")).getSelectionModel().select(1);
                        check(
                                ((TilePane) dashboard.lookup("#library"))
                                        .getChildren()
                                        .getFirst()
                                        .getId()
                                        .equals("card-blackjack"),
                                "Name sort");
                        ((ComboBox<?>) dashboard.lookup("#sort")).getSelectionModel().selectFirst();
                    });
            for (String page : List.of("Leaderboards", "Statistics", "Profile", "Settings")) {
                steps.add(
                        () -> {
                            fire("nav-" + page.toLowerCase(Locale.ROOT));
                        });
                steps.add(
                        () -> {
                            shot(dashboard, page.toLowerCase(Locale.ROOT), 1440, 900);
                            check(
                                    ((Label) dashboard.lookup("#pageTitle")).getText().equals(
                                            page.equals("Leaderboards") ? "HIGH SCORES" : page.toUpperCase(Locale.ROOT)),
                                    page + " navigation");
                            for (Node table : dashboard.lookupAll(".table-view"))
                                check(
                                        ((TableView<?>) table).getItems().isEmpty(),
                                        "No fabricated table data");
                        });
                steps.add(
                        () -> {
                            shot(dashboard, page.toLowerCase(Locale.ROOT) + "-1280", 1280, 800);
                            shot(dashboard, page.toLowerCase(Locale.ROOT) + "-1024", 1024, 768);
                            shot(dashboard, page.toLowerCase(Locale.ROOT) + "-900", 900, 650);
                            fullPage(page.toLowerCase(Locale.ROOT) + "-full");
                        });
            }
            for (String tab : List.of("Account", "Display", "About", "General")) {
                steps.add(() -> fire("settings-" + tab.toLowerCase(Locale.ROOT)));
                steps.add(
                        () -> {
                            check(
                                    all((Parent) dashboard.lookup("#body")).stream()
                                            .filter(Label.class::isInstance)
                                            .map(Label.class::cast)
                                            .anyMatch(
                                                    l ->
                                                            l.getText()
                                                                    .equals(
                                                                            tab.equals("About")
                                                                                    ? "ARCADE FRENZY"
                                                                                    : tab
                                                                                            + " Settings")),
                                    "Settings tab content: " + tab);
                            shot(dashboard, "settings-" + tab.toLowerCase(Locale.ROOT), 1440, 900);
                            shot(dashboard, "settings-" + tab.toLowerCase(Locale.ROOT) + "-900", 900, 650);
                        });
            }
            steps.add(() -> {
                fire("nav-leaderboards");
                var ranking = new DashboardData.Ranking(1, "probe-player", "pong", "Classic",
                        50, LocalDate.of(2026, 1, 1));
                var player = new DashboardData.Player("probe-player", "probe-player", null, "");
                shell.setData(new DashboardData(Optional.of(player), List.of(), List.of(ranking), false, true));
                ComboBox<?> games = (ComboBox<?>) dashboard.lookup("#leaderboard-game");
                games.getSelectionModel().select(games.getItems().indexOf("Pong"));
                TableView<?> rankings = (TableView<?>) dashboard.lookup("#rankings");
                check(rankings.getItems().equals(List.of(ranking)), "Game leaderboard renders a supplied ranking");
                check(((Label) dashboard.lookup("#podium-player-1")).getText().equals("probe-player"),
                        "Podium uses supplied ranking data");
                check(((Label) dashboard.lookup("#standing")).getText().contains("#1"),
                        "Personal standing uses the signed-in player's ranking");
                games.getSelectionModel().selectFirst();
                check(rankings.getItems().isEmpty(), "Overall leaderboard requires a scoring contract");
                shell.setData(DashboardData.unavailable());
                fire("nav-settings");
            });
            steps.add(
                    () -> {
                        fire("settings-display");
                        ((ComboBox<?>) dashboard.lookup("#preferred-size"))
                                .getSelectionModel()
                                .select(2);
                        fire("save");
                        check(Math.abs(stage.getWidth() - preferredWidth(1024)) < 3, "Saved window size applied");
                        fire("window-mode");
                        check(stage.isMaximized(), "Settings maximizes the dashboard");
                        fire("window-mode");
                        check(!stage.isMaximized(), "Settings restores the dashboard");
                        check(new DashboardPreferences().current().size().equals("1024 × 768"),
                                "A new preferences instance reads the saved window size");
                        ((ToggleButton) dashboard.lookup("#start-maximized")).fire();
                        fire("save");
                        check(
                                shell.preferences().current().startMaximized(),
                                "Start maximized preference saved");
                        fire("settings-general");
                        ToggleButton reduce = (ToggleButton) dashboard.lookup("#reduce-motion");
                        reduce.fire();
                        check(
                                ((Label) dashboard.lookup("#feedback"))
                                        .getText()
                                        .contains("Unsaved"),
                                "Settings dirty indicator");
                        fire("save");
                        check(shell.preferences().current().reduceMotion(), "Settings save action");
                        fire("reset");
                        check(
                                !((Button) dashboard.lookup("#save")).isDisabled(),
                                "Reset defaults requires save");
                        fire("save");
                        check(
                                shell.preferences().current().equals(DashboardPreferences.DEFAULTS),
                                "Settings reset saved");
                        shell.showPage("Home");
                    });
            List<GameDefinition> navigationGames = new ArrayList<>(GameCatalog.GAMES);
            navigationGames.add(GameCatalog.byId("bomberman"));
            navigationGames.add(GameCatalog.byId("breakout"));
            for (GameDefinition game : navigationGames) {
                double[] window = new double[2];
                steps.add(
                        () -> {
                            ((TextField) dashboard.lookup("#search")).setText(game.title());
                            window[0] = stage.getWidth();
                            window[1] = stage.getHeight();
                            ((Button) dashboard.lookup("#play-" + game.id())).fire();
                            check(
                                    stage.getTitle().equals(game.title()),
                                    "Launched " + game.title());
                            if (game.id().equals("blackjack")) {
                                key(stage.getScene().getRoot(), KeyCode.SPACE);
                                nextDelay = 1700; // Let the TV static clear after skipping the intro.
                            }
                        });
                steps.add(
                        () -> {
                            Parent gameRoot = stage.getScene().getRoot();
                            if (game.id().equals("tetris")) {
                                ((Button) gameRoot.lookup("#baseTetris")).fire();
                                gameRoot = stage.getScene().getRoot();
                                check(gameRoot.lookup("#gamespace") != null, "Tetris gameplay loaded");
                                ((Button) gameRoot.lookup("#main")).fire();
                                gameRoot = stage.getScene().getRoot();
                                check(gameRoot.lookup("#baseTetris") != null, "Tetris game-over action restores its own menu");
                            }
                            if (game.id().equals("pong") || game.id().equals("pacman")) {
                                key(gameRoot, KeyCode.F8);
                                check(all(gameRoot).stream().filter(Button.class::isInstance).map(Button.class::cast)
                                                .map(Button::getText).noneMatch("Developer Tools"::equals),
                                        "Guest developer tools unavailable in " + game.title());
                                String start = game.id().equals("pong") ? "Local Multiplayer" : "Play Classic";
                                findButton(gameRoot, start).fire();
                                key(gameRoot, KeyCode.F9);
                                key(gameRoot, KeyCode.F10);
                                check(all(gameRoot).stream().filter(Label.class::isInstance).map(Label.class::cast)
                                                .noneMatch(label -> label.getText().contains("RECORDS DISABLED")),
                                        "Guest developer shortcuts ignored in " + game.title());
                                key(gameRoot, KeyCode.P);
                                findButton(gameRoot, game.id().equals("pong") ? "Pong Menu" : "Pac-Man Menu").fire();
                            }
                            check(!stage.getScene().getStylesheets().stream().anyMatch(path -> path.endsWith("arcade-theme.css"))
                                            && !gameRoot.getStylesheets().stream().anyMatch(path -> path.endsWith("arcade-theme.css")),
                                    "Dashboard stylesheet isolated from " + game.title());
                            switch (game.id()) {
                                case "moleminer" -> key(gameRoot, KeyCode.ESCAPE);
                                case "invaders" -> {
                                    key(gameRoot, KeyCode.UP);
                                    key(gameRoot, KeyCode.SPACE);
                                }
                                case "snake" -> graphicButton(gameRoot, "QUIT").fire();
                                case "blackjack" -> {
                                    key(gameRoot, KeyCode.UP);
                                    key(gameRoot, KeyCode.ENTER);
                                }
                                case "breakout", "bomberman" -> findButton(gameRoot, "Back to Arcade").fire();
                                case "tetris" -> ((Button) gameRoot.lookup("#mainMenu")).fire();
                                default -> findButton(gameRoot, "Back to Arcade").fire();
                            }
                            if (game.id().equals("snake") || game.id().equals("blackjack")) {
                                check(stage.getScene().getRoot() == gameRoot,
                                        game.title() + " waits for the TV shutdown");
                                key(gameRoot, KeyCode.ENTER);
                                check(stage.getScene().getRoot() == gameRoot,
                                        game.title() + " ignores input during TV shutdown");
                            }
                        });
                after(() -> stage.getScene().getRoot() == dashboard, () -> {
                            check(
                                    stage.getScene().getRoot() == dashboard,
                                    "Retained dashboard after " + game.title());
                            check(
                                    stage.getTitle().equals(SceneSwitcher.MENU_TITLE),
                                    "Restored title");
                            check(dashboard.lookup("#nav-home") != null, "Sidebar restored");
                            check(
                                    ((TextField) dashboard.lookup("#search"))
                                            .getText()
                                            .equals(game.title()),
                                    "Search preserved after " + game.title());
                            check(
                                    Math.abs(stage.getWidth() - window[0]) < 3
                                            && Math.abs(stage.getHeight() - window[1]) < 3,
                                    "Window size restored after " + game.title());
                            ((TextField) dashboard.lookup("#search")).clear();
                        });
            }
            steps.add(() -> {
                shell.launch(GameCatalog.byId("tetris"));
                ((Button) stage.getScene().getRoot().lookup("#leaderboard")).fire();
                Parent rankings = stage.getScene().getRoot();
                rankings.applyCss();
                for (String table : List.of("main", "marathon", "blitz")) {
                    check(rankings.lookup("#" + table) instanceof javafx.scene.control.TableView<?>,
                            "Tetris leaderboard includes " + table);
                }
                ((Button) rankings.lookup("#back")).fire();
                ((Button) stage.getScene().getRoot().lookup("#mainMenu")).fire();
                check(stage.getScene().getRoot() == dashboard, "Return to arcade after Tetris leaderboard");
                for (String mode : List.of("baseTetris", "marathon", "blitz")) {
                    shell.launch(GameCatalog.byId("tetris"));
                    Parent menu = stage.getScene().getRoot();
                    menu.applyCss();
                    ((Button) menu.lookup("#" + mode)).fire();
                    Parent board = stage.getScene().getRoot();
                    board.applyCss();
                    Label record = (Label) board.lookup("#personalBest");
                    String prefix = mode.equals("blitz") ? "Best time" : "Personal best";
                    check(record != null && record.getText().startsWith(prefix),
                            "Tetris " + mode + " launches with its records");
                    ((Button) board.lookup("#retry")).fire();
                    board = stage.getScene().getRoot();
                    board.applyCss();
                    check(((Label) board.lookup("#personalBest")).getText().startsWith(prefix),
                            "Tetris " + mode + " retry retains its records");
                    ((Button) board.lookup("#main")).fire();
                    ((Button) stage.getScene().getRoot().lookup("#mainMenu")).fire();
                    check(stage.getScene().getRoot() == dashboard, "Return to arcade after Tetris " + mode);
                }
            });
            steps.add(
                    () -> {
                        shell.showPage("Home");
                        fullPage("home-full");
                        ((ScrollPane) dashboard.lookup("#scroll")).setVvalue(1);
                    });
            steps.add(
                    () -> {
                        shot(dashboard, "home-recent-empty", 1440, 900);
                        ((ScrollPane) dashboard.lookup("#scroll")).setVvalue(0);
                    });
            steps.add(
                    () -> {
                        fire("featuredPlay");
                        check(stage.getTitle().equals("Pac-Man"), "Featured play action");
                        SceneSwitcher.showMenu(stage.getScene().getRoot());
                        fire("surprise");
                        check(
                                GameCatalog.GAMES.stream()
                                        .anyMatch(g -> g.title().equals(stage.getTitle())),
                                "Surprise Me launched an available game");
                        SceneSwitcher.showMenu(stage.getScene().getRoot());
                    });
            steps.add(() -> {
                        shot(dashboard, "home-returned", 1440, 900);
                        shell.openAccount();
                    });
            steps.add(
                    () -> {
                        Parent r = stage.getScene().getRoot();
                        shot(r, "login", 1440, 900);
                        check(r.lookup("#password") != null, "Login loaded");
                        AuthController auth = (AuthController) r.getUserData();
                        auth.setBusy(true);
                        check(
                                ((Button) r.lookup("#submitButton")).isDisabled()
                                        && r.lookup("#loading").isVisible(),
                                "Authentication loading state");
                        auth.showAuthenticationError("Test-only unavailable service");
                        check(
                                ((Label) r.lookup("#feedback")).getStyleClass().contains("error"),
                                "Authentication error state");
                        findButton(r, "Log in  →").fire();
                        check(
                                ((Label) r.lookup("#feedback")).getText().contains("Enter"),
                                "Login required validation");
                        auth.accountRequest = (name, secret, registering) -> false;
                        ((TextField) r.lookup("#username")).setText("probe-only");
                        ((TextField) r.lookup("#password")).setText("not-a-credential");
                        ((Button) r.lookup("#showPassword")).fire();
                        check(
                                r.lookup("#visiblePassword").isVisible(),
                                "Password visibility toggle");
                        findButton(r, "Log in  →").fire();
                        check(r.lookup("#loading").isVisible(), "Login starts the background request");
                    });
            after(() -> !stage.getScene().getRoot().lookup("#loading").isVisible(), () -> {
                        Parent r = stage.getScene().getRoot();
                        check(
                                ((Label) r.lookup("#feedback")).getText().contains("incorrect"),
                                "Rejected login shows feedback");
                        check(
                                ((TextField) r.lookup("#password")).getText().isEmpty(),
                                "Password cleared");
                        shot(r, "login-1280", 1280, 800);
                        shot(r, "login-1024", 1024, 768);
                        shot(r, "login-900", 900, 650);
                        findButton(r, "Create an account  →").fire();
                    });
            steps.add(
                    () -> {
                        Parent r = stage.getScene().getRoot();
                        shot(r, "registration", 1440, 900);
                        findButton(r, "Create account  →").fire();
                        check(
                                ((Label) r.lookup("#feedback")).getText().contains("Confirm"),
                                "Registration required validation");
                        ((TextField) r.lookup("#username")).setText("probe-only");
                        ((TextField) r.lookup("#password")).setText("test-value");
                        ((TextField) r.lookup("#confirm")).setText("mismatch");
                        findButton(r, "Create account  →").fire();
                        check(
                                ((Label) r.lookup("#feedback")).getText().contains("do not match"),
                                "Confirmation validation");
                        shot(r, "registration-1280", 1280, 800);
                        shot(r, "registration-1024", 1024, 768);
                        shot(r, "registration-900", 900, 650);
                        ((TextField) r.lookup("#confirm")).setText("test-value");
                        ((AuthController) r.getUserData()).accountRequest = (name, secret, registering) ->
                                registering && name.equals("probe-only") && secret.equals("test-value");
                        findButton(r, "Create account  →").fire();
                    });
            after(() -> stage.getScene().getRoot() == dashboard, () -> {
                        check(stage.getScene().getRoot() == dashboard,
                                "Successful registration returns to the retained dashboard");
                        check(shell.data().player().orElseThrow().username().equals("probe-only"),
                                "Successful registration displays the signed-in player");
                        fire("nav-profile");
                        check(((Label) dashboard.lookup("#playerName")).getText().equals("probe-only"),
                                "Profile displays the authenticated player");
                        fire("nav-settings");
                        fire("settings-account");
                        findButton(dashboard, "Sign out").fire();
                        check(shell.data().player().isEmpty(), "Sign out clears the account session");
                        check(ArcadeRecords.currentPlayer().identity() == GameResult.Identity.GUEST,
                                "Sign out returns score records to the guest partition");
                        shell.openAccount();
                        Parent r = stage.getScene().getRoot();
                        r.applyCss();
                        ((TextField) r.lookup("#username")).setText("probe-only");
                        ((TextField) r.lookup("#password")).setText("test-value");
                        ((AuthController) r.getUserData()).accountRequest = (name, secret, registering) ->
                                !registering && name.equals("probe-only") && secret.equals("test-value");
                        findButton(r, "Log in  →").fire();
                    });
            after(() -> stage.getScene().getRoot() == dashboard, () -> {
                        check(stage.getScene().getRoot() == dashboard
                                        && shell.data().player().orElseThrow().username().equals("probe-only"),
                                "Successful login returns to the retained dashboard");
                        check(ArcadeRecords.currentPlayer().identity() == GameResult.Identity.UNRESOLVED,
                                "Login without a verified database ID cannot claim account score records");
                    });
            steps.add(
                    () -> {
                        for (int i = 0; i < 20; i++) {
                            shell.showPage("Profile");
                            shell.showPage("Home");
                        }
                        check(
                                dashboard.lookupAll(".game-card").size() == GameCatalog.GAMES.size(),
                                "Repeated navigation has no duplicate cards");
                        System.out.println(
                                "SCENE PROBE PASSED: " + checks + " checks");
                        Platform.exit();
                    });
            next();
        }

        private void after(BooleanSupplier ready, Runnable action) {
            steps.add(new Runnable() {
                private int attempts;

                @Override
                public void run() {
                    if (ready.getAsBoolean()) action.run();
                    else if (++attempts == 20) throw new AssertionError("Timed out waiting for the expected dashboard state");
                    else steps.addFirst(this);
                }
            });
        }

        private void next() {
            if (steps.isEmpty()) return;
            PauseTransition pause = new PauseTransition(Duration.millis(nextDelay));
            nextDelay = 220;
            pause.setOnFinished(
                    e -> {
                        try {
                            steps.remove().run();
                            next();
                        } catch (Throwable error) {
                            fail(error);
                        }
                    });
            pause.play();
        }

        private static void key(Parent root, KeyCode code) {
            root.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
            root.fireEvent(new KeyEvent(KeyEvent.KEY_RELEASED, "", "", code, false, false, false, false));
        }

        private static double preferredWidth(int width) {
            return Math.min(width, Screen.getPrimary().getVisualBounds().getWidth());
        }

        private int columns(TilePane grid) {
            return (int)
                    Math.round(
                            (grid.getWidth() + grid.getHgap())
                                    / (grid.getTileWidth() + grid.getHgap()));
        }

        private void fire(String id) {
            ButtonBase b = (ButtonBase) dashboard.lookup("#" + id);
            check(b != null, "Control exists: " + id);
            b.fire();
        }

        private static Button findButton(Parent root, String text) {
            root.applyCss();
            return all(root).stream()
                    .filter(Button.class::isInstance)
                    .map(Button.class::cast)
                    .filter(b -> b.getText().equals(text))
                    .findFirst()
                    .orElseThrow();
        }

        private static Button graphicButton(Parent root, String label) {
            root.applyCss();
            return all(root).stream()
                    .filter(Button.class::isInstance)
                    .map(Button.class::cast)
                    .filter(button -> button.getGraphic() instanceof Parent graphic
                            && all(graphic).stream().anyMatch(node -> node instanceof Label text
                                    && label.equals(text.getText())))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("Missing button with graphic label: " + label));
        }

        private static List<Node> all(Parent parent) {
            List<Node> nodes = new ArrayList<>();
            for (Node n : parent.getChildrenUnmodifiable()) {
                nodes.add(n);
                if (n instanceof Parent p) nodes.addAll(all(p));
            }
            return nodes;
        }

        private void check(boolean result, String message) {
            if (!result) throw new AssertionError(message);
            checks++;
            System.out.println("PASS: " + message);
        }

        private void shot(Parent root, String name, int width, int height) {
            shell.suspend();
            root.resize(width, height);
            for (int i = 0; i < 4; i++) {
                root.applyCss();
                root.layout();
            }
            check(
                    root.getLayoutBounds().getWidth() <= width + 1,
                    "No root width overflow: " + name);
            if (root == dashboard) {
                ScrollPane sc = (ScrollPane) dashboard.lookup("#scroll");
                check(
                        sc.getContent().getLayoutBounds().getWidth()
                                <= sc.getViewportBounds().getWidth() + 1,
                        "Page fits viewport: " + name);
            }
            for (Node n : all(root))
                if (n instanceof Labeled l && treeVisible(l) && l.isTextTruncated())
                    throw new AssertionError("Truncated text [" + name + "]: " + l.getText()
                            + " (" + l.getWidth() + "×" + l.getHeight() + ", preferred "
                            + l.prefWidth(-1) + "×" + l.prefHeight(l.getWidth()) + ")");
            write(root, name, width, height);
        }

        private void fullPage(String name) {
            ScrollPane sc = (ScrollPane) dashboard.lookup("#scroll");
            Parent content = (Parent) sc.getContent();
            content.applyCss();
            content.layout();
            write(
                    content,
                    name,
                    (int) Math.ceil(content.getLayoutBounds().getWidth()),
                    (int) Math.ceil(content.getLayoutBounds().getHeight()));
        }

        private boolean treeVisible(Node node) {
            for (Node n = node; n != null; n = n.getParent()) if (!n.isVisible()) return false;
            return true;
        }

        private void write(Parent root, String name, int w, int h) {
            if (output == null) return;
            try {
                SnapshotParameters params = new SnapshotParameters();
                params.setViewport(new Rectangle2D(0, 0, w, h));
                WritableImage image = root.snapshot(params, new WritableImage(w, h));
                BufferedImage b = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                int[] pixels = new int[w * h];
                image.getPixelReader()
                        .getPixels(0, 0, w, h, PixelFormat.getIntArgbInstance(), pixels, 0, w);
                b.setRGB(0, 0, w, h, pixels, 0, w);
                ImageIO.write(b, "png", output.resolve(name + ".png").toFile());
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        private void fail(Throwable error) {
            failed = true;
            error.printStackTrace();
            Platform.exit();
        }

        @Override
        public void stop() {
            if (shell != null) shell.suspend();
            stage.setScene(null);
            stage.close();
        }
    }
}
