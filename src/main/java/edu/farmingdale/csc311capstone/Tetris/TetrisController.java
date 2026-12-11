package edu.farmingdale.csc311capstone.Tetris;

import edu.farmingdale.csc311capstone.SceneSwitcher;
import edu.farmingdale.csc311capstone.ArcadeRecords;
import edu.farmingdale.csc311capstone.ArcadeRun;
import edu.farmingdale.csc311capstone.Database.HighScores;
import edu.farmingdale.csc311capstone.GameResult;
import javafx.animation.AnimationTimer;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.paint.Color;
import javafx.util.Duration;

import java.net.URL;
import java.util.*;
import java.util.concurrent.CompletableFuture;


public class TetrisController {
    public ImageView gameOver;
    private AnimationTimer at;
    private ImageView[] currentBlock;
    public static boolean[][] grid;
    private int blockNumber;
    private int blockHold=7;
    private boolean heldThisTurn=false;
    private static int[] pieceCords;
    private double snapInterval =1.0;
    private double baseSnapInterval = snapInterval;
    private boolean softDrop;
    private Queue<Integer> next3Blocks= new ArrayDeque<>();
    private TetrisMechanics tm;
    private ArrayList<ImageView> score= new ArrayList<>();
    private int playerScore=0;
    private int lines=0;
    private boolean hardDrop = false;
    private MediaPlayer mainMenuTheme;
    private int level=1;
    private boolean t_spin=false;
    private ArcadeRun run;
    @FXML private Label personalBest;
    private final ArrayList<ImageView> lineClearDisplay = new ArrayList<>();
    private HighScores.ArcadeMode mode = HighScores.ArcadeMode.TETRIS_STANDARD;
    private Label timerLabel=new Label();
    private Timeline timer;

    @FXML
    private RowConstraints row20;

    @FXML
    private AnchorPane badPopUp;

    @FXML
    private ImageView boardBorder;

    @FXML
    private HBox innerRoot;

    @FXML
    private RowConstraints row21;

    @FXML
    private RowConstraints row22;

    @FXML
    private RowConstraints row23;

    @FXML
    private HBox root;

    @FXML
    private GridPane gamespace;

    @FXML
    public ImageView holdPiece;

    @FXML
    public ImageView next3;

    @FXML
    public ImageView next2;

    @FXML
    public ImageView next1;

    public void setGameMode(HighScores.ArcadeMode mode) {
        this.mode = mode;
    }

    @FXML
    private void initialize(){
        holdPiece.setVisible(false);
        badPopUp.setTranslateX(-620.0);
        badPopUp.setTranslateY(150.0);
        badPopUp.setVisible(false);
        tm= new TetrisMechanics();
        for(int i=0; i<8; i++){
            ImageView newImage = new ImageView(new Image(TetrisMechanics.class.getResourceAsStream("/edu/farmingdale/csc311capstone/TetrisGraphics/ScoreNumbers/0.png")));
            score.add(newImage);
            newImage.setScaleX(.5);
            newImage.setScaleY(.5);
            newImage.setScaleZ(.5);
            newImage.setTranslateY(475);
            int x=(-11*2)*(i);
            newImage.setTranslateX(-825 + x);
            innerRoot.getChildren().add(newImage);
        }

        if (mode.requiresVictory()) {
            ImageView digit1 = new ImageView(new Image(TetrisMechanics.class.getResourceAsStream("/edu/farmingdale/csc311capstone/TetrisGraphics/ScoreNumbers/0.png")));
            lineClearDisplay.add(digit1);
            ImageView digit2 = new ImageView(new Image(TetrisMechanics.class.getResourceAsStream("/edu/farmingdale/csc311capstone/TetrisGraphics/ScoreNumbers/0.png")));
            lineClearDisplay.add(digit2);
            ImageView digit3 = new ImageView(new Image(TetrisMechanics.class.getResourceAsStream("/edu/farmingdale/csc311capstone/TetrisGraphics/ScoreNumbers/0.png")));
            lineClearDisplay.add(digit3);
            digit1.setScaleX(.5); digit2.setScaleX(.5); digit3.setScaleX(.5);
            digit1.setScaleY(.5); digit2.setScaleY(.5); digit3.setScaleY(.5);
            digit1.setScaleZ(.5); digit2.setScaleZ(.5); digit3.setScaleZ(.5);
            digit1.setManaged(false); digit2.setManaged(false); digit3.setManaged(false);
            digit3.setTranslateX(-200); digit2.setTranslateX(-225); digit1.setTranslateX(-250);
            digit1.setTranslateY(50); digit2.setTranslateY(50); digit3.setTranslateY(50);
            innerRoot.getChildren().add(digit1);
            innerRoot.getChildren().add(digit2);
            innerRoot.getChildren().add(digit3);
            if (mode == HighScores.ArcadeMode.TETRIS_MARATHON) {
                ImageView prompt = new ImageView(new Image(TetrisMechanics.class.getResourceAsStream("/edu/farmingdale/csc311capstone/TetrisGraphics/MenuButtons/200.png")));
                prompt.setManaged(false);
                innerRoot.getChildren().add(prompt);
                prompt.setScaleX(.5);
                prompt.setScaleY(.5);
                prompt.setScaleZ(.5);
                prompt.setTranslateX(-560);
            }else{
                ImageView prompt = new ImageView(new Image(TetrisMechanics.class.getResourceAsStream("/edu/farmingdale/csc311capstone/TetrisGraphics/MenuButtons/40.png")));
                prompt.setManaged(false);
                innerRoot.getChildren().add(prompt);
                prompt.setScaleX(.5);
                prompt.setScaleY(.5);
                prompt.setScaleZ(.5);
                prompt.setTranslateX(-500);
                prompt.setTranslateY(-60);
                for(int i=0; i<8; i++){
                    score.get(i).setVisible(false);
                }
                timerLabel.setManaged(false);
                timerLabel.setVisible(true);
                timerLabel.setText("00:00");
                innerRoot.getChildren().add(timerLabel);
                timerLabel.getStyleClass().add("timer-label");
                Platform.runLater(() -> {
                    if (root.getScene() == null || badPopUp.isVisible()) return;
                    timerLabel.applyCss();
                    timerLabel.resize(150, 40);
                    timerLabel.setTranslateX(20);
                    timerLabel.setTranslateY(430);
                    timerLabel.setLayoutX(50);
                    timerLabel.setLayoutY(50);
                    timerLabel.toFront();
                    startTimer();
                });
            }
        }
        URL maintheme = getClass().getResource("/edu/farmingdale/csc311capstone/TetrisBackgroundMusic/inGameTheme.mp3");
        if (maintheme != null) {
            Media media = new Media(maintheme.toExternalForm());
            mainMenuTheme = new MediaPlayer(media);
            mainMenuTheme.setCycleCount(MediaPlayer.INDEFINITE);
            mainMenuTheme.play();
        }
        next3Blocks.add(tm.getBlock());
        int midwayBlockHolding=tm.getBlock();
        next3Blocks.add(midwayBlockHolding);
        next2.setImage(tm.setGraphic(midwayBlockHolding, true));
        int midwayBlockHolding2=tm.getBlock();
        next3Blocks.add(midwayBlockHolding2);
        next3.setImage(tm.setGraphic(midwayBlockHolding2, true));
        root.setFocusTraversable(true);
        gamespace.setPickOnBounds(true);
        grid= new boolean[10][24];
        int[] hz_spinSetUpL= {4,23,6,22};
        int[] hs_spinSetUpL= {6,23,4,22};
        int[] wallkick_s_setUp= {6,23,7,23,7,22,7,21,4,21,4,22};
        int[] wallkick_z_setUp= {4,23,6,22,3,23,3,22,3,21,6,21};
        int[] triple_s_setUp= {4,23,5,21,3,23,3,22,3,21,6,23,6,22,6,21,6,20};
        int[] triple_z_setUp= {5,23,4,21,6,23,6,22,6,21,3,23,3,22,3,21,3,20};
        int[] tspinSetUp={4,19,4,18,4,17,4,16,4,15,5,15,6,19,6,17,7,19,7,18,7,17,8,19,8,18,8,17,8,16,8,15,8,14,5,14};
        int[] tspinSetUpL={4,23,4,21,5,19,6,23,6,22,6,21,7,23,7,22,7,21,8,23,8,22,8,21,8,20,8,19,8,18,5,18,0,23,0,22,0,21,1,23,1,22,1,21,2,23,2,22,2,21,3,23,3,22,3,21};
        //^use these to test the piece mechanics, see tetris pieces for visual
        //demoHelper(triple_z_setUp);

        //responsible for the piece you currently control moving
        at= new AnimationTimer() {
            private long lastUpdate = 0;
            private double accumulatedTime = 0.0; // Tracks time between snaps
            private double lockDelayAccumulator = 0.0;
            private final double lockDelayTime = 1.0;

            @Override
            public void handle(long now) {
                if (lastUpdate == 0) {
                    lastUpdate = now;
                    return;
                }
                double elapsedSeconds = (now - lastUpdate) / 1_000_000_000.0;
                lastUpdate = now;
                if(!tm.checkCollisionDown(pieceCords)) {
                    lockDelayAccumulator = 0.0;

                    accumulatedTime += elapsedSeconds;

                    // Check if 2 seconds have passed
                    if (accumulatedTime >= snapInterval) {
                        removeActiveBlock();
                        pieceCords[1]++; pieceCords[3]++; pieceCords[5]++; pieceCords[7]++;
                        gamespace.add(currentBlock[0], pieceCords[0], pieceCords[1]);
                        gamespace.add(currentBlock[1], pieceCords[2], pieceCords[3]);
                        gamespace.add(currentBlock[2], pieceCords[4], pieceCords[5]);
                        gamespace.add(currentBlock[3], pieceCords[6], pieceCords[7]);

                        accumulatedTime -= snapInterval;
                    }
                }
                else{
                    lockDelayAccumulator += elapsedSeconds;

                    if(lockDelayAccumulator >= lockDelayTime || hardDrop){
                        stop();

                        hardDrop = false;
                        lockDelayAccumulator = 0.0;
                        accumulatedTime = 0.0;

                        tm.setCollision(pieceCords);
                        List<Integer> linesCleared= tm.linesCleared(grid);
                        boolean end=false;
                        if(!linesCleared.isEmpty()){
                            lines=lines+linesCleared.size();
                            if (mode.requiresVictory()) {
                                updateLineClearVisual();
                                end = lines >= (mode.lowerIsBetter() ? 40 : 200);
                            }
                            level=(lines/10);
                            level++;
                            //Below is the entire crux of the scoring system
                            switch(linesCleared.size()){
                                case 1 -> {
                                    playSound("/edu/farmingdale/csc311capstone/TetrisSoundsEffects/goodLine.wav");
                                    if(t_spin && pieceCords[8]==5){
                                        t_spin=false;
                                        playerScore+=200*level;
                                    }
                                    else {
                                        playerScore += 100 * level;
                                    }
                                }
                                case 2 -> {
                                    if(t_spin && pieceCords[8]==5){
                                        t_spin=false;
                                        playerScore+=800*level;
                                        playSound("/edu/farmingdale/csc311capstone/TetrisSoundsEffects/greatLine.wav");
                                    }
                                    else{
                                        playSound("/edu/farmingdale/csc311capstone/TetrisSoundsEffects/goodLine.wav");
                                        playerScore+=300*level;
                                    }
                                }
                                case 3 -> {
                                    if(t_spin && pieceCords[8]==5){
                                        t_spin=false;
                                        playSound("/edu/farmingdale/csc311capstone/TetrisSoundsEffects/bestLine.wav");
                                        playerScore+=1600*level;
                                    }
                                    else{
                                        playSound("/edu/farmingdale/csc311capstone/TetrisSoundsEffects/goodLine.wav");
                                        playerScore+=500*level;
                                    }
                                }
                                case 4 -> {
                                    playerScore+=800*level;
                                    playSound("/edu/farmingdale/csc311capstone/TetrisSoundsEffects/greatLine.wav");
                                }
                            }
                            baseSnapInterval = level < 19 ? 1.0 - level * .05 : .1 / (level - 18);
                            if (!softDrop) snapInterval = baseSnapInterval;
                            grid= tm.fixGrid(grid, linesCleared);
                            gamespace= tm.fixBoard(gamespace, linesCleared);
                            updateScore();
                        }
                        if (end) {
                            finishRun(GameResult.Outcome.VICTORY);
                        }else{
                            newBlockEnters();
                        }
                    }
                }
            }

            @Override
            public void stop() {
                super.stop();
                lastUpdate = 0; // Reset so next start doesn't cause a massive jump
            }
        };

        root.sceneProperty().addListener(
                (observable, oldScene, newScene) -> {
                    if (newScene == null) {
                        stopRunTimers();
                        return;
                    }
                    newScene.windowProperty().addListener((obs, oldWindow, window) -> {
                        if (window == null) stopRunTimers();
                    });
                    newScene.addEventFilter(
                            KeyEvent.KEY_PRESSED,
                            this::keyPressed
                    );
                    newScene.addEventFilter(
                            KeyEvent.KEY_RELEASED,
                            this::keyReleased
                    );
                }
        );
        centerBoard();
        run = new ArcadeRun(mode, "Tetris");
        loadPersonalBest();
        newBlockEnters();
    }

    private void keyPressed(KeyEvent key){
        if(!badPopUp.isVisible()) {
            if (key.getCode() == KeyCode.RIGHT) {
                if (!tm.checkCollisionHorizontal(pieceCords, true)) {
                    at.stop();
                    removeGridChildren();
                    pieceCords[0]++;
                    pieceCords[2]++;
                    pieceCords[4]++;
                    pieceCords[6]++;
                    addGridChildren();
                    at.start();
                }
            }
            if (key.getCode() == KeyCode.LEFT) {
                if (!tm.checkCollisionHorizontal(pieceCords, false)) {
                    at.stop();
                    removeGridChildren();
                    pieceCords[0]--;
                    pieceCords[2]--;
                    pieceCords[4]--;
                    pieceCords[6]--;
                    addGridChildren();
                    at.start();
                }
            }
            if (key.getCode() == KeyCode.UP) {
                at.stop();
                playSound("/edu/farmingdale/csc311capstone/TetrisSoundsEffects/hardDrop.wav");

                removeGridChildren();

                while (!tm.checkCollisionDown(pieceCords)) {
                    pieceCords[1]++;
                    pieceCords[3]++;
                    pieceCords[5]++;
                    pieceCords[7]++;
                }

                addGridChildren();

                hardDrop = true;
                at.start();
            }
            if (key.getCode() == KeyCode.DOWN) {
                at.stop();
                softDrop = true;
                snapInterval = Math.min(.15, baseSnapInterval);
                at.start();
            }
            if (key.getCode() == KeyCode.Z || key.getCode() == KeyCode.R) {
                at.stop();
                T_Spin rotatedBlock= TetrisPieces.helpRotateR(pieceCords, grid, blockNumber);
                t_spin=rotatedBlock.isT_spun();
                pieceCords = rotatedBlock.getPieceCord();
                if (t_spin || grid[pieceCords[0]][pieceCords[1]-1] || grid[pieceCords[4]][pieceCords[5]-1]) {
                    t_spin=true;
                    playSound("/edu/farmingdale/csc311capstone/TetrisSoundsEffects/t-spin.wav");
                }else{
                    playSound("/edu/farmingdale/csc311capstone/TetrisSoundsEffects/rotate.wav");
                }
                removeGridChildren();
                addGridChildren();
                at.start();
            }
            if (key.getCode() == KeyCode.X || key.getCode() == KeyCode.L) {
                at.stop();
                T_Spin rotatedBlock= TetrisPieces.helpRotateL(pieceCords, grid, blockNumber);
                t_spin=rotatedBlock.isT_spun();
                pieceCords = rotatedBlock.getPieceCord();
                if (t_spin || grid[pieceCords[0]][pieceCords[1]-1] || grid[pieceCords[4]][pieceCords[5]-1]) {
                    t_spin=true;
                    playSound("/edu/farmingdale/csc311capstone/TetrisSoundsEffects/t-spin.wav");
                }else{
                    playSound("/edu/farmingdale/csc311capstone/TetrisSoundsEffects/rotate.wav");
                }
                removeGridChildren();
                addGridChildren();
                at.start();
            }
            if (key.getCode() == KeyCode.C) { //holding
                at.stop();
                if (blockHold == 7) {
                    holdPiece.setVisible(true);
                    holdPiece.setImage(tm.setGraphic(blockNumber, true));
                    removeActiveBlock();
                    blockHold = blockNumber;
                    newBlockEnters();
                    heldThisTurn = true;
                } else if (!heldThisTurn) {
                    holdPiece.setImage(tm.setGraphic(blockNumber, true));
                    removeActiveBlock();
                    int swap = blockHold;
                    blockHold = blockNumber;
                    blockNumber = swap;
                    currentBlock = tm.createBlock(blockNumber);
                    pieceCords = TetrisPieces.setStartPiece(blockNumber, grid);
                    if (pieceCords[0] == -1) { //game over
                        finishRun(GameResult.Outcome.DEFEAT);
                    } else {
                        at.start();
                        addGridChildren();
                    }
                    heldThisTurn = true;
                }
                if (!badPopUp.isVisible()) at.start();
            }
            if (key.getCode() == KeyCode.DIGIT1) {
                mainMenuTheme.stop();
                playMainTheme("/edu/farmingdale/csc311capstone/TetrisBackgroundMusic/og.mp3");
            }
            if (key.getCode() == KeyCode.DIGIT2) {
                mainMenuTheme.stop();
                playMainTheme("/edu/farmingdale/csc311capstone/TetrisBackgroundMusic/connected.mp3");
            }
            if (key.getCode() == KeyCode.DIGIT3) {
                mainMenuTheme.stop();
                playMainTheme("/edu/farmingdale/csc311capstone/TetrisBackgroundMusic/2011.mp3");
            }
            if (key.getCode() == KeyCode.DIGIT4) {
                mainMenuTheme.stop();
                playMainTheme("/edu/farmingdale/csc311capstone/TetrisBackgroundMusic/piano.mp3");
            }
            if (key.getCode() == KeyCode.DIGIT5) {
                mainMenuTheme.stop();
                playMainTheme("/edu/farmingdale/csc311capstone/TetrisBackgroundMusic/Russia.mp3");
            }
            if (key.getCode() == KeyCode.DIGIT0) {
                mainMenuTheme.stop();
                playMainTheme("/edu/farmingdale/csc311capstone/TetrisBackgroundMusic/inGameTheme.mp3");
            }
        }
    }

    private void keyReleased(KeyEvent key){
        if (key.getCode() == KeyCode.DOWN && !badPopUp.isVisible()) {
            at.stop();
            softDrop = false;
            snapInterval = baseSnapInterval;
            at.start();
        }
    }

    public void newBlockEnters(){
        heldThisTurn=false;
        next1.setImage(next2.getImage());
        next2.setImage(next3.getImage());
        blockNumber= next3Blocks.remove();
        int miniHolding= tm.getBlock();
        next3Blocks.add(miniHolding);
        next3.setImage(tm.setGraphic(miniHolding, true));
        currentBlock=tm.createBlock(blockNumber);
        pieceCords=TetrisPieces.setStartPiece(blockNumber, grid);
        if(pieceCords[0]==-1){ //game over
            finishRun(GameResult.Outcome.DEFEAT);
        }else {
            at.start();
            addGridChildren();
        }
    }

    private void loadPersonalBest() {
        if (run.player().identity() == GameResult.Identity.GUEST) {
            var summary = ArcadeRecords.summary(run.player(), mode.gameId(), mode.mode());
            long best = mode.lowerIsBetter()
                    ? summary.completionTime().map(time -> Math.max(1L, time.toSeconds())).orElse(0L)
                    : summary.highScore().orElse(0L);
            showPersonalBest(best);
            return;
        }
        var ready = mode == HighScores.ArcadeMode.TETRIS_BLITZ
                ? ArcadeRecords.afterPendingSaves(run.player())
                : CompletableFuture.<Void>completedFuture(null);
        ready.thenCompose(ignored -> HighScores.best(run.player(), mode)).whenComplete((best, failure) -> Platform.runLater(() -> {
            if (!canShowRecord() || badPopUp.isVisible()) return;
            if (failure == null) showPersonalBest(best);
            else personalBest.setText("Online records unavailable");
        }));
    }

    private boolean canShowRecord() {
        return root.getScene() != null && run.player() == ArcadeRecords.currentPlayer();
    }

    private void showPersonalBest(long best) {
        if (mode.lowerIsBetter()) {
            personalBest.setText("Best time " + (best == 0 ? "—"
                    : edu.farmingdale.csc311capstone.dashboard.DisplayFormats.preciseDuration(java.time.Duration.ofSeconds(best))));
        } else {
            personalBest.setText("Personal best " + best);
        }
    }

    private void stopRunTimers() {
        at.stop();
        if (timer != null) timer.stop();
    }

    private void finishRun(GameResult.Outcome outcome) {
        if (badPopUp.isVisible()) return;
        var elapsed = run.elapsed();
        stopRunTimers();
        if (mainMenuTheme != null) mainMenuTheme.stop();
        if (outcome == GameResult.Outcome.VICTORY) {
            playSound("/edu/farmingdale/csc311capstone/TetrisSoundsEffects/winner.wav");
            gameOver.setImage(new Image(TetrisMechanics.class.getResourceAsStream(
                    "/edu/farmingdale/csc311capstone/TetrisGraphics/MenuButtons/winner.png")));
        }
        badPopUp.setVisible(true);
        long score = mode.lowerIsBetter()
                ? (outcome == GameResult.Outcome.VICTORY ? Math.max(1, elapsed.toSeconds()) : 0)
                : playerScore;
        run.finish(score, Math.max(1, level), Math.max(0, level - 1), outcome, elapsed,
                Map.of(GameResult.Metric.TETRIS_LINES, (long) lines)).whenComplete((saved, failure) -> {

            if (failure != null) {
                failure.printStackTrace();
            } else {
                //System.out.println("Saved score: " + saved.onlineBest());
            }

            Platform.runLater(() -> {
                    if (!canShowRecord()) return;
                    if (failure != null) personalBest.setText(ArcadeRecords.onlineSaveFailed(failure)
                            ? "Online sync pending" : "Records unavailable");
                    else if (saved.onlineBest().isPresent()) showPersonalBest(saved.onlineBest().getAsInt());
                    else loadPersonalBest();
            });
        });
    }

    public void removeGridChildren(){
        gamespace.getChildren().remove(currentBlock[0]);
        gamespace.getChildren().remove(currentBlock[1]);
        gamespace.getChildren().remove(currentBlock[2]);
        gamespace.getChildren().remove(currentBlock[3]);
    }

    public void addGridChildren(){
        gamespace.add(currentBlock[0], pieceCords[0], pieceCords[1]);
        gamespace.add(currentBlock[1], pieceCords[2], pieceCords[3]);
        gamespace.add(currentBlock[2], pieceCords[4], pieceCords[5]);
        gamespace.add(currentBlock[3], pieceCords[6], pieceCords[7]);
    }

    public void demoHelper(int[] setUp){
        for(int i=0; i<setUp.length; i=i+2){
            Image image = new Image(
                    TetrisMechanics.class.getResourceAsStream("/edu/farmingdale/csc311capstone/TetrisGraphics/Test-block.png")
            );
            ImageView demoBlocks= new ImageView(image);
            demoBlocks.setFitWidth(20.0);
            demoBlocks.setFitHeight(20.0);
            gamespace.add(demoBlocks, setUp[i], setUp[i+1]);
            grid[setUp[i]][setUp[i+1]]=true;
        }
    }

    public void removeActiveBlock(){
        gamespace.getChildren().remove(currentBlock[0]);
        gamespace.getChildren().remove(currentBlock[1]);
        gamespace.getChildren().remove(currentBlock[2]);
        gamespace.getChildren().remove(currentBlock[3]);
    }

    public void tryAgain(ActionEvent actionEvent) {
        mainMenuTheme.stop();
        TetrisHomepage.switchToTetris((Node) actionEvent.getSource(), mode);
    }

    public void backHomeTetris(ActionEvent actionEvent) {
        mainMenuTheme.stop();
        SceneSwitcher.switchTo((Node) actionEvent.getSource(), "tetris-home.fxml", "Tetris");
    }

    private void centerBoard() {

        innerRoot.translateXProperty().bind(
                Bindings.createDoubleBinding(() -> {

                            Bounds bounds = boardBorder.getBoundsInParent();

                            double boardCenterX =
                                    bounds.getMinX() + bounds.getWidth() / 2;

                            return root.getWidth() / 2
                                    - innerRoot.getLayoutX()
                                    - boardCenterX;

                        }, root.widthProperty(),
                        innerRoot.layoutXProperty(),
                        boardBorder.boundsInParentProperty())
        );

        innerRoot.translateYProperty().bind(
                Bindings.createDoubleBinding(() -> {

                            Bounds bounds = boardBorder.getBoundsInParent();

                            double boardCenterY =
                                    bounds.getMinY() + bounds.getHeight() / 2;

                            return root.getHeight() / 2
                                    - innerRoot.getLayoutY()
                                    - boardCenterY;

                        }, root.heightProperty(),
                        innerRoot.layoutYProperty(),
                        boardBorder.boundsInParentProperty())
        );
    }

    public void updateScore(){
        String p= playerScore + "";
        int len= p.length();
        for(int i=0; i<p.length(); i++){
            score.get(7-i).setImage(retriveScoreImage(p.substring(len-1, len)));
            len--;
        }
    }

    public Image retriveScoreImage(String num){
        switch(num){
            case "0" ->{
                return new Image(TetrisMechanics.class.getResourceAsStream("/edu/farmingdale/csc311capstone/TetrisGraphics/ScoreNumbers/0.png"));
            }
            case "1" ->{
                return new Image(TetrisMechanics.class.getResourceAsStream("/edu/farmingdale/csc311capstone/TetrisGraphics/ScoreNumbers/1.png"));
            }
            case "2" ->{
                return new Image(TetrisMechanics.class.getResourceAsStream("/edu/farmingdale/csc311capstone/TetrisGraphics/ScoreNumbers/2.png"));
            }
            case "3" ->{
                return new Image(TetrisMechanics.class.getResourceAsStream("/edu/farmingdale/csc311capstone/TetrisGraphics/ScoreNumbers/3.png"));
            }
            case "4" ->{
                return new Image(TetrisMechanics.class.getResourceAsStream("/edu/farmingdale/csc311capstone/TetrisGraphics/ScoreNumbers/4.png"));
            }
            case "5" ->{
                return new Image(TetrisMechanics.class.getResourceAsStream("/edu/farmingdale/csc311capstone/TetrisGraphics/ScoreNumbers/5.png"));
            }
            case "6" ->{
                return new Image(TetrisMechanics.class.getResourceAsStream("/edu/farmingdale/csc311capstone/TetrisGraphics/ScoreNumbers/6.png"));
            }
            case "7" ->{
                return new Image(TetrisMechanics.class.getResourceAsStream("/edu/farmingdale/csc311capstone/TetrisGraphics/ScoreNumbers/7.png"));
            }
            case "8" ->{
                return new Image(TetrisMechanics.class.getResourceAsStream("/edu/farmingdale/csc311capstone/TetrisGraphics/ScoreNumbers/8.png"));
            }
            case "9" ->{
                return new Image(TetrisMechanics.class.getResourceAsStream("/edu/farmingdale/csc311capstone/TetrisGraphics/ScoreNumbers/9.png"));
            }
            default -> {
                return new Image(TetrisMechanics.class.getResourceAsStream("/edu/farmingdale/csc311capstone/TetrisGraphics/ScoreNumbers/0.png"));
            }
        }
    }

    public void updateLineClearVisual(){
        String p= lines + "";
        int len= p.length();
        for(int i=0; i<p.length(); i++){
            lineClearDisplay.get(2-i).setImage(retriveScoreImage(p.substring(len-1, len)));
            len--;
        }
    }

    public void playSound(String url){
        AudioClip startSound;
        URL resource = getClass().getResource(
                url
        );

        if(resource != null){
            startSound = new AudioClip(resource.toExternalForm());
            startSound.play();
        } else {
            System.out.println("Sound effect not found!");
        }
    }

    public void playMainTheme(String url){
        URL maintheme = getClass().getResource(url);
        if (maintheme != null) {
            Media media = new Media(maintheme.toExternalForm());
            mainMenuTheme = new MediaPlayer(media);
            mainMenuTheme.setCycleCount(MediaPlayer.INDEFINITE);
            mainMenuTheme.play();
        }
    }

    public void startTimer() {

        if (timer != null) {
            timer.stop();
        }

        timerLabel.setText("00:00");

        timer = new Timeline(new KeyFrame(Duration.millis(200), event -> {
            long seconds = run.elapsed().toSeconds();
            timerLabel.setText(String.format("%02d:%02d", seconds / 60, seconds % 60));
        }));

        timer.setCycleCount(Timeline.INDEFINITE);
        timer.play();
    }
}
