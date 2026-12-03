package edu.farmingdale.csc311capstone.Breakout;

import edu.farmingdale.csc311capstone.SceneSwitcher;
import edu.farmingdale.csc311capstone.ArcadeRecords;
import javafx.scene.layout.VBox;
import edu.farmingdale.csc311capstone.ArcadeAudio;
import edu.farmingdale.csc311capstone.ArcadeAudio.Cue;
import javafx.scene.layout.HBox;
import javafx.animation.AnimationTimer;
import javafx.beans.binding.Bindings;
import javafx.fxml.FXML;
import javafx.beans.value.ChangeListener;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import javafx.event.EventHandler;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.control.Button;
import javafx.scene.text.Font;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;


public class BreakoutController {
    private static final double FIELD_WIDTH = BreakoutGame.FIELD_WIDTH;
    private static final double FIELD_HEIGHT = BreakoutGame.FIELD_HEIGHT;
    private static final double SERVE_DELAY = .8;
    private double serveRemaining;
    private boolean leftPressed;
    private boolean rightPressed;
    private boolean running;
    private boolean paused;
    private boolean pausePressed;
    private long lastFrame;
    private BreakoutGame game;
    private AnimationTimer gameLoop;
    private final BreakoutEffects effects = new BreakoutEffects();

    @FXML private BorderPane root;
    @FXML private StackPane pauseMenu;
    @FXML private Button resumeButton;
    @FXML
    private Pane gameArea;
    @FXML
    private Label statusLabel;
    @FXML
    private Label scoreLabel;
    @FXML
    private Label livesLabel;
    @FXML
    private StackPane gameContainer;
    @FXML
    private ChoiceBox<BreakoutGame.Mode> modeSelector;
    @FXML
    private Label targetsLabel;
    @FXML
    private Label powerLabel;
    private Label overlay;
    @FXML private VBox modePanel;
    @FXML private Label modeDescription;


    @FXML
    private HBox audioPanel;

    @FXML
    private void initialize() {
        root.getStyleClass().add("breakout-ui");
        var font = getClass().getResource("/edu/farmingdale/csc311capstone/SnakeFonts/PressStart2P-Regular.ttf");
        if (font != null) Font.loadFont(font.toExternalForm(), 12);
        root.widthProperty().addListener((o,a,b) -> scoreLabel.setStyle(
                "-fx-font-size: " + Math.max(22,Math.min(32,b.doubleValue()/34)) + "px;"));
        root.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode()==KeyCode.ESCAPE || event.getCode()==KeyCode.P) {
                if (!pausePressed) handlePause();
                pausePressed=true;event.consume();
            }
        });
        root.addEventFilter(KeyEvent.KEY_RELEASED, event -> {
            if (event.getCode()==KeyCode.ESCAPE || event.getCode()==KeyCode.P) pausePressed=false;
        });
        statusLabel.managedProperty().bind(statusLabel.textProperty().isNotEmpty());
        statusLabel.visibleProperty().bind(statusLabel.managedProperty());
        audioPanel.getChildren().add(ArcadeAudio.controls());
        game = new BreakoutGame();
        modeSelector.getItems().setAll(BreakoutGame.selectableModes());
        modeSelector.setValue(BreakoutGame.Mode.NORMAL);
        modeSelector.setOnAction(event -> {
            game = new BreakoutGame(modeSelector.getValue());
            drawGame();
            modeDescription.setText(game.description() + "\n" + ArcadeRecords.summary("breakout-"+game.getMode().name()));
            statusLabel.setText("");
        });
        drawGame();
        modeDescription.setText(game.description() + "\n" + ArcadeRecords.summary("breakout-NORMAL"));

        // Scale the view while keeping gameplay positions in the same coordinate system.
        gameArea.scaleXProperty().bind(Bindings.max(0.1, Bindings.min(
                gameContainer.widthProperty().subtract(12).divide(FIELD_WIDTH),
                gameContainer.heightProperty().subtract(12).divide(FIELD_HEIGHT))));
        gameArea.scaleYProperty().bind(gameArea.scaleXProperty());
        gameArea.setClip(new Rectangle(FIELD_WIDTH, FIELD_HEIGHT));
        gameArea.setFocusTraversable(true);

        gameArea.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.LEFT) {
                leftPressed = true;
                event.consume();
            } else if (event.getCode() == KeyCode.RIGHT) {
                rightPressed = true;
                event.consume();
            }
        });
        gameArea.setOnKeyReleased(event -> {
            if (event.getCode() == KeyCode.LEFT) {
                leftPressed = false;
                event.consume();
            } else if (event.getCode() == KeyCode.RIGHT) {
                rightPressed = false;
                event.consume();
            }
        });
        gameArea.focusedProperty().addListener((observable, oldValue, focused) -> {
            if (!focused) {
                leftPressed = false;
                rightPressed = false;
            }
        });
        EventHandler<WindowEvent> hidden = event -> suspendSession();
        ChangeListener<Window> windowChanged = (property, previous, window) -> {
            if (previous != null) {
                previous.removeEventHandler(WindowEvent.WINDOW_HIDDEN, hidden);
                suspendSession();
            }
            if (window != null) window.addEventHandler(WindowEvent.WINDOW_HIDDEN, hidden);
        };
        gameArea.sceneProperty().addListener((property, previous, scene) -> {
            if (previous != null) {
                previous.windowProperty().removeListener(windowChanged);
                windowChanged.changed(previous.windowProperty(), previous.getWindow(), null);
            }
            if (scene != null) {
                scene.windowProperty().addListener(windowChanged);
                windowChanged.changed(scene.windowProperty(), null, scene.getWindow());
            }
        });
        gameArea.setOnMouseClicked(event -> gameArea.requestFocus());

        gameLoop = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (lastFrame == 0) {
                    lastFrame = now;
                    return;
                }
                // Limit catch-up after a pause and use small steps to avoid skipped collisions.
                double elapsed = Math.min((now - lastFrame) / 1_000_000_000.0, 0.05);
                lastFrame = now;
                if (serveRemaining > 0) {
                    serveRemaining=Math.max(0,serveRemaining-elapsed);
                    effects.render(game,0,false,isTargetHunt());
                    updatePowerLabel();
                    return;
                }
                int steps = Math.max(1, (int) Math.ceil(elapsed / (1.0 / 120)));
                for (int i = 0; i < steps && running && serveRemaining <= 0; i++) {
                    updateMovement(elapsed / steps);
                }
                effects.render(game, elapsed, running, isTargetHunt());
                updatePowerLabel();
                if (!running && !effects.hasImpacts()) stop();
            }
        };
        gameArea.sceneProperty().addListener((obs, oldScene, scene) -> {
            if (scene != null) scene.windowProperty().addListener((windowProperty, oldWindow, window) -> {
                if (window == null) gameLoop.stop();
            });
        });
    }

    private void updateMovement(double elapsedSeconds) {
        int direction = (rightPressed ? 1 : 0) - (leftPressed ? 1 : 0);
        int dropsBefore = game.getDrops().size();
        int livesBefore = game.getLives();
        double wideBefore = game.getWideSeconds();
        double slowBefore = game.getSlowSeconds();
        var contact = game.step(elapsedSeconds, direction);
        if (dropsBefore > 0 && (game.getLives() > livesBefore || game.getWideSeconds() > wideBefore
                || game.getSlowSeconds() > slowBefore)) ArcadeAudio.play(Cue.PICKUP);
        if (game.isExpired()) {
            stopRound(); modeSelector.setDisable(false);
            showOverlay("TIME UP", "Press Restart for a new timed run.");
            return;
        }
        if (contact.paddleHit()) {
            ArcadeAudio.play(Cue.PADDLE);
            effects.impact(game.getBall().getX(), game.getPaddle().getY(), null);
        }
        if (contact.ballLost()) {
            ArcadeAudio.play(game.getLives() > 0 ? Cue.DAMAGE : Cue.LOSS);
            stopRound();
            drawGame();
            if (game.getLives() > 0) {
                beginServe();
            } else {
                modeSelector.setDisable(false);
                showOverlay("GAME OVER", "Press Restart to start a new run.");
            }
        } else if (contact.brick() != null) {
            onBrickDestroyed(contact.brick());
        }
    }

    private void stopRound() {
        running = false;
        gameLoop.stop();
        leftPressed = false;
        rightPressed = false;
        lastFrame = 0;
        serveRemaining = 0;
    }

    private void showOverlay(String title, String hint) {
        overlay.setText(title);
        overlay.setVisible(true);
        statusLabel.setText(hint);
    }

    @FXML
    private void handleStart() {
        if (paused) { resumeGame(); return; }
        if (running || game.hasWon() || game.getLives()==0 || game.isExpired()) return;
        modePanel.setVisible(false);modePanel.setManaged(false);modeSelector.setDisable(true);
        beginServe();
    }

    private void beginServe() {
        serveRemaining=SERVE_DELAY;
        running=true;paused=false;lastFrame=0;
        hidePauseMenu();overlay.setVisible(false);statusLabel.setText("");
        leftPressed=rightPressed=false;
        gameLoop.start();gameArea.requestFocus();
    }

    private void hidePauseMenu() {
        pauseMenu.setVisible(false);pauseMenu.setManaged(false);
    }

    @FXML
    private void resumeGame() {
        if (!paused) return;
        paused=false;running=true;lastFrame=0;
        leftPressed=rightPressed=false;
        hidePauseMenu();gameLoop.start();gameArea.requestFocus();
    }

    @FXML
    private void handlePause() {
        if (paused) resumeGame();
        else if (running) {
            gameLoop.stop();running=false;paused=true;
            leftPressed=rightPressed=false;lastFrame=0;
            pauseMenu.setVisible(true);pauseMenu.setManaged(true);
            resumeButton.requestFocus();
        }
    }

    private void suspendSession() {
        if (running) handlePause();
        stopRound();
        pausePressed = false;
        ArcadeAudio.stopAll();
    }

    @FXML private void handleModes() {
        suspendSession();
        paused = false;
        hidePauseMenu();
        modePanel.setVisible(true); modePanel.setManaged(true); modeSelector.setDisable(false);
        game = new BreakoutGame(modeSelector.getValue()); drawGame();
        modeDescription.setText(game.description() + "\n" + ArcadeRecords.summary("breakout-"+game.getMode().name()));
        modeSelector.requestFocus();
    }

    @FXML
    private void handleBack() {
        suspendSession();
        SceneSwitcher.showMenu(gameArea);
    }

    @FXML
    private void handleRestart() {
        paused = false;
        hidePauseMenu();
        gameLoop.stop();
        running = false;
        leftPressed = false;
        rightPressed = false;
        game.resetGame();
        drawGame();
        handleStart();
    }

    private void drawGame() {
        effects.clear();
        buildBoard();
    }

    private void buildBoard() {
        overlay = new Label();
        overlay.getStyleClass().add("game-overlay");
        overlay.setLayoutY(178);
        overlay.setPrefWidth(FIELD_WIDTH);
        overlay.setMouseTransparent(true);
        gameArea.getChildren().setAll(effects, overlay);
        showOverlay(game.getLevel() == 1 ? "BREAKOUT" : "SECTOR " + game.getLevel(), "");
        if (modePanel.isVisible()) overlay.setVisible(false);
        scoreLabel.setText("SCORE " + game.getScore() + "  •  LEVEL " + game.getLevel());
        livesLabel.setText("Lives: " + game.getLives());
        updateTargetsLabel();
        effects.render(game, 0, false, isTargetHunt());
        updatePowerLabel();
    }

    private boolean isTargetHunt() {
        return modeSelector.getValue() == BreakoutGame.Mode.TARGET_HUNT;
    }

    private void updateTargetsLabel() {
        boolean targetHunt = isTargetHunt();
        targetsLabel.setVisible(targetHunt);
        targetsLabel.setManaged(targetHunt);
        if (targetHunt) {
            targetsLabel.setText("Targets left: " + game.getTargetsRemaining());
        }
    }

    private void onBrickDestroyed(Brick brick) {
        ArcadeAudio.play(Cue.BRICK);
        Ball ball = game.getBall();
        effects.impact(ball.getX(), ball.getY(), brick);
        scoreLabel.setText("SCORE " + game.getScore() + "  •  LEVEL " + game.getLevel());
        updateTargetsLabel();
        if (!game.hasWon()) return;

        game.awardTimeBonus();
        ArcadeAudio.play(Cue.WIN);
        stopRound();
        if (game.advanceLevel()) {
            buildBoard();
            beginServe();
        } else {
            modeSelector.setDisable(false);
            ArcadeRecords.record("breakout-"+game.getMode().name(),game.getScore(),game.getElapsedTime());
            scoreLabel.setText("SCORE " + game.getScore() + "  •  LEVEL " + game.getLevel());
            showOverlay("YOU WIN", "Press Restart to play again.");
        }
        gameLoop.start();
    }

    private void updatePowerLabel() {
        StringBuilder status = new StringBuilder("Balls " + game.getBalls().size());
        if (game.getMode() == BreakoutGame.Mode.TIME_ATTACK) status.append("   Time ").append((int)Math.ceil(game.getTimeRemaining())).append("s");
        int wide = (int) Math.ceil(game.getWideSeconds());
        int slow = (int) Math.ceil(game.getSlowSeconds());
        if (wide > 0) status.append("   Wide ").append(wide).append("s");
        if (slow > 0) status.append("   Slow ").append(slow).append("s");
        if (!status.toString().equals(powerLabel.getText())) powerLabel.setText(status.toString());
        String lives = "Lives: " + game.getLives();
        if (!lives.equals(livesLabel.getText())) livesLabel.setText(lives);
    }
}
