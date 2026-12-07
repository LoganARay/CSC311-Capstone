package edu.farmingdale.csc311capstone.Bomberman;

import edu.farmingdale.csc311capstone.*;
import edu.farmingdale.csc311capstone.Bomberman.CampaignGame.Assistance;
import edu.farmingdale.csc311capstone.Database.HighScores;
import javafx.animation.AnimationTimer;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import java.util.ArrayDeque;
import java.util.EnumSet;

public class BombermanController {
    enum Screen { MENU, PLAYING, PAUSED, OPTIONS, CONFIRM, DEVELOPER, COMPLETE, GAME_OVER, VICTORY }

    private record ReviewStage(CampaignGame.Mode mode, int number) {
        @Override public String toString() {
            String name = mode.label + " " + number;
            int boss = switch (mode) {
                case STORY -> number % 4 == 0 ? number / 4 : 0;
                case BOSS_RUSH -> number;
                case TIME_ATTACK -> 0;
            };
            return switch (boss) {
                case 1 -> name + " - Crab";
                case 2 -> name + " - Balloon";
                case 3 -> name + " - Ghost";
                default -> name;
            };
        }
    }
    @FXML private BorderPane root;
    @FXML private Pane gameArea;
    @FXML private StackPane gameContainer, overlay;
    @FXML private VBox hud, menu;
    @FXML private Label scoreLabel, bossLabel, developerStatus;
    @FXML private ProgressBar bossHealth;
    private CampaignGame game;
    private Screen screen = Screen.MENU, optionsReturn = Screen.MENU, resumeScreen = Screen.PLAYING;
    private CampaignGame.Mode selectedMode = CampaignGame.Mode.STORY;
    private final Canvas board = new Canvas(ArenaMap.WIDTH, ArenaMap.HEIGHT);
    private final ArrayDeque<KeyCode> directions = new ArrayDeque<>();
    private final java.util.Set<KeyCode> abilityHeld = java.util.EnumSet.noneOf(KeyCode.class);
    private final java.util.Set<KeyCode> pauseHeld = java.util.EnumSet.noneOf(KeyCode.class);
    private final BombermanAudio audio = new BombermanAudio();
    private AnimationTimer gameLoop;
    private long lastFrame;
    private double animationTime, cooldown, pickupFlash, walkRemaining, transitionRemaining;
    private KeyCode facing = KeyCode.DOWN;
    private boolean placing, playerFacingLeft, disposed, recorded;
    private static final KeyCode remoteKey=KeyCode.R, stopKey=KeyCode.F;
    private double renderScale=1;
    private java.util.UUID runId;
    private GameResult.Player runPlayer;
    private GameResult runResult;
    private int completedLevels;
    private Label saveStatus;
    private Button retrySave;
    private final EnumSet<Assistance> assistance = EnumSet.noneOf(Assistance.class);
    private Screen developerReturn = Screen.MENU;
    private boolean developerEnabled, runUsedDeveloperMode;

    @FXML private void initialize() {
        var font = getClass().getResource("/edu/farmingdale/csc311capstone/SnakeFonts/PressStart2P-Regular.ttf");
        if (font != null) Font.loadFont(font.toExternalForm(), 12);
        root.setStyle("-fx-font-family: 'Press Start 2P';");
        board.getGraphicsContext2D().setImageSmoothing(false);
        gameArea.getChildren().setAll(board);
        gameArea.setFocusTraversable(true);
        gameContainer.widthProperty().addListener((o,a,b) -> resizePresentation());
        gameContainer.heightProperty().addListener((o,a,b) -> resizePresentation());
        root.widthProperty().addListener((o,a,b) -> resizePresentation());
        root.heightProperty().addListener((o,a,b) -> resizePresentation());
        root.addEventFilter(KeyEvent.KEY_PRESSED, this::keyPressed);
        root.addEventFilter(KeyEvent.KEY_RELEASED, e -> {
            directions.remove(e.getCode()); abilityHeld.remove(e.getCode()); pauseHeld.remove(e.getCode());
            if (e.getCode()==KeyCode.SPACE) placing=false;
        });
        gameArea.focusedProperty().addListener((o,a,focused) -> { if (!focused) clearInput(); });
        gameArea.setOnMouseClicked(e -> { if(screen==Screen.PLAYING) gameArea.requestFocus(); });
        gameLoop = new AnimationTimer() {
            public void handle(long now) {
                if (lastFrame==0) { lastFrame=now; return; }
                double elapsed=(now-lastFrame)/1e9; lastFrame=now;
                double dt=screen==Screen.COMPLETE?elapsed:Math.min(.05,elapsed);
                tick(dt);
            }
        };
        root.sceneProperty().addListener((o,previous,current) -> {
            if(previous!=null) suspendSession();
            if(current!=null) current.windowProperty().addListener((p,oldWindow,newWindow) -> {
                if(oldWindow!=null) suspendSession();
                if(newWindow!=null) {
                    newWindow.addEventHandler(javafx.stage.WindowEvent.WINDOW_HIDDEN, e -> suspendSession());
                    newWindow.focusedProperty().addListener((f,a,focused) -> {
                        if(!focused && screen==Screen.PLAYING) pause();
                    });
                }
            });
        });
        game = new CampaignGame(selectedMode);
        showMainMenu();
        gameLoop.start();
    }

    private void resizePresentation() {
        double availableWidth=Math.max(1,gameContainer.getWidth()-4);
        double availableHeight=Math.max(1,gameContainer.getHeight()-4);
        double fit=Math.min(availableWidth/ArenaMap.WIDTH,availableHeight/ArenaMap.HEIGHT);
        double integer=Math.floor(fit);
        renderScale=integer>=1&&integer/fit>.97?integer:fit;
        double width=ArenaMap.WIDTH*renderScale,height=ArenaMap.HEIGHT*renderScale;
        gameArea.setMinSize(width,height);gameArea.setPrefSize(width,height);gameArea.setMaxSize(width,height);
        board.setWidth(width);board.setHeight(height);
        // Render directly into the final-size canvas: node scaling would resample already rendered pixels.
        double textSize=Math.max(10,Math.min(18,Math.min(root.getWidth()/76,root.getHeight()/47)));
        String hudStyle="-fx-font-size: "+Math.rint(textSize)+"px;";
        if(!hudStyle.equals(hud.getStyle()))hud.setStyle(hudStyle);
        bossHealth.setPrefWidth(Math.max(120,Math.min(340,root.getWidth()*.25)));
        boolean compact=root.getHeight()<690||root.getWidth()<650;
        if(compact&&!root.getStyleClass().contains("compact"))root.getStyleClass().add("compact");
        if(!compact)root.getStyleClass().remove("compact");
        if(game!=null)drawGame();
    }

    private void keyPressed(KeyEvent e) {
        KeyCode key=e.getCode();
        if(key==KeyCode.ESCAPE || key==KeyCode.P) {
            if(pauseHeld.add(key)) {
                if(screen==Screen.PLAYING || screen==Screen.COMPLETE) pause();
                else if(screen==Screen.PAUSED) resume();
                else if(screen==Screen.OPTIONS) showOptionsReturn();
                else if(screen==Screen.DEVELOPER) closeDeveloperTools();
                else if(screen==Screen.CONFIRM) showPauseMenu();
            }
            e.consume(); return;
        }
        if(screen!=Screen.PLAYING) return;
        if(key==remoteKey || key==stopKey) {
            if(abilityHeld.add(key)) {
                if(key==remoteKey) { int before=game.getBombs().size(); game.detonateRemote();
                    if(game.getBombs().size()<before) audio.play(ArcadeAudio.Cue.BLAST); }
                else game.stopBombs();
            }
        } else switch(key) {
            case UP,DOWN,LEFT,RIGHT -> { if(!directions.contains(key)) directions.addLast(key); }
            case SPACE -> { if(!placing) { int before=game.getBombs().size(); game.placeBomb();
                if(game.getBombs().size()>before) audio.play(ArcadeAudio.Cue.PLACE); } placing=true; }
            default -> { return; }
        }
        e.consume();
    }

    private void tick(double dt) {
        if(disposed) return;
        if(screen==Screen.COMPLETE) {
            transitionRemaining=Math.max(0,transitionRemaining-dt);
            if(transitionRemaining<=0) handleStart();
            return;
        }
        if(screen!=Screen.PLAYING) return;
        animationTime+=dt;
        pickupFlash=Math.max(0,pickupFlash-dt); cooldown=Math.max(0,cooldown-dt);
        int kills=game.kills(), pickups=game.pickups(), lives=game.lives(), bombs=game.getBombs().size();
        var previousCell=game.playerCell();double previousRow=game.drawRow(),previousColumn=game.drawColumn();
        game.updateGame(dt);
        if(cooldown<=0 && !directions.isEmpty() && game.isRunning()) movePlayer();
        boolean moving=!previousCell.equals(game.playerCell())
                ||Math.abs(game.drawRow()-previousRow)+Math.abs(game.drawColumn()-previousColumn)>.001;
        walkRemaining=game.lives()==lives&&moving?dt:0;
        if(game.lives()<lives) audio.play(ArcadeAudio.Cue.DAMAGE);
        if(game.getBombs().size()<bombs) audio.play(ArcadeAudio.Cue.BLAST);
        if(game.kills()>kills) audio.play(ArcadeAudio.Cue.DEFEAT);
        if(game.pickups()>pickups) { pickupFlash=.4; audio.play(ArcadeAudio.Cue.PICKUP); }
        refreshView();
        if(!game.isRunning()) settleLevel();
    }

    private void settleLevel() {
        clearInput();
        if(game.hasWon()) {
            completedLevels=Math.max(completedLevels,game.getLevel());
            audio.play(ArcadeAudio.Cue.WIN); showResult(true); saveResult(GameResult.Outcome.VICTORY);
        } else if(game.isGameOver()) {
            audio.play(ArcadeAudio.Cue.LOSS); showResult(false);
            saveResult(game.mode()==CampaignGame.Mode.TIME_ATTACK && game.remaining()<=0
                    ?GameResult.Outcome.TIMEOUT:GameResult.Outcome.DEFEAT);
        } else if(game.isLevelCleared()) {
            completedLevels=Math.max(completedLevels,game.getLevel());
            screen=Screen.COMPLETE; transitionRemaining=2;
            panel("LEVEL COMPLETE"); subtitle("NEXT STAGE"); audio.play(ArcadeAudio.Cue.WIN);
        }
    }

    private void startMode(CampaignGame.Mode mode) {
        startRun(mode,1);
    }

    private void startRun(CampaignGame.Mode mode,int stage) {
        selectedMode=mode; game=stage==1?new CampaignGame(mode):new CampaignGame(mode,stage); recorded=false;
        runUsedDeveloperMode=developerEnabled;
        game.setAssistance(assistance);
        runId=java.util.UUID.randomUUID(); runPlayer=ArcadeRecords.currentPlayer(); runResult=null; completedLevels=0;
        animationTime=pickupFlash=walkRemaining=cooldown=0; playerFacingLeft=false; transitionRemaining=0;
        handleStart();
    }

    private void handleStart() {
        if(disposed) return;
        if(game.isLevelCleared()) { walkRemaining=0; cooldown=0; }
        game.startGame(); clearInput(); lastFrame=0;
        if(game.isRunning()) { screen=Screen.PLAYING; hideOverlay(); audio.music(true); gameLoop.start(); gameArea.requestFocus(); }
        refreshView();
    }

    private void pause() {
        resumeScreen=screen; game.pauseGame(); clearInput(); audio.music(false); showPauseMenu();
    }
    private void resume() {
        clearInput(); lastFrame=0;
        if(resumeScreen==Screen.COMPLETE) { screen=Screen.COMPLETE; panel("LEVEL COMPLETE"); subtitle("NEXT STAGE"); }
        else handleStart();
    }
    private void showPauseMenu() {
        screen=Screen.PAUSED; panel("PAUSED");
        Button close=button("X",this::resume,"pauseClose"); close.getStyleClass().add("close-button");
        HBox title=new HBox(new Region(),close); HBox.setHgrow(title.getChildren().getFirst(),Priority.ALWAYS);
        menu.getChildren().addFirst(title);
        addButton("Resume",this::resume,"resume");
        addButton("Options",() -> openOptions(Screen.PAUSED),"pauseOptions");
        addButton("Developer Tools",() -> openDeveloperTools(Screen.PAUSED),"pauseDeveloperTools");
        addButton("Exit to Main Menu",this::confirmExit,"exitRun");
        Label controls=new Label("ARROWS  Move\nSPACE   Place bomb\nESC / P Pause / Resume\nR       Remote detonation\nF       Stop kicked bombs");
        controls.getStyleClass().add("controls-guide"); menu.getChildren().add(controls);
    }
    private void confirmExit() {
        screen=Screen.CONFIRM; panel("END CURRENT RUN?");
        subtitle("Your current run will end.\nReturn to Bomberman's main menu?");
        addButton("End Run",this::showMainMenu,"confirmExit");
        addButton("Cancel",this::showPauseMenu,"cancelExit");
    }
    private void showMainMenu() {
        game.pauseGame(); transitionRemaining=0; clearInput(); screen=Screen.MENU;
        hud.setVisible(false); hud.setManaged(false); panel("BOMBERMAN");
        var emblem=new javafx.scene.image.ImageView(CampaignArt.player(KeyCode.RIGHT,0,false,false,false,false));
        emblem.setSmooth(false); emblem.setFitWidth(64); emblem.setFitHeight(96); menu.getChildren().add(emblem);
        addButton("Story Mode",() -> startMode(CampaignGame.Mode.STORY),"storyMode");
        addButton("Time Attack",() -> startMode(CampaignGame.Mode.TIME_ATTACK),"timeAttack");
        addButton("Boss Rush",() -> startMode(CampaignGame.Mode.BOSS_RUSH),"bossRush");
        addButton("Options",() -> openOptions(Screen.MENU),"mainOptions");
        addButton("Developer Tools",() -> openDeveloperTools(Screen.MENU),"mainDeveloperTools");
        addButton("Back to Arcade",this::handleBack,"backToArcade"); audio.music(true);
        if (developerEnabled) subtitle("DEVELOPER MODE • RECORDS OFF");
        var player = ArcadeRecords.currentPlayer();
        if (!developerEnabled && player.identity() == GameResult.Identity.VERIFIED) {
            Label bests = new Label("Loading online bests…");
            bests.setWrapText(true);
            menu.getChildren().add(bests);
            var modes = HighScores.ArcadeMode.forGame("bomberman");
            var reads = modes.stream().map(mode -> HighScores.best(player, mode)).toList();
            java.util.concurrent.CompletableFuture.allOf(reads.toArray(new java.util.concurrent.CompletableFuture<?>[0]))
                    .whenComplete((ignored, failure) -> javafx.application.Platform.runLater(() -> {
                        if (disposed || screen != Screen.MENU || !menu.getChildren().contains(bests)
                                || !player.sameOwner(ArcadeRecords.currentPlayer())) return;
                        if (failure != null) {
                            bests.setText("Online bests unavailable");
                            return;
                        }
                        var text = new java.util.StringJoiner("\n", "ONLINE BESTS\n", "");
                        for (int index = 0; index < modes.size(); index++) {
                            int best = reads.get(index).join();
                            text.add(modes.get(index) + ": " + (best > 0 ? best : "—"));
                        }
                        bests.setText(text.toString());
                    }));
        }
    }

    private void openDeveloperTools(Screen from) {
        developerReturn = from;
        screen = Screen.DEVELOPER;
        clearInput();
        showDeveloperTools();
    }

    private void showDeveloperTools() {
        panel("DEVELOPER TOOLS");
        subtitle("Developer runs never save scores or results.");
        addButton(developerEnabled ? "Disable Developer Mode" : "Enable Developer Mode",
                this::toggleDeveloperMode,"toggleDeveloperMode");
        if (developerEnabled) {
            var stages = new ComboBox<ReviewStage>();
            stages.setId("developerStage");
            stages.setAccessibleText("Review stage");
            stages.getStyleClass().add("developer-stage");
            stages.setMaxWidth(Double.MAX_VALUE);
            for (var mode : CampaignGame.Mode.values()) {
                for (int number = 1; number <= mode.stageCount(); number++) {
                    stages.getItems().add(new ReviewStage(mode, number));
                }
            }
            stages.setValue(developerReturn==Screen.PAUSED ? new ReviewStage(game.mode(),game.getLevel())
                    : new ReviewStage(selectedMode,1));
            menu.getChildren().add(stages);
            addButton("Play Selected Stage",() -> {
                var stage = stages.getValue();
                startRun(stage.mode(),stage.number());
            },"developerPlayStage");
            if (developerReturn == Screen.PAUSED) {
                var previous = button("Previous Level",() -> startRun(game.mode(),game.getLevel()-1),"developerPrevious");
                var next = button("Next Level",() -> startRun(game.mode(),game.getLevel()+1),"developerNext");
                previous.setDisable(game.getLevel() == 1);
                next.setDisable(game.getLevel() == game.totalStages());
                menu.getChildren().add(new FlowPane(8,6,previous,next));
                addButton("Restart Current Level",() -> startRun(game.mode(),game.getLevel()),"developerRestart");
            }
            var assists = new FlowPane(14,10,
                    assistanceBox("Invincibility","developerInvincibility",Assistance.INVINCIBILITY),
                    assistanceBox("Unlimited Lives","developerLives",Assistance.UNLIMITED_LIVES),
                    assistanceBox("Unlimited Bombs","developerBombs",Assistance.UNLIMITED_BOMBS),
                    assistanceBox("Maximum Equipment","developerEquipment",Assistance.MAXIMUM_EQUIPMENT));
            menu.getChildren().add(assists);
            addButton("Restore Normal Rules",() -> {
                assistance.clear();
                applyAssistance();
                showDeveloperTools();
            },"developerRestore");
        }
        addButton("Back",this::closeDeveloperTools,"developerBack");
    }

    private CheckBox assistanceBox(String text,String id,Assistance option) {
        var checkbox = new CheckBox(text);
        checkbox.setId(id);
        checkbox.setSelected(assistance.contains(option));
        checkbox.setOnAction(event -> {
            if (checkbox.isSelected()) assistance.add(option);
            else assistance.remove(option);
            applyAssistance();
        });
        return checkbox;
    }

    private void toggleDeveloperMode() {
        developerEnabled = !developerEnabled;
        if (developerEnabled && developerReturn == Screen.PAUSED) runUsedDeveloperMode = true;
        if (!developerEnabled) assistance.clear();
        applyAssistance();
        showDeveloperTools();
    }

    private void applyAssistance() {
        game.setAssistance(assistance);
        refreshView();
    }

    private void closeDeveloperTools() {
        if (developerReturn == Screen.PAUSED) showPauseMenu();
        else showMainMenu();
    }

    private void showResult(boolean victory) {
        if((screen==Screen.VICTORY || screen==Screen.GAME_OVER) && runResult!=null) return;
        screen=victory?Screen.VICTORY:Screen.GAME_OVER; audio.music(false);
        panel(victory?"VICTORY":"GAME OVER"); subtitle("SCORE "+game.getScore());
        if (runUsedDeveloperMode && developerEnabled) {
            addButton("Restart Current Level",() -> startRun(game.mode(),game.getLevel()),"playAgain");
        } else {
            addButton(victory?"Play Again":"Try Again",() -> startMode(selectedMode),"playAgain");
        }
        addButton("Main Menu",this::showMainMenu,"resultMenu");
        if (runUsedDeveloperMode) {
            subtitle("Practice run • Records disabled");
            return;
        }
        saveStatus=new Label("Saving result…"); saveStatus.setId("resultSaveStatus"); saveStatus.setWrapText(true);
        retrySave=button("Retry Save",()->saveResult(runResult.outcome()),"retryResultSave");
        retrySave.setVisible(false); retrySave.setManaged(false);
        menu.getChildren().addAll(saveStatus,retrySave);
    }
    private void saveResult(GameResult.Outcome outcome) {
        if(recorded || runUsedDeveloperMode) return;
        if(runResult==null) runResult=new GameResult(runId,runPlayer,"bomberman","Bomberman",game.mode().name(),
                game.getScore(),game.getLevel(),completedLevels,outcome,
                java.time.Duration.ofNanos(Math.round(game.elapsed()*1_000_000_000)),java.time.Instant.now());
        recorded=true; saveStatus.setText("Saving result…"); retrySave.setVisible(false); retrySave.setManaged(false);
        GameResult submitted=runResult;
        ArcadeRecords.saveScore(submitted).whenComplete((saved,failure)->javafx.application.Platform.runLater(()->{
            if(disposed || runResult!=submitted) return;
            if(failure!=null) recorded=false;
            if(screen!=Screen.VICTORY && screen!=Screen.GAME_OVER) return;
            if (failure == null) {
                saveStatus.setText(saved.onlineBest().isPresent()
                        ? "Result saved • Online best " + saved.onlineBest().getAsInt()
                        : "Result saved locally");
            } else {
                saveStatus.setText(ArcadeRecords.onlineSaveFailed(failure)
                        ? "Saved locally. Online score not confirmed. Please retry."
                        : "Result not saved. Please retry.");
            }
            retrySave.setVisible(failure!=null); retrySave.setManaged(failure!=null);
        }));
    }
    private void openOptions(Screen from) {
        optionsReturn=from; screen=Screen.OPTIONS; clearInput(); panel("OPTIONS");
        CheckBox music=new CheckBox("Music"); music.setId("musicToggle"); music.setSelected(audio.musicEnabled());
        music.selectedProperty().addListener((p,a,b) -> audio.setMusicEnabled(b));
        Slider musicLevel=new Slider(0,1,audio.musicVolume()); musicLevel.setId("musicVolume"); musicLevel.setAccessibleText("Music volume");
        musicLevel.valueProperty().addListener((p,a,b) -> audio.setMusicVolume(b.doubleValue()));
        CheckBox effects=new CheckBox("Sound effects"); effects.setId("effectsToggle"); effects.setSelected(audio.effectsEnabled());
        effects.selectedProperty().addListener((p,a,b) -> audio.setEffectsEnabled(b));
        Slider effectsLevel=new Slider(0,1,audio.effectsVolume()); effectsLevel.setId("effectsVolume"); effectsLevel.setAccessibleText("Sound effects volume");
        effectsLevel.valueProperty().addListener((p,a,b) -> audio.setEffectsVolume(b.doubleValue()));
        menu.getChildren().addAll(music,musicLevel,effects,effectsLevel);
        addButton("Back",this::showOptionsReturn,"optionsBack");
    }
    private void showOptionsReturn() { if(optionsReturn==Screen.PAUSED) showPauseMenu(); else showMainMenu(); }
    private void panel(String title) {
        overlay.setVisible(true); overlay.setManaged(true); menu.getChildren().clear();
        Label heading=new Label(title); heading.getStyleClass().add("menu-heading"); heading.setWrapText(true);
        menu.getChildren().add(heading);
        javafx.application.Platform.runLater(() -> {
            if(overlay.isVisible() && menu.getChildren().contains(heading))
                menu.getChildren().stream().filter(Button.class::isInstance).findFirst().ifPresent(Node::requestFocus);
        });
    }
    private void subtitle(String text) { Label label=new Label(text); label.setWrapText(true); label.getStyleClass().add("menu-copy"); menu.getChildren().add(label); }
    private Button button(String text,Runnable action,String id) {
        Button b=new Button(text); b.setId(id); b.setMaxWidth(Double.MAX_VALUE); b.setOnAction(e -> action.run()); return b;
    }
    private void addButton(String text,Runnable action,String id) { menu.getChildren().add(button(text,action,id)); }
    private void hideOverlay() { overlay.setVisible(false); overlay.setManaged(false); hud.setVisible(true); hud.setManaged(true); }
    private void handleBack() { suspendSession(); SceneSwitcher.showMenu(root); }
    private void suspendSession() { disposed=true; if(game!=null) game.pauseGame(); if(gameLoop!=null) gameLoop.stop(); clearInput(); audio.close(); }
    private void clearInput() { directions.clear(); abilityHeld.clear(); placing=false; }
    private void movePlayer() {
        facing=directions.peekLast();
        switch(facing) { case UP -> game.movePlayer(-1,0); case DOWN -> game.movePlayer(1,0); case LEFT -> game.movePlayer(0,-1); case RIGHT -> game.movePlayer(0,1); default -> {} }
        facing=game.facingRow()<0?KeyCode.UP:game.facingRow()>0?KeyCode.DOWN:game.facingColumn()<0?KeyCode.LEFT:KeyCode.RIGHT;
        if(facing==KeyCode.LEFT) playerFacingLeft=true; else if(facing==KeyCode.RIGHT) playerFacingLeft=false;
        cooldown=game.moveInterval();
    }
    private void refreshView() {
        developerStatus.setText(developerEnabled ? "DEVELOPER MODE • RECORDS OFF" : "PRACTICE RUN • RECORDS OFF");
        developerStatus.setVisible(developerEnabled || runUsedDeveloperMode);
        developerStatus.setManaged(developerStatus.isVisible());
        String lives=assistance.contains(Assistance.UNLIMITED_LIVES)?"UNLIMITED LIVES":"♥ ".repeat(game.lives());
        String bombs=assistance.contains(Assistance.UNLIMITED_BOMBS)?"UNLIMITED":Integer.toString(game.capacity());
        scoreLabel.setText(lives+"  "+game.worldName()+"  "+game.getLevel()+"/"+game.totalStages()+"   SCORE "+game.getScore()
                +"\nBOMBS "+bombs+"  FIRE "+game.getRange()+"  SPEED "+game.speed()
                +(game.unlocked(CampaignGame.Upgrade.REMOTE_CONTROL)?"  REMOTE [R]":"")
                +(game.unlocked(CampaignGame.Upgrade.KICK)?"  KICK [F]":"")
                +(game.mode()==CampaignGame.Mode.TIME_ATTACK?"   TIME "+(int)Math.ceil(game.remaining()):"")
                +(game.skull()!=null?"   CURSE "+(int)Math.ceil(game.skullRemaining())+"s":""));
        Boss boss=game.boss(); bossHealth.setVisible(boss!=null); bossHealth.setManaged(boss!=null);
        bossLabel.setText(boss==null?"":boss.name+"  "+boss.health()+"/"+boss.maximumHealth);
        if(boss!=null) bossHealth.setProgress((double)boss.health()/boss.maximumHealth);
        drawGame();
    }
    private void drawGame() {
        var g=board.getGraphicsContext2D();
        g.setTransform(1,0,0,1,0,0);g.clearRect(0,0,board.getWidth(),board.getHeight());
        g.setTransform(renderScale,0,0,renderScale,0,0);g.setImageSmoothing(false);
        for(int r=0;r<ArenaMap.ROWS;r++)for(int c=0;c<ArenaMap.COLUMNS;c++)g.drawImage(CampaignArt.tile(game.world(),game.arena().tiles()[r][c],r,c),c*32,r*32,32,32);
        var exit=ArenaMap.exit();g.setFill(game.exitOpen()?Color.AQUAMARINE:Color.DARKSLATEBLUE);g.fillRoundRect(exit.column()*32+5,exit.row()*32+5,22,22,5,5);
        g.setFill(Color.web("#111726"));g.fillRect(exit.column()*32+11,exit.row()*32+11,10,10);
        for(var e:game.upgrades().entrySet())g.drawImage(CampaignArt.upgrade(e.getValue()),e.getKey().column()*32+3,e.getKey().row()*32+3,26,26);
        Boss boss=game.boss();
        if(boss!=null&&boss.health()>0&&boss.state()==Boss.State.TELEGRAPHING){
            g.setFill(Color.color(1,.36,.16,.28+.17*Math.abs(Math.sin(animationTime*9))));
            g.setStroke(Color.web("#ffca76"));
            for(var c:boss.warning()){g.fillRect(c.column()*32,c.row()*32,32,32);g.strokeRect(c.column()*32+3,c.row()*32+3,26,26);}
        }
        for(var h:game.hazards()){
            double wait=h.at()-game.elapsed();g.setStroke(h.kind().equals("LASER")?Color.HOTPINK:Color.GOLD);g.setLineWidth(2);
            double x=h.cell().column()*32,y=h.cell().row()*32;g.strokeOval(x+5,y+5,22,22);
            if(h.kind().equals("DEBRIS")){g.setFill(Color.SANDYBROWN);g.fillRect(x+11,y-Math.min(26,wait*25),10,10);}
            else if(h.kind().equals("PROJECTILE")||h.kind().equals("SPARK")){g.setFill(Color.ORANGE);g.fillOval(x+12,y+12,8,8);}
        }
        for(var e:game.enemies()){
            if(e.type==ArenaEnemy.Type.FIRE_GHOST)
                g.drawImage(CampaignArt.enemy(e.type,animationTime),e.drawColumn*32+2,e.drawRow*32+4,28,28);
            else g.drawImage(CampaignArt.enemy(e.type,animationTime),e.drawColumn*32+2,e.drawRow*32-10,28,42);
        }
        if(boss!=null&&(boss.health()>0||boss.defeatOpacity()>0))
            BossAnimation.draw(g,boss,game.world(),animationTime);
        for(Bomb b:game.getBombs()){
            var m=game.motion(b);double r=b.getRow(),c=b.getColumn(),lift=0;
            if(m.airborne()){double t=m.progress();r=m.fromRow+(r-m.fromRow)*t;c=m.fromColumn+(c-m.fromColumn)*t;lift=Math.sin(t*Math.PI)*36;}
            else if(m.dr!=0||m.dc!=0){double fraction=Math.max(0,m.clock/BombermanBalance.KICK_INTERVAL);r-=m.dr*fraction;c-=m.dc*fraction;}
            g.drawImage(BombermanArt.bomb(game.remote(b)?2:b.getSecondsRemaining()),c*32+4,r*32+4-lift,24,24);
            g.setStroke(game.hostile(b)?Color.ORANGERED:game.remote(b)?Color.CYAN:Color.TRANSPARENT);g.setLineWidth(2);g.strokeOval(c*32+5,r*32+5-lift,22,22);
        }
        for(var b:game.blasts()){
            g.setGlobalAlpha(b.hostile()?.85:1);
            double x=b.column()*32,y=b.row()*32;
            if(b.kind().equals("LASER")){g.setStroke(Color.HOTPINK);g.setLineWidth(10);g.strokeLine(x,y+16,x+32,y+16);g.setStroke(Color.WHITE);g.setLineWidth(3);g.strokeLine(x+16,y,x+16,y+32);}
            else if(b.kind().equals("PROJECTILE")||b.kind().equals("SPARK")){g.setFill(Color.ORANGE);g.fillOval(x+5,y+5,22,22);g.setFill(Color.LIGHTYELLOW);g.fillOval(x+11,y+11,10,10);}
            else if(b.kind().equals("WAVE")){g.setStroke(Color.GOLD);g.setLineWidth(4);g.strokeOval(x+2,y+2,28,28);}
            else g.drawImage(BombermanArt.blast(b.expires()-game.elapsed()),x,y,32,32);
        }
        g.setGlobalAlpha(game.skull()==CampaignGame.Skull.INVISIBLE?.15:game.hurt()&&(int)(animationTime*12)%2==0?.35:1);
        g.drawImage(CampaignArt.player(playerFacingLeft?KeyCode.LEFT:KeyCode.RIGHT,animationTime,walkRemaining>0,game.isGameOver(),game.hasWon()||game.isLevelCleared(),game.hurt()&&game.lives()<3),game.drawColumn()*32,game.drawRow()*32-16,32,48);g.setGlobalAlpha(1);
        if(pickupFlash>0){g.setStroke(Color.GOLD);g.setLineWidth(3);g.strokeOval(game.drawColumn()*32-3,game.drawRow()*32-8,38,44);}
        if(game.skull()!=null){g.setStroke(Color.MEDIUMPURPLE);g.strokeOval(game.drawColumn()*32+2,game.drawRow()*32+20,28,10);}
    }
}
