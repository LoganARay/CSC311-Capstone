package edu.farmingdale.csc311capstone.Pacman;

import static edu.farmingdale.csc311capstone.Pacman.PacmanMechanics.*;

import edu.farmingdale.csc311capstone.SceneSwitcher;

import javafx.animation.AnimationTimer;
import javafx.beans.value.ChangeListener;
import javafx.css.PseudoClass;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.stage.Window;

import java.util.EnumSet;
import java.util.Locale;

/** Input, screen composition, sound and lifecycle; all rules remain in PacmanMechanics. */
public class PacmanController {
    @FXML private BorderPane root;
    @FXML private StackPane board;
    @FXML private Canvas canvas;
    @FXML private ScrollPane menuScroll;
    @FXML private VBox overlay;
    @FXML private Label scoreLabel, levelLabel, modeLabel, objectiveLabel, mazeLabel;
    @FXML private HBox livesDisplay;
    @FXML private FlowPane ghostLegend;
    @FXML private Button pauseButton, restartButton, muteButton;
    private static final PseudoClass SCORE_FLASH = PseudoClass.getPseudoClass("score-flash");
    private final PacmanAudio audio = new PacmanAudio();
    private final EnumSet<KeyCode> held = EnumSet.noneOf(KeyCode.class);
    private PacmanMechanics mechanics = new PacmanMechanics();
    private PacmanRenderer renderer;
    private boolean menu = true, showingResult;
    private long last;
    private double time, scorePulse;
    private int displayedLives = -1;
    private Scene scene;
    private Window window;
    private final EventHandler<KeyEvent> pressed = this::keyPressed;
    private final EventHandler<KeyEvent> released = e -> held.remove(e.getCode());
    private final ChangeListener<Boolean> focus =
            (o, a, b) -> {
                if (!b) {
                    held.clear();
                    mechanics.clearInput();
                    if (!menu && mechanics.getState() != State.PAUSED && !mechanics.isFinished())
                        togglePause();
                }
            };
    private final ChangeListener<Window> windowListener = (o, a, b) -> attachWindow(b);
    private final ChangeListener<Scene> sceneListener =
            (o, a, b) -> {
                if (b != scene) detach();
            };
    private final ChangeListener<Boolean> showingListener =
            (o, a, b) -> {
                if (!b) detach();
            };
    private final AnimationTimer loop =
            new AnimationTimer() {
                @Override
                public void handle(long now) {
                    if (now < last) return;
                    double dt = last == 0 ? 0 : (now - last) / 1e9;
                    last = now;
                    time += dt;
                    if (!menu) mechanics.update(dt);
                    for (Event event : mechanics.drainEvents()) {
                        renderer.effect(event, mechanics);
                        if (event == Event.PELLET
                                || event == Event.POWER
                                || event == Event.CAPTURE
                                || event == Event.FRUIT) scorePulse = .25;
                        audio.play(
                                switch (event) {
                                    case PELLET -> "pellet";
                                    case POWER -> "power";
                                    case CAPTURE -> "capture";
                                    case FRUIT -> "fruit";
                                    case LIFE_LOST -> "life";
                                    case LEVEL -> "level";
                                    case START -> "start";
                                    case FINISH -> mechanics.isGameWon() ? "win" : "gameover";
                                });
                    }
                    scorePulse = Math.max(0, scorePulse - dt);
                    scoreLabel.pseudoClassStateChanged(SCORE_FLASH, scorePulse > .16);
                    updateHud();
                    if (menu) renderer.drawAttract(time);
                    else renderer.draw(mechanics, dt);
                    if (!menu && mechanics.isFinished() && !showingResult) showResults();
                }
            };

    @FXML
    private void initialize() {
        renderer = new PacmanRenderer(canvas);
        for (Personality ghost : Personality.values()) {
            Label name = new Label(ghost.name(), PacmanSprites.icon(ghost.ordinal(), 1));
            name.getStyleClass().add(ghost.name().toLowerCase(Locale.ROOT));
            ghostLegend.getChildren().add(name);
        }
        canvas.widthProperty().bind(board.widthProperty());
        canvas.heightProperty().bind(board.heightProperty());
        root.sceneProperty()
                .addListener(
                        (o, a, b) -> {
                            detach();
                            if (b != null) attach(b);
                        });
        showMenu();
    }

    private void attach(Scene next) {
        scene = next;
        next.addEventFilter(KeyEvent.KEY_PRESSED, pressed);
        next.addEventFilter(KeyEvent.KEY_RELEASED, released);
        next.windowProperty().addListener(windowListener);
        attachWindow(next.getWindow());
    }

    private void attachWindow(Window next) {
        if (window != null) {
            window.focusedProperty().removeListener(focus);
            window.sceneProperty().removeListener(sceneListener);
            window.showingProperty().removeListener(showingListener);
        }
        window = next;
        if (next == null) {
            loop.stop();
            held.clear();
            audio.stop();
            return;
        }
        next.focusedProperty().addListener(focus);
        next.sceneProperty().addListener(sceneListener);
        next.showingProperty().addListener(showingListener);
        last = 0;
        loop.start();
    }

    private void detach() {
        loop.stop();
        held.clear();
        audio.stop();
        mechanics.clearInput();
        if (scene != null) {
            scene.removeEventFilter(KeyEvent.KEY_PRESSED, pressed);
            scene.removeEventFilter(KeyEvent.KEY_RELEASED, released);
            scene.windowProperty().removeListener(windowListener);
        }
        attachWindow(null);
        scene = null;
    }

    private void keyPressed(KeyEvent event) {
        KeyCode code = event.getCode();
        if (menu) {
            if (code == KeyCode.ESCAPE) {
                showMenu();
                event.consume();
            }
            return;
        }
        Direction direction =
                switch (code) {
                    case UP, W -> Direction.UP;
                    case DOWN, S -> Direction.DOWN;
                    case LEFT, A -> Direction.LEFT;
                    case RIGHT, D -> Direction.RIGHT;
                    default -> Direction.NONE;
                };
        if (direction != Direction.NONE) {
            if (mechanics.getState() != State.PAUSED) mechanics.queueDirection(direction);
            event.consume();
            return;
        }
        if (code == KeyCode.P || code == KeyCode.SPACE || code == KeyCode.ESCAPE) {
            if (held.add(code)) togglePause();
            event.consume();
        } else if (code == KeyCode.R) {
            if (held.add(code)) restartGame();
            event.consume();
        }
    }

    private Label text(String value, String style) {
        Label label = new Label(value);
        label.getStyleClass().add(style);
        label.setWrapText(true);
        label.setMaxWidth(530);
        label.setAlignment(Pos.CENTER);
        label.setMinHeight(Region.USE_PREF_SIZE);
        return label;
    }

    private Button button(String value, Runnable action) {
        Button button = new Button(value);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setWrapText(true);
        button.setMinHeight(Region.USE_PREF_SIZE);
        button.setOnAction(
                e -> {
                    audio.play("menu");
                    action.run();
                });
        return button;
    }

    private Button primary(String title, Runnable action) {
        Button button = button(title, action);
        button.getStyleClass().add("primary");
        return button;
    }

    private void panel(String title, String description) {
        menuScroll.setVisible(true);
        menuScroll.setMaxHeight(Region.USE_PREF_SIZE);
        menuScroll.setVvalue(0);
        overlay.getChildren().setAll(text(title, "panel-title"), text(description, "description"));
    }

    @FXML
    private void showMenu() {
        menu = true;
        showingResult = false;
        held.clear();
        audio.stop();
        renderer.clear();
        scorePulse = 0;
        panel("PAC-MAN", "Clear the maze. Use power pellets to turn the chase around.");
        overlay.getChildren().getFirst().getStyleClass().add("menu-title");

        HBox cast = new HBox(13, PacmanSprites.icon(-1, 2));
        cast.setAlignment(Pos.CENTER);
        for (Personality ghost : Personality.values())
            cast.getChildren().add(PacmanSprites.icon(ghost.ordinal(), 2));
        overlay.getChildren().addAll(cast,
                primary("Play Classic", () -> start(PacmanMode.CLASSIC)),
                button("Choose Mode", this::showModes),
                button("How to Play", this::showHelp));
        pauseButton.setDisable(true);
        restartButton.setDisable(true);
    }

    private void showModes() {
        panel("SELECT MODE", "Pick one of five challenges");
        menuScroll.setMaxHeight(418);
        for (PacmanMode mode : PacmanMode.values()) {
            Label title = text(mode.title.toUpperCase(Locale.ROOT), "mode-name");
            Label description = text(mode.description, "mode-description");
            title.setAlignment(Pos.CENTER_LEFT);
            description.setAlignment(Pos.CENTER_LEFT);
            Button card = button("", () -> start(mode));
            card.setAlignment(Pos.CENTER_LEFT);
            card.getStyleClass().add("mode-card");
            card.setGraphic(new VBox(3, title, description));
            card.setAccessibleText(mode.title + ". " + mode.description);
            overlay.getChildren().add(card);
        }
        overlay.getChildren().add(button("Back", this::showMenu));
    }

    private void showHelp() {
        panel(
                "HOW TO PLAY",
                "Arrow keys or WASD steer. Tap once to keep moving. Queue turns just before"
                        + " intersections.");
        overlay.getChildren()
                .addAll(
                        text(
                                "Small pellets: 10. Power pellets: 50, then capture ghosts for 200"
                                    + " / 400 / 800 / 1,600. Blue ghosts are edible; flashing means"
                                    + " power is ending. Eyes return safely to spawn. Fruit: 300 ×"
                                    + " level.",
                                "description"),
                        text(
                                "Blinky pursues. Pinky aims ahead. Inky uses a vector from Blinky."
                                        + " Clyde retreats when close. Ghosts alternate chase and"
                                        + " scatter. Use the side tunnels to escape.",
                                "description"),
                        text(
                                "Space / P / Esc pauses. R restarts. Focus loss pauses. Time Attack"
                                        + " and Ghost Challenge clocks include life and level"
                                        + " transitions; the opening ready countdown is free.",
                                "description"),
                        button("Back to Pac-Man", this::showMenu));
    }

    private void start(PacmanMode mode) {
        mechanics = new PacmanMechanics(mode, System.nanoTime());
        menu = false;
        showingResult = false;
        held.clear();
        renderer.clear();
        scorePulse = 0;
        menuScroll.setVisible(false);
        pauseButton.setDisable(false);
        restartButton.setDisable(false);
        last = 0;
        root.requestFocus();
        audio.play("start");
    }

    @FXML
    private void togglePause() {
        if (menu || mechanics.isFinished()) return;
        mechanics.togglePause();
        audio.stop();
        if (mechanics.getState() == State.PAUSED) {
            panel("PAUSED", mechanics.getMode().title);
            overlay.getChildren()
                    .addAll(
                            primary("Resume", this::togglePause),
                            button("Restart run", this::restartGame),
                            button("Pac-Man Menu", this::showMenu));
        } else {
            menuScroll.setVisible(false);
            last = 0;
            root.requestFocus();
        }
    }

    @FXML
    private void restartGame() {
        if (menu) return;
        mechanics.resetGame();
        showingResult = false;
        held.clear();
        renderer.clear();
        scorePulse = 0;
        menuScroll.setVisible(false);
        last = 0;
        root.requestFocus();
        audio.stop();
    }

    private void showResults() {
        showingResult = true;
        held.clear();
        var result = mechanics.getResult().orElseThrow();
        String title =
                switch (result.outcome()) {
                    case CHALLENGE_COMPLETED -> "CHALLENGE COMPLETE";
                    case CHALLENGE_FAILED -> "CHALLENGE OVER";
                    case TIME_EXPIRED -> "TIME'S UP";
                    case GAME_OVER -> "GAME OVER";
                };
        panel(
                title,
                mechanics.getMode().title.toUpperCase(Locale.ROOT) + " / " + result.score() + " POINTS");
        overlay.getChildren()
                .addAll(
                        text(
                                "Level "
                                        + result.levelReached()
                                        + " · "
                                        + result.levelsCompleted()
                                        + " cleared · "
                                        + result.pelletsCollected()
                                        + " pellets · "
                                        + result.powerPelletsCollected()
                                        + " power pellets",
                                "description"),
                        text(
                                result.ghostsCaptured()
                                        + " ghosts captured"
                                        + (result.captureTarget() > 0
                                                ? " / target " + result.captureTarget()
                                                : "")
                                        + " · "
                                        + Math.round(result.durationSeconds())
                                        + " seconds",
                                "description"),
                        primary("Play Again", this::restartGame),
                        button("Pac-Man Menu", this::showMenu),
                        button("Back to Arcade", this::backToArcade));
    }

    private void updateHud() {
        scoreLabel.setText(String.format("%06d", mechanics.getScore()));
        int lives = mechanics.getLives();
        if (lives != displayedLives) {
            displayedLives = lives;
            livesDisplay.getChildren().remove(1, livesDisplay.getChildren().size());
            for (int i = 0; i < lives; i++) livesDisplay.getChildren().add(PacmanSprites.icon(-1, 1));
            if (lives == 0) livesDisplay.getChildren().add(text("0", "life-label"));
            livesDisplay.setAccessibleText("Lives: " + lives);
        }
        levelLabel.setText("LEVEL " + String.format("%02d", mechanics.getLevel()));
        mazeLabel.setVisible(!menu);
        mazeLabel.setManaged(!menu);
        if (!menu) mazeLabel.setText(mechanics.getMazeName().toUpperCase(Locale.ROOT));
        modeLabel.setText(menu ? "MODE SELECT" : mechanics.getMode().title.toUpperCase(Locale.ROOT));
        String objective = mechanics.getRemainingPellets() + " PELLETS";
        if (mechanics.getMode().duration > 0)
            objective =
                    String.format("%02ds", (int) Math.ceil(mechanics.getRemainingSeconds()))
                            + "  /  "
                            + objective;
        if (mechanics.getMode() == PacmanMode.GHOST_CHALLENGE)
            objective =
                    String.format("%02ds", (int) Math.ceil(mechanics.getRemainingSeconds()))
                            + " / GHOSTS "
                            + mechanics.getCaptures()
                            + " OF "
                            + PacmanMode.CAPTURE_TARGET;
        if (mechanics.getMode() == PacmanMode.SPEED_UP)
            objective = String.format("%.2f× SPEED / ", mechanics.getSpeedMultiplier()) + objective;
        if (mechanics.getFrightenedSeconds() > 0)
            objective += String.format(" / POWER\u00a0%.1fs", mechanics.getFrightenedSeconds());
        objectiveLabel.setText(menu ? "FIVE CHALLENGES" : objective);
        pauseButton.setText(mechanics.getState() == State.PAUSED ? "Resume" : "Pause");
        if (!menu) pauseButton.setDisable(mechanics.isFinished());
    }

    @FXML
    private void toggleMute() {
        audio.toggleMute();
        muteButton.setText(audio.isMuted() ? "Sound: Off" : "Sound: On");
    }

    @FXML
    private void backToArcade() {
        detach();
        SceneSwitcher.showMenu(root);
    }
}
