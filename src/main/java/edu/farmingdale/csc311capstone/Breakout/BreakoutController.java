package edu.farmingdale.csc311capstone.Breakout;

import edu.farmingdale.csc311capstone.ArcadeAudio;
import edu.farmingdale.csc311capstone.ArcadeAudio.Cue;
import edu.farmingdale.csc311capstone.ArcadeRecords;
import edu.farmingdale.csc311capstone.GameResult;
import edu.farmingdale.csc311capstone.Database.HighScores;
import edu.farmingdale.csc311capstone.SceneSwitcher;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.value.ChangeListener;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.stage.Window;
import javafx.stage.WindowEvent;

public class BreakoutController {
    private enum Screen { MAIN_MENU, MODES, HIGH_SCORES, CONTROLS, PLAYING, PAUSED, GAME_OVER }
    private static final double SERVE_DELAY = .8;
    private final BreakoutEffects effects = new BreakoutEffects();
    private BreakoutGame game;
    private BreakoutGame.Mode selectedMode = BreakoutGame.Mode.NORMAL;
    private Screen screen = Screen.MAIN_MENU;
    private AnimationTimer gameLoop;
    private long lastFrame;
    private double serveRemaining;
    private boolean leftPressed, rightPressed, pausePressed, recordedRun, disposed;
    private HBox audioControls;
    private java.util.UUID runId;
    private GameResult.Player runPlayer;
    private GameResult runResult;
    private int completedLevels;

    @FXML private BorderPane root;
    @FXML private VBox hud, menu;
    @FXML private Pane gameArea;
    @FXML private StackPane gameContainer, menuOverlay;
    @FXML private ScrollPane menuScroll;
    @FXML private Label scoreLabel, levelLabel, livesLabel, powerLabel;

    @FXML
    private void initialize() {
        var font = getClass().getResource("/edu/farmingdale/csc311capstone/SnakeFonts/PressStart2P-Regular.ttf");
        if (font != null) Font.loadFont(font.toExternalForm(), 12);
        audioControls = ArcadeAudio.controls();
        ArcadeRecords.summary(recordKey(selectedMode));
        game = new BreakoutGame(selectedMode);
        gameArea.getChildren().setAll(effects);
        gameArea.setClip(new Rectangle(BreakoutGame.FIELD_WIDTH, BreakoutGame.FIELD_HEIGHT));
        gameArea.scaleXProperty().bind(Bindings.max(.1, Bindings.min(
                gameContainer.widthProperty().subtract(16).divide(BreakoutGame.FIELD_WIDTH),
                gameContainer.heightProperty().subtract(16).divide(BreakoutGame.FIELD_HEIGHT))));
        gameArea.scaleYProperty().bind(gameArea.scaleXProperty());
        menuScroll.maxWidthProperty().bind(Bindings.max(0, Bindings.min(600, gameContainer.widthProperty().subtract(24))));
        menuScroll.prefHeightProperty().bind(Bindings.max(0, Bindings.min(
                gameContainer.heightProperty().subtract(24), menu.heightProperty().add(4))));
        root.widthProperty().addListener((o, before, width) -> scoreLabel.setStyle(
                "-fx-font-size: " + Math.max(22, Math.min(34, width.doubleValue() / 30)) + "px;"));
        root.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if ((event.getCode() == KeyCode.ESCAPE || event.getCode() == KeyCode.P)
                    && (screen == Screen.PLAYING || screen == Screen.PAUSED)) {
                if (!pausePressed) handlePause();
                pausePressed = true;
                event.consume();
            }
        });
        root.addEventFilter(KeyEvent.KEY_RELEASED, event -> {
            if (event.getCode() == KeyCode.ESCAPE || event.getCode() == KeyCode.P) pausePressed = false;
            if (event.getCode() == KeyCode.LEFT) leftPressed = false;
            if (event.getCode() == KeyCode.RIGHT) rightPressed = false;
        });
        gameArea.setOnKeyPressed(event -> {
            if (screen != Screen.PLAYING) return;
            if (event.getCode() == KeyCode.LEFT) { leftPressed = true; event.consume(); }
            if (event.getCode() == KeyCode.RIGHT) { rightPressed = true; event.consume(); }
        });
        gameArea.focusedProperty().addListener((o, before, focused) -> { if (!focused) clearInput(); });
        gameArea.setOnMouseClicked(event -> gameArea.requestFocus());
        gameLoop = new AnimationTimer() {
            @Override public void handle(long now) {
                if (screen != Screen.PLAYING || disposed) { stop(); return; }
                if (lastFrame == 0) { lastFrame = now; return; }
                double elapsed = Math.min((now - lastFrame) / 1_000_000_000.0, .05);
                lastFrame = now;
                if (serveRemaining > 0) {
                    serveRemaining = Math.max(0, serveRemaining - elapsed);
                    effects.render(game, 0, false, false);
                } else {
                    int steps = Math.max(1, (int) Math.ceil(elapsed / (1.0 / 120)));
                    for (int i = 0; i < steps && screen == Screen.PLAYING && serveRemaining <= 0; i++) {
                        updateMovement(elapsed / steps);
                    }
                    if (screen == Screen.PLAYING) effects.render(game, elapsed, true, false);
                }
                refreshHud();
            }
        };
        EventHandler<WindowEvent> hidden = event -> { if (screen == Screen.PLAYING) handlePause(); };
        ChangeListener<Window> windowChanged = (property, previous, window) -> {
            if (previous != null) previous.removeEventHandler(WindowEvent.WINDOW_HIDDEN, hidden);
            if (window != null) window.addEventHandler(WindowEvent.WINDOW_HIDDEN, hidden);
            else if (previous != null) dispose();
        };
        root.sceneProperty().addListener((property, previous, scene) -> {
            if (previous != null) {
                previous.windowProperty().removeListener(windowChanged);
                if (previous.getWindow() != null) previous.getWindow().removeEventHandler(WindowEvent.WINDOW_HIDDEN, hidden);
                dispose();
            }
            if (scene != null) {
                scene.windowProperty().addListener(windowChanged);
                windowChanged.changed(scene.windowProperty(), null, scene.getWindow());
            }
        });
        showMainMenu();
    }

    private void showPanel(Screen destination, String title) {
        screen = destination;
        clearInput();
        boolean paused = destination == Screen.PAUSED;
        hud.setVisible(paused); hud.setManaged(paused);
        gameArea.setVisible(paused);
        menuOverlay.setVisible(true); menuOverlay.setManaged(true);
        menu.getChildren().clear();
        Label heading = new Label(title);
        heading.getStyleClass().add("breakout-menu-title");
        heading.setWrapText(true); heading.setMaxWidth(Double.MAX_VALUE); heading.setAlignment(Pos.CENTER);
        menu.getChildren().add(heading);
        menuScroll.setVvalue(0);
    }

    private Label text(String value) {
        Label label = new Label(value);
        label.setWrapText(true); label.setMaxWidth(Double.MAX_VALUE); label.setAlignment(Pos.CENTER);
        label.getStyleClass().add("breakout-menu-text");
        menu.getChildren().add(label);
        return label;
    }

    private void button(String title, String id, Runnable action) {
        Button button = new Button(title);
        button.setId(id); button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(event -> { if (!disposed) { ArcadeAudio.play(Cue.CONFIRM); action.run(); } });
        boolean first = menu.getChildren().stream().noneMatch(Button.class::isInstance);
        menu.getChildren().add(button);
        if (first) Platform.runLater(() -> { if (!disposed && menu.getChildren().contains(button)) button.requestFocus(); });
    }

    private void showMainMenu() {
        stopRound();
        showPanel(Screen.MAIN_MENU, "BREAKOUT");
        button("Play Game", "breakout-play", this::showModes);
        button("High Scores", "breakout-high-scores", this::showHighScores);
        button("Controls", "breakout-controls", this::showControls);
        button("Back to Arcade", "breakout-back-to-arcade", this::backToArcade);
        menu.getChildren().add(audioControls);
    }

    private void showModes() {
        showPanel(Screen.MODES, "SELECT MODE");
        ChoiceBox<BreakoutGame.Mode> choices = new ChoiceBox<>();
        choices.getItems().setAll(BreakoutGame.selectableModes());
        choices.setValue(selectedMode); choices.setMaxWidth(Double.MAX_VALUE);
        choices.setAccessibleText("Breakout game mode");
        menu.getChildren().add(choices);
        Label description = text(new BreakoutGame(selectedMode).description());
        choices.setOnAction(event -> {
            selectedMode = choices.getValue();
            description.setText(new BreakoutGame(selectedMode).description());
            ArcadeAudio.play(Cue.SELECT);
        });
        button("Start", "breakout-start", () -> startRun(selectedMode));
        button("Back", "breakout-modes-back", this::showMainMenu);
    }

    private void showHighScores() {
        showPanel(Screen.HIGH_SCORES, "HIGH SCORES");
        GameResult.Player owner=ArcadeRecords.currentPlayer();
        text(owner.identity()==GameResult.Identity.GUEST?"Guest records":"Local records for "+owner.username());
        var labels=new java.util.LinkedHashMap<BreakoutGame.Mode,Label>();
        var legacy=new java.util.LinkedHashMap<BreakoutGame.Mode,Label>();
        for (var mode : BreakoutGame.selectableModes()) {
            Label label=text(mode+"\n"+highScore(owner,mode)); label.getStyleClass().add("breakout-record"); labels.put(mode,label);
            if (owner.identity() == GameResult.Identity.VERIFIED) {
                Label online = text("Loading online best…");
                HighScores.best(owner, HighScores.ArcadeMode.forRun("breakout", mode.name()))
                        .whenComplete((best, failure) -> Platform.runLater(() -> {
                            if (disposed || screen != Screen.HIGH_SCORES || !menu.getChildren().contains(online)
                                    || !owner.sameOwner(ArcadeRecords.currentPlayer())) return;
                            online.setText(failure == null ? "Online best " + (best > 0 ? best : "—")
                                    : "Online best unavailable");
                        }));
            }
            Label old=text(""); old.setManaged(false); old.setVisible(false); legacy.put(mode,old);
        }
        Label status=text("Loading records…");
        button("Back", "breakout-scores-back", this::showMainMenu);
        ArcadeRecords.results(owner).whenComplete((runs,failure)->Platform.runLater(()->{
            if(disposed || screen!=Screen.HIGH_SCORES || !owner.sameOwner(ArcadeRecords.currentPlayer())
                    || !menu.getChildren().contains(status)) return;
            status.setText(failure==null?"":"Records unavailable. Please try again.");
            status.setManaged(failure!=null); status.setVisible(failure!=null);
            for(var mode:BreakoutGame.selectableModes()) {
                labels.get(mode).setText(mode+"\n"+highScore(owner,mode));
                var old=ArcadeRecords.legacyScore(recordKey(mode));
                boolean present=old.isPresent();
                legacy.get(mode).setText("Legacy local high score (unassigned)\n"+(present?old.getAsLong():"—"));
                legacy.get(mode).setVisible(present); legacy.get(mode).setManaged(present);
            }
        }));
    }

    private void showControls() {
        showPanel(Screen.CONTROLS, "CONTROLS");
        text("LEFT / RIGHT\nMove the paddle");
        text("ESC / P\nPause or resume");
        button("Back", "breakout-controls-back", this::showMainMenu);
    }

    private void startRun(BreakoutGame.Mode mode) {
        stopRound();
        selectedMode = mode; game = new BreakoutGame(mode); recordedRun = false;
        runId=java.util.UUID.randomUUID(); runPlayer=ArcadeRecords.currentPlayer(); runResult=null; completedLevels=0;
        effects.clear();
        beginServe();
    }

    private void beginServe() {
        serveRemaining = SERVE_DELAY; lastFrame = 0; clearInput();
        screen = Screen.PLAYING;
        hud.setVisible(true); hud.setManaged(true); gameArea.setVisible(true);
        menuOverlay.setVisible(false); menuOverlay.setManaged(false);
        refreshHud(); effects.render(game, 0, false, false);
        gameLoop.start(); gameArea.requestFocus();
    }

    @FXML private void handlePause() {
        if (screen == Screen.PAUSED) resume();
        else if (screen == Screen.PLAYING) {
            gameLoop.stop(); lastFrame = 0;
            showPanel(Screen.PAUSED, "PAUSED");
            button("Resume", "breakout-resume", this::resume);
            button("Restart", "breakout-restart", () -> startRun(game.getMode()));
            button("Main Menu", "breakout-pause-main-menu", this::showMainMenu);
        }
    }

    private void resume() {
        if (screen != Screen.PAUSED) return;
        screen = Screen.PLAYING; lastFrame = 0; clearInput();
        menuOverlay.setVisible(false); menuOverlay.setManaged(false);
        gameLoop.start(); gameArea.requestFocus();
    }

    private void updateMovement(double elapsed) {
        int direction = (rightPressed ? 1 : 0) - (leftPressed ? 1 : 0);
        int drops = game.getDrops().size(), lives = game.getLives();
        double wide = game.getWideSeconds(), slow = game.getSlowSeconds();
        var contact = game.step(elapsed, direction);
        if (drops > 0 && (game.getLives() > lives || game.getWideSeconds() > wide || game.getSlowSeconds() > slow)) {
            ArcadeAudio.play(Cue.PICKUP);
        }
        if (game.isExpired()) { ArcadeAudio.play(Cue.LOSS); showGameOver("TIME UP"); return; }
        if (contact.paddleHit()) {
            ArcadeAudio.play(Cue.PADDLE);
            effects.impact(game.getBall().getX(), game.getPaddle().getY(), null);
        }
        if (contact.ballLost()) {
            ArcadeAudio.play(game.getLives() > 0 ? Cue.DAMAGE : Cue.LOSS);
            if (game.getLives() == 0) showGameOver("GAME OVER");
            else { effects.clear(); beginServe(); }
        } else if (contact.brick() != null) {
            ArcadeAudio.play(Cue.BRICK);
            effects.impact(game.getBall().getX(), game.getBall().getY(), contact.brick());
        }
        // Another ball's contact can replace the brick contact returned by step.
        if (screen == Screen.PLAYING && game.hasWon()) {
            completedLevels=Math.max(completedLevels,game.getLevel());
            game.awardTimeBonus();
            if (game.advanceLevel()) {
                ArcadeAudio.play(Cue.WIN); effects.clear(); beginServe();
            } else showGameOver("RUN COMPLETE");
        }
    }

    private void showGameOver(String title) {
        if(screen==Screen.GAME_OVER && runResult!=null) return;
        stopRound();
        showPanel(Screen.GAME_OVER, title);
        text(game.getMode().toString());
        text("Final score  " + game.getScore());
        text("Highest level  " + game.getLevel());
        Label best=text(highScore(runPlayer,game.getMode()));
        Label status=text("Saving result…");
        button("Play Again", "breakout-play-again", () -> startRun(game.getMode()));
        button("Main Menu", "breakout-result-main-menu", this::showMainMenu);
        Button retry=new Button("Retry Save"); retry.setId("breakout-retry-save"); retry.setMaxWidth(Double.MAX_VALUE);
        retry.setVisible(false); retry.setManaged(false); menu.getChildren().add(retry);
        GameResult.Outcome outcome=game.isExpired()?GameResult.Outcome.TIMEOUT:
                game.getLives()==0?GameResult.Outcome.DEFEAT:GameResult.Outcome.VICTORY;
        if(runResult==null) runResult=new GameResult(runId,runPlayer,"breakout","Breakout",game.getMode().name(),
                game.getScore(),game.getLevel(),completedLevels,outcome,
                java.time.Duration.ofNanos(Math.round(game.getElapsedTime()*1_000_000_000)),java.time.Instant.now());
        retry.setOnAction(event->saveResult(status,best,retry));
        saveResult(status,best,retry);
    }

    private void saveResult(Label status,Label best,Button retry) {
        if(recordedRun) return;
        recordedRun=true; status.setText("Saving result…"); retry.setVisible(false); retry.setManaged(false);
        GameResult submitted=runResult;
        ArcadeRecords.saveScore(submitted).whenComplete((saved,failure)->Platform.runLater(()->{
            if(disposed || runResult!=submitted) return;
            if(failure!=null) recordedRun=false;
            if(screen!=Screen.GAME_OVER) return;
            best.setText(highScore(submitted.player(),game.getMode()));
            if (failure == null) {
                status.setText(saved.onlineBest().isPresent()
                        ? "Result saved • Online best " + saved.onlineBest().getAsInt()
                        : "Result saved locally");
            } else {
                status.setText(ArcadeRecords.onlineSaveFailed(failure)
                        ? "Saved locally. Online score not confirmed. Please retry."
                        : "Result not saved. Please retry.");
            }
            retry.setVisible(failure!=null); retry.setManaged(failure!=null);
        }));
    }

    private String recordKey(BreakoutGame.Mode mode) { return "breakout-" + mode.name(); }
    private String highScore(GameResult.Player owner,BreakoutGame.Mode mode) {
        var summary=ArcadeRecords.summary(owner,"breakout",mode.name());
        return "Local high score "+(summary.highScore().isPresent()?summary.highScore().getAsLong():"—");
    }

    private void refreshHud() {
        scoreLabel.setText("SCORE " + game.getScore());
        levelLabel.setText("LEVEL " + game.getLevel()); livesLabel.setText("LIVES " + game.getLives());
        StringBuilder status = new StringBuilder();
        if (game.getMode() == BreakoutGame.Mode.MULTI_BALL || game.getMode() == BreakoutGame.Mode.POWER_UP) {
            status.append("Balls ").append(game.getBalls().size());
        }
        if (game.getMode() == BreakoutGame.Mode.TIME_ATTACK) status.append("Time ").append((int) Math.ceil(game.getTimeRemaining())).append("s");
        if (game.getWideSeconds() > 0) status.append("   Wide ").append((int) Math.ceil(game.getWideSeconds())).append("s");
        if (game.getSlowSeconds() > 0) status.append("   Slow ").append((int) Math.ceil(game.getSlowSeconds())).append("s");
        powerLabel.setText(status.toString()); powerLabel.setVisible(!status.isEmpty()); powerLabel.setManaged(!status.isEmpty());
    }

    private void clearInput() { leftPressed = false; rightPressed = false; }
    private void stopRound() { gameLoop.stop(); lastFrame = 0; serveRemaining = 0; clearInput(); }
    private void dispose() { disposed = true; stopRound(); ArcadeAudio.stopAll(); }
    private void backToArcade() { dispose(); SceneSwitcher.showMenu(root); }
}
