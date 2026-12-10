package edu.farmingdale.csc311capstone.SpaceInvaders;

import edu.farmingdale.csc311capstone.SceneSwitcher;
import edu.farmingdale.csc311capstone.SpaceInvaders.classic.Alien;
import edu.farmingdale.csc311capstone.SpaceInvaders.audio.GameAudio;
import edu.farmingdale.csc311capstone.SpaceInvaders.extermination.*;
import edu.farmingdale.csc311capstone.SpaceInvaders.graphics.Backgrounds;
import edu.farmingdale.csc311capstone.SpaceInvaders.graphics.BossAsteroid;
import edu.farmingdale.csc311capstone.SpaceInvaders.graphics.StageBackground;
import edu.farmingdale.csc311capstone.SpaceInvaders.graphics.PixelFont;
import edu.farmingdale.csc311capstone.SpaceInvaders.graphics.ClassicDraw;
import edu.farmingdale.csc311capstone.SpaceInvaders.graphics.ExterminationDraw;
import javafx.animation.AnimationTimer;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TabPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleConsumer;

import static edu.farmingdale.csc311capstone.SpaceInvaders.graphics.ExterminationDraw.BULLET_COLORS;
import static edu.farmingdale.csc311capstone.SpaceInvaders.graphics.PixelFont.MENU_ARROW;
import static edu.farmingdale.csc311capstone.SpaceInvaders.graphics.Sprites.*;

/**
 * Connects spaceinvaders-view.fxml to {@link SpaceInvadersMechanics}: runs the game loop,
 * reads the keyboard and draws the game on a Canvas.
 *
 * The game opens on its own menu: a big pixel title and three options picked with the arrow keys
 * and Space. Start Game opens the mode select; Planet Defense shows its intro (what each alien is worth) for 5 seconds,
 * which Space skips, and then the game begins. During a game, Esc or the Space Invaders Menu button
 * returns to the menu. Sandbox (a developer screen, to be hidden before release) is where Extermination
 * levels get designed; Esc leaves it.
 *
 * Controls: Left/Right or A/D to move, Space to fire, Enter to start or play again after a game over.
 */
public class SpaceInvadersController {

    private static final Color TITLE = Color.LIMEGREEN;
    private static final Color OPTION = Color.WHITE;
    private static final Color OPTION_UNAVAILABLE = Color.GRAY;

    /** Menu options, top to bottom. */
    private static final String[] MENU_OPTIONS = {"START GAME", "SCOREBOARD", "SANDBOX", "DEMO LEVEL", "BACK TO MAIN MENU"};
    private static final int START_GAME = 0;
    private static final int SCOREBOARD = 1;
    /** Developer-only level designer for Extermination. To be hidden or removed before release. */
    private static final int SANDBOX = 2;
    /** Developer option shown with SANDBOX: a short Extermination run (first wave, the asteroid, then the boss). */
    private static final int DEMO_LEVEL = 3;
    private static final int BACK_TO_MAIN_MENU = 4;
    /**
     * Whether SANDBOX shows on the menu when the game opens. It's hidden for release. To show it for a
     * demo, press F12 on the menu (shows or hides it until the game is closed), or set this to true.
     */
    private static final boolean SANDBOX_ON_MENU = false;
    private static final Color OPTION_DEVELOPER = Color.ORANGE;

    /** Game modes on the mode select screen, top to bottom. Extermination isn't built yet. */
    private static final String[] MODE_OPTIONS = {"PLANET DEFENSE", "EXTERMINATION", "BACK"};
    private static final int PLANET_DEFENSE = 0;
    private static final int EXTERMINATION = 1;
    private static final int MODE_BACK = 2;

    /** How long the Planet Defense intro shows before the game starts on its own. */
    private static final double INTRO_SECONDS = 5;

    /** Which screen is showing. */
    private enum Screen { MENU, MODE_SELECT, INTRO, PLAYING, DEFENSE_NAME, SANDBOX, RUN, SCORES }

    /** Where an Extermination run is: playing a level, between levels, just ended, or typing a name. */
    private enum RunPhase { MAP, PLAYING, STAGE_CLEAR, CONTINUE, ENDED, NAME }

    private static final String RUN_CONTROLS =
            "Arrows: move    Shift: focus    Z: fire    X: bomb    Enter: pause    Esc: quit";

    private static final String GAME_CONTROLS = "Left/Right or A/D: move    Space: fire    Esc: menu";
    private static final String SANDBOX_CONTROLS =
            "SANDBOX (developer)    Enter: play/pause    Arrows: fly    Shift: focus    Z: fire    X: bomb    M: next power stage    Esc: menu";
    /** What the mouse does with each editor tool, shown under the tool buttons. */
    private static final String PLACE_TOOL_HINT = """
            Click: place (at an edge it flies in)
            Click an enemy or a path dot: select it
            Drag an enemy: move it with its path
            Right click an enemy: delete it""";
    private static final String PATH_TOOL_HINT = """
            Select an enemy, then click or drag to
            draw its path (at an edge it flies off)
            Right click: undo the last click or drag""";

    /** What each bullet pattern does, shown under the pattern buttons. */
    private static final Map<Pattern, String> PATTERN_HINTS = Map.of(
            Pattern.NONE, "Doesn't shoot.",
            Pattern.AIMED, "At the player; extra bullets form a line.",
            Pattern.FAN, "A spread of bullets aimed at the player.",
            Pattern.RING, "A full circle of bullets.",
            Pattern.SPIRAL, "A circle that turns a bit every shot.",
            Pattern.RANDOM, "Bullets sprayed at random toward the player.",
            Pattern.LASER, "Beams: a warning line, then the beam. Spread fans out several (360 = all around); size sets the width.",
            Pattern.WALL, "A straight line of bullets side by side, all flying the same way.");
    /** What each aim does, shown on the Aim tab. */
    private static final Map<Aim, String> AIM_HINTS = Map.of(
            Aim.PLAYER, "Every shot goes at you.",
            Aim.ONCE, "Locks onto you at the phase's first shot, then keeps shooting that way. Good for walls.",
            Aim.FIXED, "Always the direction below, wherever you are. Aim at a wall and add bounces, or park "
                    + "enemies with long lasers to build a cage.");
    private static final Color PATH = Color.web("#555555");
    private static final Color PATH_SELECTED = Color.YELLOW;
    /** How much one press of - or + changes the selected enemy's speed. */
    private static final double SPEED_STEP = 20;
    /** While dragging a path, a waypoint is dropped each time the mouse has moved this many pixels. */
    private static final double DRAG_POINT_SPACING = 12;
    /** How much one press of , or . changes the selected enemy's spawn time, in seconds. */
    private static final double SPAWN_TIME_STEP = 0.5;

    // Extermination colours
    private static final Color SHIP = Color.WHITE;
    private static final Color HITBOX = Color.RED;

    /** Best score for as long as the app is open. */
    private static int highScore = 0;

    /**
     * The journey map shown before each stage: one destination per stage, Stage 1 first, joined by a dotted
     * track. Planet art: Batuhan's Pixel Planet Pack (CC BY 4.0, credit required).
     * Each is {name, picture, x, y} (x, y = the planet's center on the map).
     */
    private static final Object[][] DESTINATIONS = {
            {"URANUS", loadImage("map_uranus.png"), 280.0, 290.0}};
    /** How many screen pixels each map planet pixel takes. */
    private static final double MAP_PIXEL_SCALE = 3;
    /** Seconds the map stays up before the stage starts, its last FIZZLE_TIME fizzling out (Z or Space skips ahead). */
    private static final double MAP_TIME = 4;
    /** Seconds the map takes to fizzle into black, and the stage to fizzle in from black. */
    private static final double FIZZLE_TIME = 0.8;
    /** Size of the fizzle's squares, in screen pixels. */
    private static final int FIZZLE_BLOCK = 8;
    /** When each fizzle square turns (0 to 1), shuffled once so the squares go in a random order. */
    private static final double[] FIZZLE_ORDER = new double[(560 / FIZZLE_BLOCK) * (560 / FIZZLE_BLOCK)];
    static {
        java.util.Random random = new java.util.Random(311);
        for (int i = 0; i < FIZZLE_ORDER.length; i++) {
            FIZZLE_ORDER[i] = random.nextDouble();
        }
    }
    /** Which stages have the boss background (after their asteroid passes), Stage 1 first. */
    private static final boolean[] BOSS_BACKGROUNDS = {true, false};
    /** Which background each stage uses, Stage 1 first. A stage past the end of the list is plain black. */
    private static final StageBackground[] STAGE_BACKGROUNDS = {StageBackground.BLUE_SPACE, null};
    /** The music and sound effects (see GameAudio). */
    private final GameAudio audio = new GameAudio();
    /** The colossal asteroid before a stage's boss (see BossAsteroid). */
    private final BossAsteroid bossAsteroid = new BossAsteroid();

    /** Picks the song for what's on screen and how loud it is, and the asteroid's rumble. Called every frame. */
    private void updateMusic() {
        audio.updateRumble(screen == Screen.RUN ? bossAsteroid.rumbleLevel(sandbox) : 0, runPaused);
        String wanted = null;
        double level = 1;
        if (screen == Screen.RUN && runPhase != RunPhase.MAP && runPhase != RunPhase.NAME) {
            boolean bossPart = bossAsteroid.isPast(sandbox);
            wanted = bossPart ? GameAudio.BOSS_MUSIC : GameAudio.LEVEL_MUSIC;
            level = bossPart ? bossAsteroid.bossMusicLevel(sandbox) : bossAsteroid.levelMusicLevel(sandbox);
        } else if (screen == Screen.MENU || screen == Screen.MODE_SELECT || screen == Screen.SCORES) {
            wanted = GameAudio.TITLE_MUSIC;
            // Picking a mode fizzles the screen out; the song fades out with it
            double fade = screen == Screen.MODE_SELECT && modeFizzleLeft > 0 ? modeFizzleLeft / FIZZLE_TIME : 1;
            level = Math.max(0, Math.min(1, fade));
        } else if (screen == Screen.INTRO || screen == Screen.PLAYING) {
            // Planet Defense: one song from the intro on, carrying on through every wave, game over and replay
            wanted = GameAudio.DEFENSE_MUSIC;
        }
        audio.updateMusic(wanted, level, runPaused);
    }

    /** Plays the sound effects for what happened since the last frame. Called every frame. */
    private void updateSounds() {
        audio.updateSounds(sandbox, screen == Screen.RUN && !runPaused || screen == Screen.SANDBOX);
        audio.updateClassicSounds(game, screen == Screen.PLAYING && game != null && !game.isGameOver());
    }

    @FXML private BorderPane root;
    @FXML private Label scoreLabel;
    @FXML private Label bestLabel;
    @FXML private Label livesLabel;
    @FXML private Label waveLabel;
    @FXML private Canvas canvas;
    @FXML private HBox topBar;
    @FXML private Button titleButton;
    @FXML private Label controlsLabel;

    // Sandbox level editor panel
    @FXML private ScrollPane sandboxPanel;
    @FXML private Button playButton;
    @FXML private Label waveTitle;
    @FXML private Label waveRuleLabel;
    @FXML private HBox waveRuleButtons;
    @FXML private ToggleButton afterClearedButton;
    @FXML private ToggleButton afterStartedButton;
    @FXML private Label waitLabel;
    @FXML private Spinner<Double> waitSpinner;
    @FXML private CheckBox waveBombCheck;
    @FXML private ToggleButton placeToolButton;
    @FXML private ToggleButton pathToolButton;
    @FXML private Label toolHint;
    @FXML private Label enemyTypeTitle;
    @FXML private HBox enemyTypeButtons;
    @FXML private ToggleButton squidButton;
    @FXML private ToggleButton crabButton;
    @FXML private ToggleButton octopusButton;
    @FXML private Label selectedTitle;
    @FXML private TabPane selectedTabs;
    @FXML private Label stopPointName;
    @FXML private Label repeatGapLabel;
    @FXML private Label untilLabel;
    @FXML private ToggleButton repeatTimerButton;
    @FXML private ToggleButton repeatGoneButton;
    @FXML private Label stopHint;
    @FXML private Label speedLabel;
    @FXML private Spinner<Double> speedSpinner;
    @FXML private Label countLabel;
    @FXML private Spinner<Double> countSpinner;
    @FXML private Spinner<Double> healthSpinner;
    @FXML private Spinner<Double> repeatsSpinner;
    @FXML private Spinner<Double> repeatGapSpinner;
    @FXML private MenuButton formationButton;
    @FXML private Spinner<Double> spacingSpinner;
    @FXML private Label spawnLabel;
    @FXML private Spinner<Double> spawnSpinner;
    @FXML private CheckBox loopCheck;
    @FXML private Label stopLabel;
    @FXML private Spinner<Double> stopSpinner;
    @FXML private CheckBox fireStoppedCheck;
    @FXML private CheckBox faceMovementCheck;
    @FXML private MenuButton pointingButton;
    @FXML private CheckBox bossCheck;
    @FXML private javafx.scene.layout.VBox bossBox;
    @FXML private TextField cardNameField;
    @FXML private Spinner<Double> cardHealthSpinner;
    @FXML private ToggleButton moveStayButton;
    @FXML private ToggleButton moveWanderButton;
    @FXML private Spinner<Double> hopSpinner;
    @FXML private Label lastsLabel;
    @FXML private Label attackMessage;
    @FXML private javafx.scene.control.Tab bossTab;
    @FXML private javafx.scene.layout.VBox bossTabBox;
    @FXML private javafx.scene.layout.VBox bulletsBox;
    @FXML private javafx.scene.layout.VBox attackBox;
    @FXML private javafx.scene.layout.VBox groupBox;
    @FXML private javafx.scene.layout.VBox aimSettings;
    @FXML private javafx.scene.layout.VBox directionBox;
    @FXML private HBox aimButtons;
    @FXML private Label attackTitle;
    @FXML private Label patternsInfo;
    @FXML private Label aimTitle;
    @FXML private Label pathTitle;
    @FXML private Spinner<Double> delaySpinner;
    @FXML private javafx.scene.layout.VBox pointFireBox;
    @FXML private MenuButton atPointButton;
    @FXML private MenuButton quickPatternMenu;
    @FXML private Label pointAttacksTitle;
    @FXML private javafx.scene.layout.VBox pointAttackList;
    @FXML private MenuButton addPointAttackMenu;
    @FXML private javafx.scene.layout.HBox pointShotsRow;
    @FXML private Label pointShotsLabel;
    @FXML private Spinner<Double> pointShotsSpinner;
    @FXML private ToggleButton movePathButton;
    @FXML private javafx.scene.layout.VBox routeBox;
    @FXML private ToggleButton drawRouteButton;
    @FXML private Label routeStopLabel;
    @FXML private Spinner<Double> routeStopSpinner;
    @FXML private Spinner<Double> routeSpeedSpinner;
    @FXML private ToggleButton routeOnceButton;
    @FXML private ToggleButton routeLoopButton;
    @FXML private ToggleButton routeBounceButton;
    @FXML private Label levelInfo;
    @FXML private Label saveMessage;
    @FXML private ToggleButton patternNone;
    @FXML private ToggleButton patternAimed;
    @FXML private ToggleButton patternFan;
    @FXML private ToggleButton patternRing;
    @FXML private ToggleButton patternSpiral;
    @FXML private ToggleButton patternRandom;
    @FXML private ToggleButton patternLaser;
    @FXML private ToggleButton patternWall;
    @FXML private MenuButton quickWaveMenu;
    @FXML private ToggleButton aimPlayer;
    @FXML private ToggleButton aimOnce;
    @FXML private ToggleButton aimFixed;
    @FXML private Label aimHint;
    @FXML private Label directionLabel;
    @FXML private Spinner<Double> directionSpinner;
    @FXML private Spinner<Double> sweepSpinner;
    @FXML private Spinner<Double> swingSpinner;
    @FXML private Spinner<Double> beamSpinner;
    @FXML private Spinner<Double> wallWidthSpinner;
    @FXML private Spinner<Double> bulletSizeSpinner;
    @FXML private Button colorButton;
    @FXML private Button shapeButton;
    @FXML private HBox bulletPictureRow;
    @FXML private MenuButton bulletPictureButton;
    @FXML private Canvas bulletPreview;
    @FXML private Spinner<Double> pictureSizeSpinner;
    @FXML private Spinner<Double> bouncesSpinner;
    @FXML private Spinner<Double> stepSplitSpinner;
    @FXML private Label patternHint;
    @FXML private Label bulletCountLabel;
    @FXML private Spinner<Double> bulletCountSpinner;
    @FXML private Label spreadLabel;
    @FXML private Spinner<Double> spreadSpinner;
    @FXML private Label bulletSpeedLabel;
    @FXML private Spinner<Double> bulletSpeedSpinner;
    @FXML private Label intervalLabel;
    @FXML private Spinner<Double> intervalSpinner;
    @FXML private Label firstShotLabel;
    @FXML private Spinner<Double> firstShotSpinner;
    @FXML private Label spinLabel;
    @FXML private Spinner<Double> spinSpinner;
    @FXML private Label followLabel;
    @FXML private ToggleButton followClearedButton;
    @FXML private ToggleButton followSpawnedButton;
    @FXML private Label phaseTitle;
    @FXML private Spinner<Double> lastsSpinner;
    @FXML private Label movesTitle;
    @FXML private Spinner<Double> accelSpinner;
    @FXML private Spinner<Double> curveSpinner;
    @FXML private Spinner<Double> waveSpinner;
    @FXML private Spinner<Double> waveRateSpinner;
    @FXML private HBox fromRow;
    @FXML private Button fromEnemyButton;
    @FXML private ToggleButton fromSpotButton;
    @FXML private Label fromHint;
    @FXML private Label stepTitle;
    @FXML private javafx.scene.layout.VBox stepBox;
    @FXML private Spinner<Double> stepTimeSpinner;
    @FXML private Spinner<Double> stepSpeedSpinner;
    @FXML private Spinner<Double> stepAccelSpinner;
    @FXML private Spinner<Double> stepCurveSpinner;
    @FXML private Spinner<Double> stepTurnSpinner;
    @FXML private CheckBox stepAimCheck;
    /** Set while the panel copies the selected enemy into the sliders, so that doesn't count as a change. */
    private boolean refreshingPanel = false;

    private SpaceInvadersMechanics game;
    /** The Extermination game running in the sandbox. */
    private Extermination sandbox;
    /** The alien type a click places in the sandbox (keys 1, 2, 3). */
    private Alien.Type placingType = Alien.Type.SQUID;
    /** Place mode puts down enemies; path mode gives the selected enemy its flight path (key P). */
    private boolean pathMode = false;
    /** The enemy whose path is being edited in path mode. */
    private EnemyDesign selectedEnemy;
    /** The point of the selected enemy's path whose stop is being edited: 0 is the start, 1 the first waypoint. */
    private int selectedPoint = 0;
    /** The enemy selectedPoint belongs to; picking another enemy goes back to its start. */
    private EnemyDesign pointOwner;
    /** True after "Wait for a group" is pressed: the next click on an enemy picks the group to wait for. */
    private boolean pickingFollow = false;
    /** True while the next click on the map picks the group the selected one keeps coming until. */
    private boolean pickingUntil = false;
    /** True while the next click on the map picks the spot the selected pattern fires from. */
    private boolean pickingFromSpot = false;
    /** The pattern whose fire spot (cyan cross) is being dragged, or null. */
    private ShotPhase draggingSpot = null;
    /** Shown under the wait buttons when a picked group can't be used. */
    private String followProblem = "";
    /** The selected enemy's shot phase being edited (0 is the first), and the bullet step in it. */
    private int selectedPhase = 0;
    /** True while clicks on the map add points to the boss attack's own movement path; and the point being edited. */
    private boolean drawingRoute = false;
    private int routePoint = 0;
    private int selectedStep = 0;
    /** How close (pixels) a click must be to a path dot to select it. */
    private static final double POINT_PICK_RADIUS = 8;
    /** A new boss path point this close (px) to level with the last one lines up with it exactly. */
    private static final double ROUTE_SNAP = 15;
    /** The wave being edited: new enemies go in it, and only its enemies are shown and picked. */
    private int editWave = 0;
    /** While paused the sandbox stands still, so enemies and paths can be set up calmly. */
    private boolean paused = true;
    /** True while the mouse button is held down drawing the selected enemy's path. */
    private boolean drawingPath = false;
    /** Set while the mouse is held on a group in the Place tool: dragging then moves the group. */
    private boolean draggingGroup = false;
    /** Whether that drag has gone far enough to count as a move (a plain click shouldn't nudge the path). */
    private boolean groupMoved = false;
    /** Whether that press was on the group that was already selected. */
    private boolean pressedOnSelected = false;
    private double dragFromX;
    private double dragFromY;
    private static final double MOVE_THRESHOLD = 4;
    /** Where the mouse is over the canvas, for the placement preview. Negative when it's off the canvas. */
    private double mouseX = -1;
    private double mouseY = -1;
    private Screen screen = Screen.MENU;
    private double introTimeLeft;
    /**
     * Set when a Space press picks a menu option or skips the intro, so that the same press (or its key
     * repeat while held) doesn't also skip the intro or fire the first shot. Cleared when Space is let go.
     */
    private boolean waitForSpaceRelease;
    private int selectedOption = START_GAME;
    /** Whether SANDBOX is on the menu right now. Starts as SANDBOX_ON_MENU, F12 on the menu flips it. */
    private boolean sandboxOnMenu = SANDBOX_ON_MENU;
    /** Whether the run being played is the DEMO LEVEL instead of the full stages. */
    private boolean demoRun;
    private int selectedMode = PLANET_DEFENSE;
    private final Set<KeyCode> heldKeys = new HashSet<>();
    private long lastFrame;
    /** Time not yet played in the sandbox, which runs in fixed ticks of 1/60 s. */
    private double sandboxTimeOwed = 0;
    /** How far the ship leans now, from -1 (left) to 1 (right); it eases toward the way it's flying. */
    private double shipLean = 0;
    /** Set when X is pressed, so the next game tick uses a bomb. */
    private boolean bombQueued = false;
    // An Extermination run. While it's on, `sandbox` holds the run's game and the editor's level waits in editorLevel.
    private boolean inRun = false;
    private Extermination editorLevel;
    private List<String> runLevels;
    private int runStage;
    private RunPhase runPhase;
    private double runTimer;
    private boolean runWon;
    private boolean runPaused;
    private double runTimeOwed;
    /** On the CONTINUE? screen: true while YES is picked. */
    private boolean continueYes = true;
    private final char[] nameLetters = {'A', 'A', 'A'};
    private int nameSlot;
    /** The scoreboard, read when first shown; and the line to light up on it (-1 for none). */
    private Scoreboard scoreboard;
    private int scoreboardHighlight = -1;
    /** Planet Defense's own scoreboard (levelReached is the wave the game ended on), read when first shown. */
    private Scoreboard defenseScoreboard;
    /** True while the scoreboard screen shows Planet Defense's board, false for Extermination's. */
    private boolean showingDefenseBoard = true;
    /** Planet Defense game over: seconds since it ended, and whether it was sent to the arcade's records. */
    private double defenseOverTime;
    private boolean defenseResultSaved;
    private boolean defenseNameOffered;
    /** When the Planet Defense game or the Extermination run started (System.nanoTime), for the arcade's records. */
    private long defenseStartNanos;
    private long runStartNanos;
    /** Who is playing (the signed-in player, or a guest), taken when a game or run starts. */
    private edu.farmingdale.csc311capstone.GameResult.Player recordPlayer =
            edu.farmingdale.csc311capstone.GameResult.Player.guest();
    /** Seconds after Planet Defense's game over before the name entry (or the scoreboard) opens. */
    private static final double DEFENSE_NAME_DELAY = 2;

    private final AnimationTimer loop = new AnimationTimer() {
        @Override
        public void handle(long now) {
            double deltaSeconds = lastFrame == 0 ? 0 : (now - lastFrame) / 1_000_000_000.0;
            lastFrame = now;
            // Cap the step so a slow frame doesn't teleport the cannon
            deltaSeconds = Math.min(deltaSeconds, 0.05);
            updateMusic();
            updateSounds();
            switch (screen) {
                case MENU -> drawMenu();
                case MODE_SELECT -> {
                    drawModeSelect();
                    if (modeFizzleLeft > 0) {
                        // A mode was picked: the screen fizzles out, then the run's map or the Planet Defense intro fizzles in
                        modeFizzleLeft -= deltaSeconds;
                        drawFizzle(canvas.getGraphicsContext2D(), Math.min(1, 1 - modeFizzleLeft / FIZZLE_TIME));
                        if (modeFizzleLeft <= 0) {
                            modeFizzleLeft = 0;
                            if (fizzleToDefense) {
                                showIntro();
                            } else {
                                startRun();
                            }
                        }
                    }
                }
                case INTRO -> {
                    introTimeLeft -= deltaSeconds;
                    if (introTimeLeft <= 0) {
                        startGame();
                    } else {
                        drawIntro();
                    }
                }
                case PLAYING -> {
                    boolean fire = heldKeys.contains(KeyCode.SPACE) && !waitForSpaceRelease;
                    game.update(deltaSeconds, horizontalInput(), fire);
                    defenseFizzleInLeft = Math.max(0, defenseFizzleInLeft - deltaSeconds);
                    if (game.isGameOver()) {
                        defenseGameOver(deltaSeconds);
                    }
                    if (screen == Screen.PLAYING) {
                        draw();
                    }
                }
                case DEFENSE_NAME -> drawNameEntry(canvas.getGraphicsContext2D(), "GAME OVER", Color.RED, game.getScore());
                case RUN -> {
                    updateRun(deltaSeconds);
                    if (screen == Screen.RUN) { // the run may have just ended and moved to the scoreboard
                        drawRun();
                    }
                }
                case SCORES -> drawScoreboard();
                case SANDBOX -> {
                    if (!paused) {
                        // Fixed 60 ticks per second whatever the screen's frame rate, so patterns repeat exactly
                        boolean fire = heldKeys.contains(KeyCode.Z) && !waitForSpaceRelease;
                        sandboxTimeOwed += deltaSeconds;
                        while (sandboxTimeOwed >= GameSettings.TICK) {
                            sandbox.tick(axis(KeyCode.LEFT, KeyCode.RIGHT), axis(KeyCode.UP, KeyCode.DOWN),
                                    heldKeys.contains(KeyCode.SHIFT), fire, bombQueued);
                            bombQueued = false;
                            sandboxTimeOwed -= GameSettings.TICK;
                        }
                    }
                    drawSandbox();
                    refreshPanel();
                }
            }
        }
    };

    /** Room left for the title bar, the score bar and a small gap when the game is scaled to the screen. */
    private static final double WINDOW_EXTRA_HEIGHT = 125;
    /** Room left for the sandbox's editor panel when the game is scaled to the screen. */
    private static final double WINDOW_EXTRA_WIDTH = 400;

    @FXML
    private void initialize() {
        game = new SpaceInvadersMechanics();
        canvas.setWidth(SpaceInvadersMechanics.PLAYFIELD_WIDTH);
        canvas.setHeight(SpaceInvadersMechanics.PLAYFIELD_HEIGHT);
        fitCanvasToScreen();

        root.sceneProperty().addListener((obs, oldScene, scene) -> {
            if (scene != null) {
                attachTo(scene);
            } else {
                loop.stop();      // the game was taken off the screen
                audio.stopAll();
            }
        });

        canvas.setOnMousePressed(this::onSandboxMouse);
        canvas.setOnMouseDragged(this::onSandboxDrag);
        canvas.setOnMouseReleased(e -> {
            drawingPath = false;
            if (draggingGroup && pressedOnSelected && !groupMoved) {
                selectedEnemy = groupAt(e.getX(), e.getY()); // a plain click on stacked groups picks the next
                pointOwner = selectedEnemy;
                selectedPoint = 0;
            }
            draggingGroup = false;
            pressedOnSelected = false;
            draggingSpot = null;
        });
        canvas.setOnMouseMoved(e -> {
            mouseX = e.getX();
            mouseY = e.getY();
        });
        canvas.setOnMouseExited(e -> mouseX = -1);

        // Number boxes: type a value (Enter to confirm, Esc to cancel) or use the arrows.
        // A change applies to the selected enemy, or to the wave being edited, right away.
        setUpNumberBox(speedSpinner, GameSettings.MIN_ENEMY_SPEED, GameSettings.MAX_ENEMY_SPEED, 10, 0,
                v -> { if (selectedEnemy != null) selectedEnemy.setSpeed(v); });
        setUpNumberBox(spacingSpinner, GameSettings.MIN_SPACING, GameSettings.MAX_SPACING, 5, 0,
                v -> { if (selectedEnemy != null) selectedEnemy.setSpacing(v); });
        setUpNumberBox(repeatsSpinner, 0, GameSettings.MAX_REPEATS, 1, 0,
                v -> { if (selectedEnemy != null) selectedEnemy.setRepeats((int) Math.round(v)); });
        setUpNumberBox(repeatGapSpinner, GameSettings.MIN_REPEAT_GAP, GameSettings.MAX_REPEAT_GAP, 0.5, 1,
                v -> { if (selectedEnemy != null) selectedEnemy.setRepeatGap(v); });
        setUpNumberBox(healthSpinner, 1, GameSettings.MAX_HEALTH, 1, 0,
                v -> { if (selectedEnemy != null) selectedEnemy.setHealth((int) Math.round(v)); });
        setUpNumberBox(countSpinner, 1, GameSettings.MAX_COUNT, 1, 0,
                v -> { if (selectedEnemy != null) selectedEnemy.setCount((int) Math.round(v)); });
        setUpNumberBox(spawnSpinner, 0, GameSettings.MAX_SPAWN_TIME, 0.5, 1,
                v -> { if (selectedEnemy != null) selectedEnemy.setSpawnTime(v); });
        setUpNumberBox(waitSpinner, 0, GameSettings.MAX_WAVE_WAIT, 0.5, 1,
                v -> { if (sandbox != null) sandbox.getWaves().get(editWave).setWait(v); });
        setUpNumberBox(bulletCountSpinner, 1, GameSettings.MAX_BULLETS_PER_SHOT, 1, 0,
                v -> { if (phase() != null) phase().setBulletCount((int) Math.round(v)); });
        setUpNumberBox(spreadSpinner, 0, 360, 5, 0,
                v -> { if (phase() != null) phase().setSpread(v); });
        setUpNumberBox(bulletSpeedSpinner, GameSettings.MIN_BULLET_SPEED, GameSettings.MAX_BULLET_SPEED, 10, 0,
                v -> { if (phase() != null) phase().setBulletSpeed(v); });
        setUpNumberBox(intervalSpinner, GameSettings.MIN_FIRE_INTERVAL, GameSettings.MAX_FIRE_INTERVAL, 0.05, 2,
                v -> { if (phase() != null) phase().setFireInterval(v); });
        setUpNumberBox(firstShotSpinner, 0, GameSettings.MAX_FIRST_SHOT_TIME, 0.1, 1,
                v -> { if (selectedEnemy != null) selectedEnemy.setFirstShotDelay(v); });
        setUpNumberBox(spinSpinner, -90, 90, 1, 0,
                v -> { if (phase() != null) phase().setSpin(v); });
        setUpNumberBox(bulletSizeSpinner, GameSettings.MIN_BULLET_SIZE, GameSettings.MAX_BULLET_SIZE, 1, 0,
                v -> { if (phase() != null) phase().setBulletSize(v); });
        setUpNumberBox(pictureSizeSpinner, GameSettings.MIN_PICTURE_SIZE * 100, GameSettings.MAX_PICTURE_SIZE * 100, 10, 0,
                v -> { if (phase() != null) phase().setPictureSize(v / 100); });
        setUpNumberBox(bouncesSpinner, 0, GameSettings.MAX_BOUNCES, 1, 0,
                v -> { if (phase() != null) phase().setBounces((int) Math.round(v)); });
        setUpNumberBox(stepSplitSpinner, 0, GameSettings.MAX_SPLIT, 1, 0,
                v -> { if (step() != null) step().setSplit((int) Math.round(v)); });
        // Formations: one menu item per shape
        for (Formation shape : Formation.values()) {
            MenuItem item = new MenuItem(formationName(shape));
            item.setOnAction(e -> { if (selectedEnemy != null) selectedEnemy.setFormation(shape); });
            formationButton.getItems().add(item);
        }
        setUpBulletPictures();
        // How each enemy's picture points as it flies
        for (Pointing pointing : Pointing.values()) {
            MenuItem item = new MenuItem(pointingName(pointing));
            item.setOnAction(e -> { if (selectedEnemy != null) { selectedEnemy.setPointing(pointing); refreshPanel(); } });
            pointingButton.getItems().add(item);
        }
        // Ready-made patterns: picking one replaces the selected pattern's shot settings
        for (String[] preset : QuickWaves.QUICK_PATTERNS) {
            MenuItem item = new MenuItem(preset[0]);
            item.setOnAction(e -> {
                if (phase() != null) {
                    phase().applyPattern(preset[1]);
                    selectedStep = 0;
                    showAttackMessage("This pattern is now: " + preset[0] + ". Change anything you like.", false);
                }
            });
            quickPatternMenu.getItems().add(item);
        }
        // "+ Add an attack at this point": blank, or any ready-made pattern
        MenuItem blank = new MenuItem("Blank (set it up yourself)");
        blank.setOnAction(e -> addPointAttack(null));
        addPointAttackMenu.getItems().add(blank);
        for (String[] preset : QuickWaves.QUICK_PATTERNS) {
            MenuItem item = new MenuItem(preset[0]);
            item.setOnAction(e -> addPointAttack(preset[1]));
            addPointAttackMenu.getItems().add(item);
        }
        // Quick waves: one menu item per ready-made group in the mechanics
        for (int i = 0; i < QuickWaves.QUICK_WAVES.length; i++) {
            int index = i;
            MenuItem item = new MenuItem(QuickWaves.QUICK_WAVES[i][0]);
            item.setOnAction(e -> onAddQuickWave(index));
            quickWaveMenu.getItems().add(item);
        }
        setUpNumberBox(directionSpinner, 0, 359, 5, 0,
                v -> { if (phase() != null) phase().setDirection(v); });
        setUpNumberBox(sweepSpinner, -GameSettings.MAX_SWEEP, GameSettings.MAX_SWEEP, 5, 0,
                v -> { if (phase() != null) phase().setSweep(v); });
        setUpNumberBox(swingSpinner, 0, 360, 5, 0,
                v -> { if (phase() != null) phase().setSwing(v); });
        setUpNumberBox(beamSpinner, 0.1, GameSettings.MAX_BEAM_TIME, 0.1, 1,
                v -> { if (phase() != null) phase().setBeamTime(v); });
        setUpNumberBox(wallWidthSpinner, 0, GameSettings.MAX_WALL_WIDTH, 10, 0,
                v -> { if (phase() != null) phase().setWallWidth(v); });
        // The time, and a boss's attack settings, belong to the whole attack: they're kept on its first pattern
        setUpNumberBox(lastsSpinner, 0, GameSettings.MAX_PHASE_TIME, 0.5, 1,
                v -> { if (lead() != null) lead().setDuration(v); });
        setUpNumberBox(cardHealthSpinner, 1, GameSettings.MAX_CARD_HEALTH, 10, 0,
                v -> { if (lead() != null) lead().setCardHealth((int) Math.round(v)); });
        setUpNumberBox(hopSpinner, GameSettings.MIN_HOP, GameSettings.MAX_HOP, 0.5, 1,
                v -> { if (lead() != null) lead().setHop(v); });
        setUpNumberBox(routeStopSpinner, 0, GameSettings.MAX_STOP_TIME, 0.5, 1,
                v -> { if (lead() != null) lead().setMoveStop(routePoint, v); });
        setUpNumberBox(routeSpeedSpinner, GameSettings.MIN_ENEMY_SPEED, GameSettings.MAX_ENEMY_SPEED, 10, 0,
                v -> { if (lead() != null) lead().setMoveSpeed(v); });
        setUpNumberBox(pointShotsSpinner, 0, GameSettings.MAX_VOLLEYS, 1, 0,
                v -> { if (phase() != null) phase().setVolleys((int) Math.round(v)); });
        setUpNumberBox(delaySpinner, 0, GameSettings.MAX_PHASE_TIME, 0.5, 1,
                v -> { if (phase() != null) phase().setDelay(v); });
        // The spell card's name is kept as it's typed
        cardNameField.textProperty().addListener((obs, old, text) -> {
            if (!refreshingPanel && lead() != null) lead().setCardName(text);
        });
        setUpNumberBox(accelSpinner, -GameSettings.MAX_BULLET_ACCEL, GameSettings.MAX_BULLET_ACCEL, 10, 0,
                v -> { if (phase() != null) phase().setAccel(v); });
        setUpNumberBox(curveSpinner, -GameSettings.MAX_BULLET_CURVE, GameSettings.MAX_BULLET_CURVE, 5, 0,
                v -> { if (phase() != null) phase().setCurve(v); });
        setUpNumberBox(waveSpinner, 0, GameSettings.MAX_WAVE_SIZE, 2, 0,
                v -> { if (phase() != null) phase().setWave(v); });
        setUpNumberBox(waveRateSpinner, 0.1, GameSettings.MAX_WAVE_RATE, 0.1, 1,
                v -> { if (phase() != null) phase().setWaveRate(v); });
        setUpNumberBox(stepTimeSpinner, 0, GameSettings.MAX_STEP_TIME, 0.1, 2,
                v -> { if (step() != null) step().setTime(v); });
        setUpNumberBox(stepSpeedSpinner, 0, GameSettings.MAX_BULLET_SPEED, 10, 0,
                v -> { if (step() != null) step().setSpeed(v); });
        setUpNumberBox(stepAccelSpinner, -GameSettings.MAX_BULLET_ACCEL, GameSettings.MAX_BULLET_ACCEL, 10, 0,
                v -> { if (step() != null) step().setAccel(v); });
        setUpNumberBox(stepCurveSpinner, -GameSettings.MAX_BULLET_CURVE, GameSettings.MAX_BULLET_CURVE, 5, 0,
                v -> { if (step() != null) step().setCurve(v); });
        setUpNumberBox(stepTurnSpinner, -180, 180, 5, 0,
                v -> { if (step() != null) step().setTurn(v); });
        setUpNumberBox(stopSpinner, 0, GameSettings.MAX_STOP_TIME, 0.5, 1,
                v -> { if (selectedEnemy != null) selectedEnemy.setStopTime(selectedPoint, v); });

        showMenu();
        loop.start();
    }

    private void attachTo(Scene scene) {
        // Filters (not handlers) so the Main Menu button can't swallow the arrow keys.
        // Movement needs to know which keys are held down, so both presses and releases are tracked.
        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (screen == Screen.SANDBOX && scene.getFocusOwner() == cardNameField) {
                // Typing a spell card name: the keys go to the box. Enter or Esc gives the keyboard back to the game.
                if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.ESCAPE) {
                    root.requestFocus();
                    e.consume();
                }
                return;
            }
            Spinner<Double> box = screen == Screen.SANDBOX ? numberBoxBeingTyped(scene) : null;
            if (box != null) {
                // Typing in a number box: number keys go to the box, not the ship. Enter keeps the value,
                // Esc puts back the old one; either way the keyboard goes back to the game.
                if (e.getCode() == KeyCode.ESCAPE) {
                    revertNumberBox(box);
                } else if (!isTypingKey(e)) {
                    warnIfNotKept(box);
                }
                if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.ESCAPE) {
                    root.requestFocus();
                    e.consume();
                    return;
                }
                if (isTypingKey(e)) {
                    return;
                }
                // Any other key (R, P, Space...) keeps the typed value first, then does its usual job,
                // so typing a number and pressing R restarts with the new number.
                root.requestFocus();
            }
            heldKeys.add(e.getCode());
            if (screen == Screen.MENU) {
                if (!(e.getCode() == KeyCode.SPACE && waitForSpaceRelease)) {
                    onMenuKey(e.getCode());
                }
                e.consume();
                return;
            }
            if (screen == Screen.MODE_SELECT) {
                if (!(e.getCode() == KeyCode.SPACE && waitForSpaceRelease)) {
                    onModeSelectKey(e.getCode());
                }
                e.consume();
                return;
            }
            if (screen == Screen.SANDBOX) {
                onSandboxKey(e.getCode());
                e.consume();
                return;
            }
            if (screen == Screen.RUN) {
                onRunKey(e.getCode());
                e.consume();
                return;
            }
            if (screen == Screen.SCORES) {
                if (e.getCode() == KeyCode.LEFT || e.getCode() == KeyCode.RIGHT
                        || e.getCode() == KeyCode.A || e.getCode() == KeyCode.D) {
                    showingDefenseBoard = !showingDefenseBoard; // the other mode's board
                    scoreboardHighlight = -1;
                } else if (!(e.getCode() == KeyCode.SPACE && waitForSpaceRelease)
                        && (e.getCode() == KeyCode.SPACE || e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.ESCAPE)) {
                    waitForSpaceRelease = e.getCode() == KeyCode.SPACE;
                    showMenu();
                }
                e.consume();
                return;
            }
            if (screen == Screen.INTRO) {
                if (e.getCode() == KeyCode.SPACE && !waitForSpaceRelease) {
                    waitForSpaceRelease = true;
                    introTimeLeft = Math.min(introTimeLeft, FIZZLE_TIME); // go straight to the fizzle out
                } else if (e.getCode() == KeyCode.ESCAPE) {
                    showMenu();
                }
                e.consume();
                return;
            }
            if (screen == Screen.DEFENSE_NAME) {
                onNameKey(e.getCode());
                e.consume();
                return;
            }
            if (e.getCode() == KeyCode.ENTER && game.isGameOver() && !defenseNameOffered) {
                afterDefenseGameOver(); // don't wait
            }
            if (e.getCode() == KeyCode.ESCAPE) {
                showMenu();
            }
            if (horizontalInput() != 0 || e.getCode() == KeyCode.SPACE || e.getCode() == KeyCode.ENTER
                    || e.getCode() == KeyCode.ESCAPE) e.consume();
        });
        // The panel buttons don't take the focus, so a click on them would leave a typed number unsaved.
        // Any click outside the box being typed in keeps the typed value before the click does its job.
        scene.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
            if (scene.getFocusOwner() == cardNameField && !isInside(e.getTarget(), cardNameField)) {
                root.requestFocus(); // done typing the name
            }
            Spinner<Double> box = screen == Screen.SANDBOX ? numberBoxBeingTyped(scene) : null;
            if (box != null && !isInside(e.getTarget(), box)) {
                warnIfNotKept(box);
                root.requestFocus();
                if (e.getTarget() == canvas) {
                    // This click only finishes the typing. Without this it would also place a new enemy
                    // (or pick another one), and the panel would jump to that enemy's values.
                    e.consume();
                }
            }
        });
        scene.addEventFilter(KeyEvent.KEY_RELEASED, e -> {
            heldKeys.remove(e.getCode());
            if (e.getCode() == KeyCode.SPACE || e.getCode() == KeyCode.Z) {
                waitForSpaceRelease = false;
            }
        });
        // Stop the loop when the player goes back to the menu.
        scene.windowProperty().addListener((obs, oldWin, win) -> {
            if (win == null) {
                loop.stop();
                audio.stopAll();
            }
        });
    }

    /** -1 for left, 1 for right, 0 when both or neither are held. */
    private int horizontalInput() {
        int dx = 0;
        if (heldKeys.contains(KeyCode.LEFT) || heldKeys.contains(KeyCode.A)) dx -= 1;
        if (heldKeys.contains(KeyCode.RIGHT) || heldKeys.contains(KeyCode.D)) dx += 1;
        return dx;
    }

    /**
     * Sandbox keys: 1/2/3 pick the alien type to place, P switches between place and path mode, and for
     * the selected enemy L toggles the loop, -/+ change speed, [/] change how many fly the path and ,/.
     * change when they spawn. R starts the level over, Esc leaves.
     */
    private void onSandboxKey(KeyCode code) {
        switch (code) {
            case DIGIT1, NUMPAD1 -> placingType = Alien.Type.SQUID;
            case DIGIT2, NUMPAD2 -> placingType = Alien.Type.CRAB;
            case DIGIT3, NUMPAD3 -> placingType = Alien.Type.OCTOPUS;
            case P -> pathMode = !pathMode;
            case ENTER -> paused = !paused;
            case T -> {
                if (phase() != null) phase().nextPattern();
            }
            case L -> {
                if (selectedEnemy != null) selectedEnemy.toggleLoop();
            }
            case MINUS, SUBTRACT -> {
                if (selectedEnemy != null) selectedEnemy.changeSpeed(-SPEED_STEP);
            }
            case EQUALS, PLUS, ADD -> {
                if (selectedEnemy != null) selectedEnemy.changeSpeed(SPEED_STEP);
            }
            case OPEN_BRACKET -> {
                if (selectedEnemy != null) selectedEnemy.changeCount(-1);
            }
            case CLOSE_BRACKET -> {
                if (selectedEnemy != null) selectedEnemy.changeCount(1);
            }
            case COMMA -> {
                if (selectedEnemy != null) selectedEnemy.changeSpawnTime(-SPAWN_TIME_STEP);
            }
            case PERIOD -> {
                if (selectedEnemy != null) selectedEnemy.changeSpawnTime(SPAWN_TIME_STEP);
            }
            case R -> sandbox.resetEnemies();
            case X -> bombQueued = !paused;
            // Testing: M steps to the next power stage (each row of POWER_LEVELS), then back to 0 after the last
            case M -> {
                double next = 0;
                for (double[] level : GameSettings.POWER_LEVELS) {
                    if (level[0] > sandbox.getPower()) {
                        next = level[0];
                        break;
                    }
                }
                sandbox.setPower(next);
            }
            case ESCAPE -> {
                if (pickingFollow || pickingUntil || pickingFromSpot) {
                    pickingFollow = false; // Esc only cancels picking a group or spot
                    pickingUntil = false;
                    pickingFromSpot = false;
                } else {
                    showMenu();
                }
            }
            default -> { }
        }
    }

    /**
     * Place mode: a left click places an enemy (or selects one that's already there), a right click
     * removes the nearest one.
     * Path mode: a left click on an enemy selects it, a left click anywhere else adds a waypoint to the
     * selected enemy's path (holding the button and dragging keeps adding them, see onSandboxDrag), and
     * a right click takes back the last click or drag.
     */
    private void onSandboxMouse(MouseEvent e) {
        if (screen != Screen.SANDBOX) {
            return;
        }
        root.requestFocus();
        double x = e.getX();
        double y = e.getY();
        if (drawingRoute && lead() != null && selectedEnemy.isBoss() && lead().getMove() == BossMove.PATH) {
            onRouteClick(e);
            return;
        }
        // A gold point of the boss attack's path: pick it, to see and add its attacks
        if (!pathMode && e.getButton() == MouseButton.PRIMARY && selectedEnemy != null && selectedEnemy.isBoss()
                && lead() != null && lead().getMove() == BossMove.PATH) {
            int near = lead().findMovePointNear(x, y, POINT_PICK_RADIUS + 2);
            if (near >= 0) {
                routePoint = near;
                return;
            }
        }
        if (pickingFromSpot) {
            // This click picks the spot the selected pattern fires from
            pickingFromSpot = false;
            if (e.getButton() == MouseButton.PRIMARY && phase() != null) {
                addSpot(x, y);
            }
            return;
        }
        // A cyan cross (a pattern's fire spot): click to edit that pattern and drag to move it; right-click removes it
        int spot = !pathMode && selectedEnemy != null ? fireSpotNear(x, y) : -1;
        if (spot >= 0) {
            ShotPhase owner = selectedEnemy.getPhases().get(spot);
            if (e.getButton() == MouseButton.SECONDARY) {
                removeSpot(spot);
                return;
            }
            if (e.getButton() == MouseButton.PRIMARY) {
                selectedPhase = spot;
                selectedStep = 0;
                draggingSpot = owner;
                for (javafx.scene.control.Tab tab : selectedTabs.getTabs()) {
                    if (tab.getText().equals("Bullets")) {
                        selectedTabs.getSelectionModel().select(tab);
                    }
                }
                return;
            }
        }
        if (pickingUntil) {
            // This click picks the group the selected one keeps coming until
            pickingUntil = false;
            EnemyDesign other = null;
            for (EnemyDesign near : sandbox.findEnemiesNear(x, y, editWave)) {
                if (near != selectedEnemy) {
                    other = near;
                    break;
                }
            }
            if (e.getButton() == MouseButton.PRIMARY && other != null && selectedEnemy != null) {
                if (selectedEnemy.canKeepComingUntil(other)) {
                    selectedEnemy.setUntil(other);
                    followProblem = "";
                } else {
                    followProblem = "That group waits for this one, so it can't be the one to keep coming until.";
                }
            }
            return;
        }
        if (pickingFollow) {
            // This click picks the group the selected one waits for
            pickingFollow = false;
            // Groups stacked on the same spot (like a duplicate) can't wait for themselves, so skip the selected one
            EnemyDesign leader = null;
            for (EnemyDesign near : sandbox.findEnemiesNear(x, y, editWave)) {
                if (near != selectedEnemy) {
                    leader = near;
                    break;
                }
            }
            if (e.getButton() == MouseButton.PRIMARY && leader != null && selectedEnemy != null) {
                if (selectedEnemy.canFollow(leader)) {
                    selectedEnemy.setFollows(leader);
                    followProblem = "";
                } else {
                    followProblem = leader == selectedEnemy ? "A group can't wait for itself."
                            : "That group already waits for this one.";
                }
            }
            return;
        }
        if (!pathMode) {
            if (e.getButton() == MouseButton.PRIMARY) {
                // A dot on the selected enemy's path: select that point, to give it a stop
                int point = selectedEnemy == null ? -1 : selectedEnemy.findWaypointNear(x, y, POINT_PICK_RADIUS);
                if (point > 0) {
                    selectedPoint = point;
                    return;
                }
                // Pressing on the selected group keeps it, so it can be dragged; a click without a drag
                // then moves on to the next group stacked there (see the mouse release)
                boolean onSelected = sandbox.findEnemiesNear(x, y, editWave).contains(selectedEnemy);
                EnemyDesign clicked = onSelected ? selectedEnemy : groupAt(x, y);
                pressedOnSelected = onSelected;
                // Holding the mouse on a group and dragging moves it, path and all
                draggingGroup = clicked != null;
                groupMoved = false;
                dragFromX = x;
                dragFromY = y;
                selectedEnemy = clicked != null ? clicked : sandbox.placeEnemy(placingType, x, y, editWave);
                pointOwner = selectedEnemy;
                selectedPoint = 0;
            } else if (e.getButton() == MouseButton.SECONDARY) {
                // Of groups stacked here, the selected one goes first
                List<EnemyDesign> near = sandbox.findEnemiesNear(x, y, editWave);
                if (!near.isEmpty()) {
                    EnemyDesign removed = near.contains(selectedEnemy) ? selectedEnemy : near.get(0);
                    sandbox.removeEnemy(removed);
                    if (removed == selectedEnemy) {
                        selectedEnemy = null;
                    }
                }
            }
            return;
        }
        if (e.getButton() == MouseButton.PRIMARY) {
            EnemyDesign clicked = groupAt(x, y);
            if (clicked != null) {
                selectedEnemy = clicked;
            } else if (selectedEnemy != null) {
                selectedEnemy.startStroke();
                selectedEnemy.addWaypoint(x, y);
                drawingPath = true;
            }
        } else if (e.getButton() == MouseButton.SECONDARY && selectedEnemy != null) {
            selectedEnemy.removeLastStroke();
        }
    }

    /**
     * The group a click at (x, y) selects, or null if there's none there. When several groups sit on
     * the same spot, each click picks the next one, so all of them can be reached.
     */
    private EnemyDesign groupAt(double x, double y) {
        List<EnemyDesign> near = sandbox.findEnemiesNear(x, y, editWave);
        if (near.isEmpty()) {
            return null;
        }
        int current = near.indexOf(selectedEnemy);
        return near.get((current + 1) % near.size()); // not selected yet (-1) gives the first
    }

    // ------------------------------------------------------------------ sandbox editor panel

    @FXML
    private void onPlayPause() {
        paused = !paused;
    }

    @FXML
    private void onPrevWave() {
        showWave(editWave - 1);
    }

    @FXML
    private void onNextWave() {
        showWave(editWave + 1);
    }

    @FXML
    private void onNewWave() {
        showWave(sandbox.addWave());
    }

    /** Switches to editing another wave (if it exists), clearing the selection. */
    private void showWave(int wave) {
        if (wave >= 0 && wave < sandbox.getWaves().size()) {
            editWave = wave;
            selectedEnemy = null;
        }
    }

    @FXML
    private void onAfterCleared() {
        sandbox.getWaves().get(editWave).setAfterCleared(true);
    }

    @FXML
    private void onAfterStarted() {
        sandbox.getWaves().get(editWave).setAfterCleared(false);
    }

    /** Clearing this wave drops a bomb from the top of the screen, or not. */
    @FXML
    private void onWaveBombToggled() {
        sandbox.getWaves().get(editWave).setDropsBomb(waveBombCheck.isSelected());
    }

    /** Starts the run from the wave being edited and plays it. */
    @FXML
    private void onPlayFromWave() {
        sandbox.playFromWave(editWave);
        paused = false;
    }

    @FXML
    private void onPlaceTool() {
        pathMode = false;
    }

    @FXML
    private void onPathTool() {
        pathMode = true;
    }

    @FXML
    private void onPickSquid() {
        placingType = Alien.Type.SQUID;
    }

    @FXML
    private void onPickCrab() {
        placingType = Alien.Type.CRAB;
    }

    @FXML
    private void onPickOctopus() {
        placingType = Alien.Type.OCTOPUS;
    }

    /** A pattern button: its userData in the fxml names the pattern. */
    @FXML
    private void onPickPattern(ActionEvent e) {
        if (selectedEnemy != null) {
            String name = (String) ((ToggleButton) e.getSource()).getUserData();
            phase().setPattern(Pattern.valueOf(name));
        }
    }

    /** An aim button: its userData in the fxml names the aim. */
    @FXML
    private void onPickAim(ActionEvent e) {
        if (selectedEnemy != null) {
            String name = (String) ((ToggleButton) e.getSource()).getUserData();
            phase().setAim(Aim.valueOf(name));
        }
    }

    /** The shot phase being edited, or null when no enemy is selected. */
    private ShotPhase phase() {
        if (selectedEnemy == null) {
            return null;
        }
        List<ShotPhase> phases = selectedEnemy.getPhases();
        selectedPhase = Math.max(0, Math.min(selectedPhase, phases.size() - 1));
        return phases.get(selectedPhase);
    }

    /** The bullet step being edited, or null when the phase has none. */
    private BulletStep step() {
        ShotPhase phase = phase();
        if (phase == null || phase.getSteps().isEmpty()) {
            return null;
        }
        selectedStep = Math.max(0, Math.min(selectedStep, phase.getSteps().size() - 1));
        return phase.getSteps().get(selectedStep);
    }

    @FXML
    private void onPickFollow() {
        if (selectedEnemy != null) {
            pickingFollow = true;
            followProblem = "";
        }
    }

    /**
     * The index of the selected enemy's pattern whose fire spot is near (x, y), or -1. The pattern
     * being edited wins when spots overlap.
     */
    private int fireSpotNear(double x, double y) {
        List<ShotPhase> phases = selectedEnemy.getPhases();
        int best = -1;
        double bestDistance = POINT_PICK_RADIUS + 4;
        for (int i = 0; i < phases.size(); i++) {
            ShotPhase p = phases.get(i);
            if (p.hasFromSpot()) {
                double d = Math.hypot(p.getFromX() - x, p.getFromY() - y);
                if (d < bestDistance || (d <= POINT_PICK_RADIUS + 4 && i == selectedPhase)) {
                    best = i;
                    bestDistance = i == selectedPhase ? -1 : d;
                }
            }
        }
        return best;
    }

    /** Removes the spot being edited, with its bullets (see {@link #removeSpot}). */
    @FXML
    private void onFromEnemy() {
        pickingFromSpot = false;
        if (phase() != null && phase().hasFromSpot()) {
            removeSpot(selectedPhase);
        }
    }

    /**
     * The next click on the map adds a spot there: a new pattern of this attack that fires its own
     * bullets from that spot, leaving the enemy's own patterns as they are. Pressing it again cancels.
     */
    @FXML
    private void onFromSpot() {
        if (phase() != null) {
            pickingFromSpot = !pickingFromSpot;
            pickingFollow = false;
            pickingUntil = false;
        }
    }

    /** Adds a spot at (x, y) to the attack being edited, as a new pattern after its others, and picks it. */
    private void addSpot(double x, double y) {
        if (selectedEnemy == null || selectedEnemy.getPhases().size() >= GameSettings.MAX_PHASES) {
            showAttackMessage("This enemy can't have more patterns.", true);
            return;
        }
        int last = selectedEnemy.attackEnd(selectedEnemy.attackStart(selectedPhase)) - 1;
        ShotPhase spot = selectedEnemy.addLayer(last);
        spot.setPattern(Pattern.RING);
        spot.setFromSpot(x, y);
        selectedPhase = last + 1;
        selectedStep = 0;
    }

    /**
     * Removes a spot: its pattern goes with it, unless it's the attack's only pattern, which then fires
     * from the enemy again.
     */
    private void removeSpot(int index) {
        ShotPhase owner = selectedEnemy.getPhases().get(index);
        int start = selectedEnemy.attackStart(index);
        if (selectedEnemy.attackEnd(start) - start > 1) {
            selectedEnemy.removePhase(owner);
            selectedPhase = Math.max(start, Math.min(index, selectedEnemy.attackEnd(start) - 1));
            showAttackMessage("Removed that spot and its bullets.", false);
        } else {
            owner.clearFromSpot();
            selectedPhase = index;
            showAttackMessage("Removed the spot; this pattern fires from the enemy again.", false);
        }
        selectedStep = 0;
    }

    @FXML
    private void onPickUntil() {
        if (selectedEnemy != null) {
            pickingUntil = true;
            pickingFollow = false;
            followProblem = "";
        }
    }

    @FXML
    private void onClearUntil() {
        if (selectedEnemy != null) {
            selectedEnemy.setUntil(null);
        }
        pickingUntil = false;
    }

    @FXML
    private void onRepeatOnTimer() {
        if (selectedEnemy != null) selectedEnemy.setRepeatAfterGone(false);
    }

    @FXML
    private void onRepeatAfterGone() {
        if (selectedEnemy != null) selectedEnemy.setRepeatAfterGone(true);
    }

    @FXML
    private void onFollowCleared() {
        if (selectedEnemy != null) selectedEnemy.setFollowsSpawn(false);
    }

    @FXML
    private void onFollowSpawned() {
        if (selectedEnemy != null) selectedEnemy.setFollowsSpawn(true);
    }

    @FXML
    private void onClearFollow() {
        if (selectedEnemy != null) {
            selectedEnemy.setFollows(null);
        }
        pickingFollow = false;
        followProblem = "";
    }

    /** The previous pattern of the same attack (the patterns of one attack all fire together). */
    @FXML
    private void onPrevPhase() {
        if (phase() != null && selectedPhase > selectedEnemy.attackStart(selectedPhase)) {
            selectedPhase--;
            selectedStep = 0;
        }
    }

    /** The next pattern of the same attack. */
    @FXML
    private void onNextPhase() {
        if (phase() != null && selectedPhase + 1 < selectedEnemy.attackEnd(selectedEnemy.attackStart(selectedPhase))) {
            selectedPhase++;
            selectedStep = 0;
        }
    }

    /** The first pattern of the attack before this one. */
    @FXML
    private void onPrevAttack() {
        if (phase() != null) {
            int start = selectedEnemy.attackStart(selectedPhase);
            if (start > 0) {
                selectedPhase = selectedEnemy.attackStart(start - 1);
                selectedStep = 0;
            }
        }
    }

    /** The first pattern of the attack after this one. */
    @FXML
    private void onNextAttack() {
        if (phase() != null) {
            int end = selectedEnemy.attackEnd(selectedEnemy.attackStart(selectedPhase));
            if (end < selectedEnemy.getPhases().size()) {
                selectedPhase = end;
                selectedStep = 0;
            }
        }
    }

    /** Deletes the whole attack being edited, all its patterns (the last attack left can't go). */
    @FXML
    private void onRemoveAttack() {
        if (phase() == null) {
            return;
        }
        List<ShotPhase> phases = selectedEnemy.getPhases();
        int start = selectedEnemy.attackStart(selectedPhase);
        int end = selectedEnemy.attackEnd(start);
        if (end - start >= phases.size()) {
            showAttackMessage("This is the only one, so it can't be deleted. Change it instead.", true);
            return;
        }
        for (int i = end - 1; i > start; i--) {
            selectedEnemy.removePhase(phases.get(i));
        }
        selectedEnemy.removePhase(phases.get(start));
        selectedPhase = Math.max(0, Math.min(start, phases.size() - 1));
        selectedPhase = selectedEnemy.attackStart(selectedPhase);
        selectedStep = 0;
        showAttackMessage("", false);
    }

    /** Adds a phase after the last one and switches to it. The phase before it gets 3 s if it was "for good". */
    @FXML
    private void onAddPhase() {
        if (selectedEnemy == null || selectedEnemy.getPhases().size() >= GameSettings.MAX_PHASES) {
            return;
        }
        List<ShotPhase> phases = selectedEnemy.getPhases();
        ShotPhase last = phases.get(phases.size() - 1);
        if (last.getDuration() == 0) {
            last.setDuration(selectedEnemy.isBoss() ? GameSettings.CARD_TIME : 3);
        }
        ShotPhase added = selectedEnemy.addPhase();
        if (selectedEnemy.isBoss()) {
            added.setDuration(GameSettings.CARD_TIME);
        }
        selectedPhase = phases.size() - 1;
        selectedStep = 0;
    }

    @FXML
    private void onRemovePhase() {
        if (phase() != null) {
            selectedEnemy.removePhase(phase());
            selectedStep = 0;
        }
    }

    @FXML
    private void onPrevStep() {
        selectedStep--;
    }

    @FXML
    private void onNextStep() {
        selectedStep++;
    }

    @FXML
    private void onAddStep() {
        if (phase() != null) {
            phase().addStep();
            selectedStep = phase().getSteps().size() - 1;
        }
    }

    @FXML
    private void onRemoveStep() {
        if (step() != null) {
            phase().removeStep(step());
        }
    }

    @FXML
    private void onNextShape() {
        if (phase() != null) phase().nextShape();
    }

    /**
     * The bullet picture menu: "Drawn bullet" first, then one submenu per group (orbs, rice, stars...) with a
     * small picture of each bullet next to its color. The preview next to it shows the chosen bullet flying,
     * with its hitbox outlined.
     */
    private void setUpBulletPictures() {
        MenuItem drawn = new MenuItem("Drawn bullet (uses Color and Shape)");
        drawn.setOnAction(e -> { if (phase() != null) { phase().setPicture(null); refreshPanel(); } });
        bulletPictureButton.getItems().add(drawn);
        javafx.scene.control.Menu groupMenu = null;
        for (BulletPicture picture : BulletPicture.BULLET_PICTURES) {
            if (groupMenu == null || !groupMenu.getText().equals(picture.group)) {
                groupMenu = new javafx.scene.control.Menu(picture.group);
                groupMenu.setGraphic(bulletIcon(picture));
                bulletPictureButton.getItems().add(groupMenu);
            }
            MenuItem item = new MenuItem(bulletColorName(picture), bulletIcon(picture));
            item.setOnAction(e -> { if (phase() != null) { phase().setPicture(picture); refreshPanel(); } });
            groupMenu.getItems().add(item);
        }
        AnimationTimer previewLoop = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (bulletPreview.isVisible() && bulletPreview.getScene() != null) {
                    drawBulletPreview(now / 1_000_000_000.0);
                }
            }
        };
        previewLoop.start();
    }

    /** A bullet picture's color, from the end of its name ("rice_red" is "Red"). */
    private static String bulletColorName(BulletPicture picture) {
        String color = picture.name.substring(picture.name.lastIndexOf('_') + 1);
        return Character.toUpperCase(color.charAt(0)) + color.substring(1);
    }

    /** A small picture of one bullet for the menu, up to 2x its size but no bigger than 28 px, on a dark square so white bullets show. */
    private javafx.scene.Node bulletIcon(BulletPicture picture) {
        javafx.scene.image.ImageView icon = new javafx.scene.image.ImageView(BULLET_SHEET);
        icon.setViewport(new javafx.geometry.Rectangle2D(picture.x, picture.y, picture.width, picture.height));
        double zoom = Math.min(2, 28.0 / Math.max(picture.width, picture.height));
        icon.setFitWidth(picture.width * zoom);
        icon.setFitHeight(picture.height * zoom);
        icon.setSmooth(false);
        javafx.scene.layout.StackPane square = new javafx.scene.layout.StackPane(icon);
        square.setMinSize(32, 32);
        square.setStyle("-fx-background-color: #10101a;");
        return square;
    }

    /**
     * The bullet preview: the chosen picture flying in a slow circle, zoomed in and turned the way it flies,
     * with its hitbox outlined in red. Only the hitbox can hit the ship.
     */
    private void drawBulletPreview(double seconds) {
        GraphicsContext g = bulletPreview.getGraphicsContext2D();
        double w = bulletPreview.getWidth();
        double h = bulletPreview.getHeight();
        g.setFill(Color.web("#0b0b14"));
        g.fillRect(0, 0, w, h);
        g.setStroke(Color.web("#333344"));
        g.strokeRect(0.5, 0.5, w - 1, h - 1);
        BulletPicture picture = phase() == null ? null : phase().getPicture();
        if (picture == null || BULLET_SHEET == null) {
            g.setFill(Color.GRAY);
            g.setFont(Font.font("Monospaced", 10));
            g.setTextAlign(TextAlignment.CENTER);
            g.fillText("drawn bullet", w / 2, h / 2 + 3);
            g.setTextAlign(TextAlignment.LEFT);
            return;
        }
        // The picture at the pattern's Size, then zoomed in to fill the box
        double size = picture.scaleFor(phase().getBulletSize()) * phase().getPictureSize();
        double zoom = Math.min(4, (h - 16) / (Math.max(picture.width, picture.height) * size));
        double turn = seconds * 1.2;
        double x = w / 2 + Math.cos(turn) * (w / 2 - 20);
        double y = h / 2 + Math.sin(turn) * (h / 2 - 20) * 0.4;
        double heading = Math.toDegrees(Math.atan2(Math.cos(turn) * 0.4, -Math.sin(turn))) + 90;
        g.save();
        g.translate(x, y);
        g.rotate(heading);
        g.setImageSmoothing(false);
        double pw = picture.width * size * zoom;
        double ph = picture.height * size * zoom;
        g.drawImage(BULLET_SHEET, picture.x, picture.y, picture.width, picture.height, -pw / 2, -ph / 2, pw, ph);
        g.restore();
        double r = phase().getBulletSize() * zoom;
        g.setStroke(Color.RED);
        g.setLineWidth(1);
        g.strokeOval(x - r, y - r, r * 2, r * 2);
        g.setFill(Color.web("#ff8080"));
        g.setFont(Font.font("Monospaced", 9));
        g.fillText("hitbox", 3, h - 4);
    }

    @FXML
    private void onNextColor() {
        if (phase() != null) phase().nextColor();
    }

    @FXML
    private void onStepAimToggled() {
        if (step() != null) step().setAim(stepAimCheck.isSelected());
    }

    @FXML
    private void onLoopToggled() {
        if (selectedEnemy != null) selectedEnemy.setLoop(loopCheck.isSelected());
    }

    @FXML
    private void onFireStoppedToggled() {
        if (selectedEnemy != null) selectedEnemy.setFireOnlyWhenStopped(fireStoppedCheck.isSelected());
    }

    /** Makes the selected enemy a boss or a normal enemy. A new boss's attacks get a time limit if they had none. */
    @FXML
    private void onBossToggled() {
        if (selectedEnemy == null) {
            return;
        }
        selectedEnemy.setBoss(bossCheck.isSelected());
        showBossTab(selectedEnemy.isBoss());
        if (selectedEnemy.isBoss()) {
            selectedTabs.getSelectionModel().select(bossTab);
            for (ShotPhase attack : selectedEnemy.getPhases()) {
                if (attack.getDuration() == 0) {
                    attack.setDuration(GameSettings.CARD_TIME);
                }
            }
        }
    }

    @FXML
    private void onMoveStay() {
        if (lead() != null) lead().setMove(BossMove.STAY);
    }

    @FXML
    private void onMoveWander() {
        if (lead() != null) lead().setMove(BossMove.WANDER);
    }

    @FXML
    private void onMovePath() {
        if (lead() != null) {
            lead().setMove(BossMove.PATH);
            drawingRoute = lead().getMovePath().isEmpty(); // nothing drawn yet: start drawing straight away
        }
    }

    /** Turns drawing the attack's movement path on the map on or off. */
    @FXML
    private void onDrawRoute() {
        drawingRoute = !drawingRoute;
    }

    /** Flies the attack's path once and stays at the end. */
    @FXML
    private void onRouteOnce() {
        if (lead() != null) {
            lead().setMoveLoop(false);
            lead().setMoveBounce(false);
        }
    }

    /** Goes back to point 1 after the last point, round and round. */
    @FXML
    private void onRouteLoop() {
        if (lead() != null) {
            lead().setMoveLoop(true);
            lead().setMoveBounce(false);
        }
    }

    /** Flies the path back and forth: 1, 2, 3, 2, 1, 2... */
    @FXML
    private void onRouteBounce() {
        if (lead() != null) {
            lead().setMoveLoop(true);
            lead().setMoveBounce(true);
        }
    }

    /** Takes back the last point of the attack's movement path. */
    @FXML
    private void onUndoRoutePoint() {
        if (lead() != null && !lead().getMovePath().isEmpty()) {
            lead().getMovePath().remove(lead().getMovePath().size() - 1);
        }
    }

    @FXML
    private void onClearRoute() {
        if (lead() != null) {
            lead().getMovePath().clear();
            routePoint = 0;
        }
    }

    /**
     * A click while drawing a boss attack's path: on one of its points it picks that point (to give it
     * a stop), anywhere else it adds a point; a right click takes back the last point.
     */
    private void onRouteClick(MouseEvent e) {
        ShotPhase attack = lead();
        if (e.getButton() == MouseButton.SECONDARY) {
            onUndoRoutePoint();
            return;
        }
        // Shift-click always adds a point, even on top of another (to come back to the same spot)
        int near = e.isShiftDown() ? -1 : attack.findMovePointNear(e.getX(), e.getY(), POINT_PICK_RADIUS);
        double x = e.getX();
        double y = e.getY();
        List<double[]> points = attack.getMovePath();
        if (near < 0 && !points.isEmpty()) {
            // Close to level (or straight above/below) with the last point: line up with it exactly
            double[] last = points.get(points.size() - 1);
            if (Math.abs(y - last[1]) <= ROUTE_SNAP) y = last[1];
            if (Math.abs(x - last[0]) <= ROUTE_SNAP) x = last[0];
        }
        int added = near >= 0 ? near : attack.addMovePoint(x, y);
        if (added >= 0) {
            routePoint = added;
        }
    }

    /** Adds a pattern right after this one that fires at the same time, and switches to it. */
    @FXML
    private void onAddLayer() {
        if (selectedEnemy == null || selectedEnemy.getPhases().size() >= GameSettings.MAX_PHASES) {
            return;
        }
        selectedEnemy.addLayer(selectedPhase);
        selectedPhase++;
        selectedStep = 0;
    }

    /**
     * Adds a new pattern to the attack that fires only at the picked path point (twice each stop), set
     * up from a ready-made pattern (or left as it is when null), and switches to it. A point with no
     * stop gets one, since it only fires while the boss holds still there.
     */
    private void addPointAttack(String preset) {
        ShotPhase attack = lead();
        if (attack == null || attack.getMovePath().isEmpty()
                || selectedEnemy.getPhases().size() >= GameSettings.MAX_PHASES) {
            return;
        }
        int point = Math.min(routePoint, attack.getMovePath().size() - 1);
        int start = selectedEnemy.attackStart(selectedPhase);
        int last = selectedEnemy.attackEnd(start) - 1;
        // The first attack given to a point: the boss's own pattern (which fires everywhere) is switched
        // off, since with point attacks it's almost never wanted. It can be switched back on.
        boolean firstPointAttack = true;
        for (int i = start; i <= last; i++) {
            if (!selectedEnemy.getPhases().get(i).getAtPoints().isEmpty()) {
                firstPointAttack = false;
            }
        }
        String note = "";
        if (firstPointAttack && attack.getAtPoints().isEmpty() && attack.getPattern() != Pattern.NONE) {
            attack.setPattern(Pattern.NONE);
            note = " Pattern 1 (the boss's own bullets that fire everywhere) is switched off now.";
        }
        ShotPhase added = selectedEnemy.addLayer(last);
        if (preset != null) {
            added.applyPattern(preset);
        }
        added.toggleAtPoint(point + 1);
        // Quick-firing patterns (streams, rain) fire the whole stay; slower ones fire twice
        added.setVolleys(added.getFireInterval() < 0.3 ? 0 : 2);
        if (attack.getMovePath().get(point)[2] == 0) {
            attack.setMoveStop(point, 2);
        }
        selectedPhase = last + 1;
        selectedStep = 0;
        showAttackMessage("Added pattern " + (selectedPhase - selectedEnemy.attackStart(selectedPhase) + 1) + " at point " + (point + 1) + "." + note, false);
    }

    /** What the point's attack list was last built from, so it's only rebuilt when something changes. */
    private String pointListKey = "";

    /** The picked path point's attacks: one button per pattern that fires there, to jump to it. */
    private void refreshPointAttacks(EnemyDesign e, ShotPhase attack) {
        List<double[]> points = attack.getMovePath();
        if (points.isEmpty()) {
            pointAttacksTitle.setText("Draw the path first, then click a point to give it attacks.");
            addPointAttackMenu.setDisable(true);
            pointAttackList.getChildren().clear();
            pointListKey = "";
            return;
        }
        int point = Math.min(routePoint, points.size() - 1) + 1;
        addPointAttackMenu.setDisable(false);
        addPointAttackMenu.setText("+ Add an attack at point " + point);
        int start = e.attackStart(selectedPhase);
        StringBuilder key = new StringBuilder(point + ":" + selectedPhase);
        List<Integer> here = new java.util.ArrayList<>();
        for (int i = start; i < e.attackEnd(start); i++) {
            ShotPhase p = e.getPhases().get(i);
            if (p.getAtPoints().contains(point)) {
                here.add(i);
                key.append(",").append(i).append(p.getPattern()).append(p.getColor()).append(p.getVolleys());
            }
        }
        pointAttacksTitle.setText("POINT " + point + (here.isEmpty() ? ": no attacks yet" : " fires:"));
        // The picked attack's shot count, when it's one of this point's
        boolean pickedHere = here.contains(selectedPhase);
        pointShotsRow.setVisible(pickedHere);
        pointShotsRow.setManaged(pickedHere);
        if (pickedHere) {
            pointShotsLabel.setText("Pattern " + (selectedPhase - start + 1) + " shots each stay (0 = keeps firing)");
            showNumber(pointShotsSpinner, e.getPhases().get(selectedPhase).getVolleys());
        }
        if (key.toString().equals(pointListKey)) {
            return;
        }
        pointListKey = key.toString();
        pointAttackList.getChildren().clear();
        for (int i : here) {
            ShotPhase p = e.getPhases().get(i);
            String name = p.getPattern().name().charAt(0) + p.getPattern().name().substring(1).toLowerCase();
            String color = p.getColor().name().toLowerCase();
            Button go = new Button((i == selectedPhase ? "> " : "") + "Pattern " + (i - start + 1) + ": " + color + " " + name
                    + (p.getVolleys() > 0 ? ", " + p.getVolleys() + " shots" : ""));
            go.setFocusTraversable(false);
            go.setOnAction(ev -> {
                selectedPhase = i;
                selectedStep = 0;
            });
            showPicked(go, i == selectedPhase);
            pointAttackList.getChildren().add(go);
        }
    }

    /** How many path points the menu was last built for, so it's only rebuilt when that changes. */
    private int atPointMenuSize = -1;

    /**
     * The "Fires" menu: anywhere, or any mix of while moving and stopped at the attack's path points
     * (each one ticks on and off, so the left and right points can share a pattern).
     */
    private void refreshAtPointMenu(ShotPhase p, EnemyDesign e) {
        ShotPhase attack = e.getPhases().get(e.attackStart(selectedPhase));
        boolean onPath = attack.getMove() == BossMove.PATH;
        int points = onPath ? attack.getMovePath().size() : 0;
        if (points != atPointMenuSize) {
            atPointMenuSize = points;
            atPointButton.getItems().clear();
            MenuItem anywhere = new MenuItem("Fires anywhere");
            anywhere.setOnAction(ev -> { if (phase() != null) phase().clearAtPoints(); });
            atPointButton.getItems().add(anywhere);
            if (onPath) {
                atPointButton.getItems().add(atPointItem("While moving", -1));
                for (int i = 1; i <= points; i++) {
                    atPointButton.getItems().add(atPointItem("Stopped at point " + i, i));
                }
            }
        }
        java.util.SortedSet<Integer> at = p.getAtPoints();
        for (MenuItem item : atPointButton.getItems()) {
            if (item instanceof javafx.scene.control.CheckMenuItem check) {
                check.setSelected(at.contains((Integer) check.getUserData()));
            }
        }
        if (!onPath || at.isEmpty()) {
            atPointButton.setText("Fires anywhere");
        } else {
            List<String> places = new java.util.ArrayList<>();
            for (int point : at) {
                places.add(point < 0 ? "moving" : "point " + point);
            }
            atPointButton.setText("Fires at: " + String.join(", ", places));
        }
    }

    private MenuItem atPointItem(String text, int point) {
        javafx.scene.control.CheckMenuItem item = new javafx.scene.control.CheckMenuItem(text);
        item.setUserData(point);
        item.setOnAction(ev -> { if (phase() != null) phase().toggleAtPoint(point); });
        return item;
    }

    /** The first pattern of the attack being edited, which holds the attack's time and boss settings. */
    private ShotPhase lead() {
        if (phase() == null) {
            return null;
        }
        return selectedEnemy.getPhases().get(selectedEnemy.attackStart(selectedPhase));
    }

    /** Copies the attack being edited as a PHASE line, to paste into another enemy or keep in a text file. */
    @FXML
    private void onCopyAttack() {
        if (phase() == null) {
            return;
        }
        ClipboardContent content = new ClipboardContent();
        content.putString(LevelText.attackText(phase()));
        Clipboard.getSystemClipboard().setContent(content);
        showAttackMessage("Copied this attack. Select any enemy or boss and press Paste attack to add it there.", false);
    }

    /** Adds the attack on the clipboard after the selected enemy's last one and switches to it. */
    @FXML
    private void onPasteAttack() {
        if (selectedEnemy == null) {
            return;
        }
        try {
            LevelText.pasteAttack(selectedEnemy, Clipboard.getSystemClipboard().getString());
            selectedPhase = selectedEnemy.getPhases().size() - 1;
            selectedStep = 0;
            showAttackMessage("Pasted as " + (selectedEnemy.isBoss() ? "attack " : "phase ") + selectedEnemy.attackNumber(selectedPhase) + ".", false);
        } catch (IllegalArgumentException ex) {
            showAttackMessage("Couldn't paste: " + ex.getMessage() + ".", true);
        }
    }

    private void showAttackMessage(String message, boolean error) {
        attackMessage.setText(message);
        attackMessage.setTextFill(error ? Color.SALMON : Color.LIGHTGREEN);
    }

    private static String pointingName(Pointing pointing) {
        return switch (pointing) {
            case UPRIGHT -> "stays upright";
            case HEAD_FIRST -> "head first along its path";
            case FEET_FIRST -> "feet first along its path";
        };
    }

    @FXML
    private void onFaceMovementToggled() {
        if (selectedEnemy != null) selectedEnemy.setFacesMovement(faceMovementCheck.isSelected());
    }

    @FXML
    private void onUndoStroke() {
        if (selectedEnemy != null) selectedEnemy.removeLastStroke();
    }

    @FXML
    private void onClearPath() {
        if (selectedEnemy != null) selectedEnemy.clearPath();
    }

    @FXML
    private void onDeleteEnemy() {
        if (selectedEnemy != null) {
            sandbox.removeEnemy(selectedEnemy);
            selectedEnemy = null;
        }
    }

    /**
     * Makes the tab area as tall as the open tab's contents (plus the tab headers), so nothing is cut
     * off and the editor panel's scrollbar reaches all of it.
     */
    private void fitTabsToContent() {
        javafx.scene.control.Tab open = selectedTabs.getSelectionModel().getSelectedItem();
        if (open != null && open.getContent() instanceof javafx.scene.layout.Region content) {
            double width = selectedTabs.getWidth() > 0 ? selectedTabs.getWidth() : -1;
            double height = content.prefHeight(width) + 40;
            if (Math.abs(selectedTabs.getPrefHeight() - height) > 1) {
                selectedTabs.setPrefHeight(height);
            }
        }
    }

    /** The previous point of the selected enemy's path to give a stop (0 is its start). */
    @FXML
    private void onPrevStopPoint() {
        if (selectedEnemy != null) {
            selectedPoint = Math.max(0, selectedPoint - 1);
        }
    }

    /** The next point of the selected enemy's path to give a stop. */
    @FXML
    private void onNextStopPoint() {
        if (selectedEnemy != null) {
            selectedPoint = Math.min(selectedEnemy.getWaypoints().size(), selectedPoint + 1);
        }
    }

    /** Shows the Boss tab (second, after Enemy) only while a boss is selected. */
    private void showBossTab(boolean boss) {
        List<javafx.scene.control.Tab> tabs = selectedTabs.getTabs();
        if (boss && !tabs.contains(bossTab)) {
            tabs.add(1, bossTab);
        } else if (!boss && tabs.contains(bossTab)) {
            tabs.remove(bossTab);
        }
    }

    /** Shows or hides a setting, taking its space away too while it's hidden. */
    private static void show(javafx.scene.Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    /** A formation's name as shown in the menu, like "S curve" for S_CURVE. */
    private static String formationName(Formation shape) {
        String name = shape.name().replace('_', ' ');
        return name.length() <= 1 ? name : name.charAt(0) + name.substring(1).toLowerCase();
    }

    @FXML
    private void onDuplicateEnemy() {
        if (selectedEnemy != null) {
            selectedEnemy = sandbox.duplicateGroup(selectedEnemy);
        }
    }

    @FXML
    private void onMirrorEnemy() {
        if (selectedEnemy != null) {
            selectedEnemy = sandbox.mirrorGroup(selectedEnemy);
        }
    }

    /** Adds a ready-made group to the wave being edited and selects its first enemy. */
    private void onAddQuickWave(int index) {
        List<EnemyDesign> added = sandbox.addQuickWave(index, editWave);
        if (!added.isEmpty()) {
            selectedEnemy = added.get(0);
        }
    }

    @FXML
    private void onRestartLevel() {
        sandbox.resetEnemies();
    }

    @FXML
    private void onClearLevel() {
        sandbox.clearLayout();
        selectedEnemy = null;
        editWave = 0;
    }

    /** Copies the level as text, ready to paste into STAGES in SpaceInvadersMechanics. */
    @FXML
    private void onCopyLevel() {
        ClipboardContent content = new ClipboardContent();
        content.putString(sandbox.saveLevel());
        Clipboard.getSystemClipboard().setContent(content);
        showSaveMessage("Copied " + sandbox.getWaves().size() + " waves. Paste them between a stage's quotes in"
                + " STAGES (SpaceInvadersMechanics) to keep the level.", false);
    }

    /** Loads level text from the clipboard, e.g. a level copied earlier. */
    @FXML
    private void onPasteLevel() {
        String text = Clipboard.getSystemClipboard().getString();
        loadLevel(text == null ? "" : text, "the clipboard");
    }

    /** Adds the level on the clipboard after this level's waves, so separately made waves can be joined into one level. */
    @FXML
    private void onAddLevelAtEnd() {
        String text = Clipboard.getSystemClipboard().getString();
        try {
            sandbox.addLevelAtEnd(text == null ? "" : text);
            selectedEnemy = null;
            editWave = 0;
            paused = true;
            showSaveMessage("Added the copied waves at the end. The level now has " + sandbox.getWaves().size() + " waves ("
                    + sandbox.getLayout().size() + " enemy groups). Press Copy level to keep the whole thing.", false);
        } catch (IllegalArgumentException ex) {
            showSaveMessage("Couldn't add the copied level. " + ex.getMessage(), true);
        }
    }

    /** A Load Stage button: its userData in the fxml is the stage's index in STAGES. */
    @FXML
    private void onLoadStage(ActionEvent e) {
        int stage = Integer.parseInt((String) ((Button) e.getSource()).getUserData());
        loadLevel(Stages.STAGES[stage], "Stage " + (stage + 1));
    }

    private void loadLevel(String text, String from) {
        try {
            sandbox.loadLevel(text);
            selectedEnemy = null;
            editWave = 0;
            paused = true;
            if (sandbox.getLayout().isEmpty()) {
                showSaveMessage(from + " is empty. Design a level, press Copy level and paste it into"
                        + " STAGES (SpaceInvadersMechanics).", false);
            } else {
                showSaveMessage("Loaded " + sandbox.getWaves().size() + " waves (" + sandbox.getLayout().size()
                        + " enemy groups) from " + from + ". Press Play to try it.", false);
            }
        } catch (IllegalArgumentException ex) {
            showSaveMessage("Couldn't load " + from + ". " + ex.getMessage(), true);
        }
    }

    private void showSaveMessage(String message, boolean error) {
        saveMessage.setText(message);
        saveMessage.setTextFill(error ? Color.SALMON : Color.LIGHTGREEN);
    }

    /**
     * Copies the editor state into the panel: which tool and enemy type are picked, the hint for the
     * tool, and the selected enemy's settings. Runs every frame, so keyboard shortcuts show up too.
     */
    private void refreshPanel() {
        refreshingPanel = true;
        playButton.setText(paused ? "Play  (Enter)" : "Pause  (Enter)");
        showPicked(playButton, paused);
        refreshWaveSettings();
        showPicked(placeToolButton, !pathMode);
        showPicked(pathToolButton, pathMode);
        toolHint.setText(pathMode ? PATH_TOOL_HINT : PLACE_TOOL_HINT);
        enemyTypeTitle.setDisable(pathMode);
        enemyTypeButtons.setDisable(pathMode);
        showPicked(squidButton, placingType == Alien.Type.SQUID);
        showPicked(crabButton, placingType == Alien.Type.CRAB);
        showPicked(octopusButton, placingType == Alien.Type.OCTOPUS);

        EnemyDesign e = selectedEnemy;
        selectedTabs.setDisable(e == null);
        if (e == null) {
            showBossTab(false);
        }
        fitTabsToContent();
        if (e == null) {
            selectedTitle.setText("3. SELECTED ENEMY: none\n(click an enemy to change it)");
        } else {
            selectedTitle.setText("3. SELECTED ENEMY: " + e.getType() + " #" + sandbox.groupNumber(e) + "\n(" + e.getWaypoints().size()
                    + " path points, " + (e.entersFromEdge() ? "flies in from the edge)" : "appears on screen)"));
            showNumber(speedSpinner, e.getSpeed());
            showNumber(countSpinner, e.getCount());
            showNumber(healthSpinner, e.getHealth());
            showNumber(repeatsSpinner, e.getRepeats());
            showNumber(repeatGapSpinner, e.getRepeatGap());
            boolean keepsComing = e.getUntil() != null;
            repeatsSpinner.setDisable(keepsComing);
            repeatGapSpinner.setDisable(e.getRepeats() == 0 && !keepsComing);
            repeatGapLabel.setText(e.isRepeatAfterGone() ? "Then waits, s" : "Every, s (batch to batch)");
            showPicked(repeatTimerButton, !e.isRepeatAfterGone());
            showPicked(repeatGoneButton, e.isRepeatAfterGone());
            if (pickingUntil) {
                untilLabel.setText("Click the group it should keep coming until (Esc: cancel)");
            } else if (keepsComing) {
                untilLabel.setText("Keeps sending batches until group #" + sandbox.groupNumber(e.getUntil()) + " ("
                        + e.getUntil().getType() + ") is gone. Repeats doesn't count then.");
            } else {
                untilLabel.setText("Sends its repeats, then stops. When gone: the next batch waits until this one is shot down or has flown off.");
            }
            showNumber(spacingSpinner, e.getSpacing());
            formationButton.setText("Formation: " + formationName(e.getFormation()));
            showNumber(spawnSpinner, e.getSpawnTime());
            loopCheck.setSelected(e.isLoop());
            if (pointOwner != e) {
                drawingRoute = false;
                routePoint = 0;
                pointOwner = e;
                selectedPoint = 0;
                selectedPhase = 0;
                selectedStep = 0;
            }
            selectedPoint = Math.min(selectedPoint, e.getWaypoints().size()); // in case points were undone
            stopPointName.setText(selectedPoint == 0 ? "start" : "point " + selectedPoint);
            stopLabel.setText("For how long, s");
            stopHint.setText(e.getWaypoints().isEmpty() ? "Draw a path first (Path tool), then pick a point here."
                    : "Use < > to pick where it holds still (yellow ring on the map). 0 = doesn't stop.");
            showNumber(stopSpinner, e.getStopTime(selectedPoint));
            fireStoppedCheck.setSelected(e.isFireOnlyWhenStopped());
            faceMovementCheck.setSelected(e.isFacesMovement());
            faceMovementCheck.setDisable(e.getFormation() == Formation.LINE || e.isBoss());
            pointingButton.setText("Picture: " + pointingName(e.getPointing()));
            pointingButton.setDisable(e.isBoss());
            // A boss is one enemy sent once, with health per attack, so the group settings are hidden for it
            boolean boss = e.isBoss();
            bossCheck.setSelected(boss);
            show(groupBox, !boss);
            show(loopCheck, !boss);
            show(fireStoppedCheck, !boss);
            pathTitle.setText(boss ? "ITS WAY IN  (fights where it ends)" : "ITS PATH");
            showBossTab(boss);
            // The attack (phase) picker sits on the Boss tab for a boss, else at the top of the Bullets tab
            javafx.scene.layout.VBox attackHome = boss ? bossTabBox : bulletsBox;
            if (attackBox.getParent() != attackHome) {
                attackHome.getChildren().add(0, attackBox);
            }
            ShotPhase p = phase();
            showNumber(bulletCountSpinner, p.getBulletCount());
            showNumber(spreadSpinner, p.getSpread());
            showNumber(bulletSpeedSpinner, p.getBulletSpeed());
            showNumber(intervalSpinner, p.getFireInterval());
            showNumber(firstShotSpinner, e.getFirstShotDelay());
            showNumber(spinSpinner, p.getSpin());
            showNumber(bulletSizeSpinner, p.getBulletSize());
            showNumber(pictureSizeSpinner, p.getPictureSize() * 100);
            showNumber(bouncesSpinner, p.getBounces());
            showNumber(directionSpinner, p.getDirection());
            showNumber(sweepSpinner, p.getSweep());
            showNumber(swingSpinner, p.getSwing());
            showNumber(beamSpinner, p.getBeamTime());
            showNumber(wallWidthSpinner, p.getWallWidth());
            String colorName = p.getColor().name();
            colorButton.setText("Color: " + colorName.charAt(0) + colorName.substring(1).toLowerCase());
            colorButton.setTextFill(BULLET_COLORS.get(p.getColor()).darker());
            String shapeName = p.getShape().name();
            shapeButton.setText("Shape: " + shapeName.charAt(0) + shapeName.substring(1).toLowerCase());
            // A bullet picture has its own color and shape, so those only matter for drawn bullets; Size still sets the hitbox
            BulletPicture picture = p.getPicture();
            bulletPictureButton.setText(picture == null ? "Bullet: drawn" : "Bullet: " + picture.group + ", " + bulletColorName(picture).toLowerCase());
            bulletPictureButton.setGraphic(picture == null ? null : bulletIcon(picture));
            boolean laserShot = p.getPattern() == Pattern.LASER;
            colorButton.setDisable(picture != null && !laserShot);
            shapeButton.setDisable(picture != null);
            // The attack being edited, and which of its patterns (they all fire at the same time)
            int start = e.attackStart(selectedPhase);
            int inAttack = e.attackEnd(start) - start;
            attackTitle.setText((boss ? "Attack " : "Phase ") + e.attackNumber(selectedPhase) + "/" + e.attackCount());
            phaseTitle.setText("Pattern " + (selectedPhase - start + 1) + "/" + inAttack);
            patternsInfo.setText(inAttack > 1
                    ? "The " + inAttack + " patterns of " + (boss ? "attack " : "phase ") + e.attackNumber(selectedPhase) + " fire at the same time."
                    : "+ Add: another pattern that fires at the same time.");
            showNumber(delaySpinner, p.getDelay());
            showPicked(fromSpotButton, pickingFromSpot);
            fromSpotButton.setText(pickingFromSpot ? "Click the map..." : "+ Add a spot");
            show(fromEnemyButton, p.hasFromSpot() && !pickingFromSpot);
            fromHint.setText(pickingFromSpot ? "Click the map where the new spot goes (the edges work too). Esc: cancel."
                    : p.hasFromSpot() ? "THIS IS A SPOT (bright cyan cross): its own extra bullets, separate from the enemy's. Set them up below. On the map: click a cross to edit it, drag to move it, right-click to remove it."
                    : (e.isBoss() ? "The boss's" : "The enemy's") + " own bullets. + Add a spot: extra bullets from anywhere you click, like an edge of the screen; this pattern keeps firing as it is.");
            ShotPhase lead = lead();
            // On a boss path, a pattern can fire only at some of the points
            show(pointFireBox, boss && lead.getMove() == BossMove.PATH && !lead.getMovePath().isEmpty());
            refreshAtPointMenu(p, e);
            lastsLabel.setText(boss ? "Time limit, s  (0 = none)" : "Lasts, s  (0 = for good)");
            showNumber(lastsSpinner, lead.getDuration());
            if (!cardNameField.isFocused() && !cardNameField.getText().equals(lead.getCardName())) {
                cardNameField.setText(lead.getCardName());
            }
            showNumber(cardHealthSpinner, lead.getCardHealth());
            showNumber(hopSpinner, lead.getHop());
            showPicked(moveStayButton, lead.getMove() == BossMove.STAY);
            showPicked(moveWanderButton, lead.getMove() == BossMove.WANDER);
            showPicked(movePathButton, lead.getMove() == BossMove.PATH);
            show(hopSpinner.getParent(), lead.getMove() == BossMove.WANDER);
            boolean route = boss && lead.getMove() == BossMove.PATH;
            routeBox.setVisible(route);
            routeBox.setManaged(route);
            if (!route) {
                drawingRoute = false;
            }
            List<double[]> routePoints = lead.getMovePath();
            routePoint = Math.max(0, Math.min(routePoint, routePoints.size() - 1));
            showPicked(drawRouteButton, drawingRoute);
            drawRouteButton.setText(drawingRoute ? "Drawing: click the map" : "Draw its path on the map");
            routeStopLabel.setText(routePoints.isEmpty() ? "Stays at each point, s" : "Stays at point " + (routePoint + 1) + " for, s");
            if (route) {
                refreshPointAttacks(e, lead);
            }
            routeStopSpinner.setDisable(routePoints.isEmpty());
            showNumber(routeStopSpinner, routePoints.isEmpty() ? 0 : routePoints.get(routePoint)[2]);
            showNumber(routeSpeedSpinner, lead.getMoveSpeed());
            showPicked(routeOnceButton, !lead.isMoveLoop() && !lead.isMoveBounce());
            showPicked(routeLoopButton, lead.isMoveLoop() && !lead.isMoveBounce());
            showPicked(routeBounceButton, lead.isMoveBounce());
            refreshBulletMoves(p);
        }
        refreshBulletSettings(e == null ? null : phase());
        // The keys in brackets change the same setting from the keyboard
        speedLabel.setText("Speed, px/s  (- +)");
        countLabel.setText("How many  ([ ])");
        boolean follows = e != null && e.getFollows() != null;
        boolean fromSpawn = follows && e.isFollowsSpawn();
        spawnLabel.setText(!follows ? "Spawns, s into wave  (, .)" : fromSpawn ? "Spawns, s after it spawns" : "Spawns, s after clear");
        showPicked(followClearedButton, follows && !fromSpawn);
        showPicked(followSpawnedButton, fromSpawn);
        followClearedButton.setDisable(!follows);
        followSpawnedButton.setDisable(!follows);
        if (pickingFollow) {
            followLabel.setText("Click the group it should wait for (Esc: cancel)");
        } else if (follows) {
            followLabel.setText("Waits until group #" + sandbox.groupNumber(e.getFollows()) + " ("
                    + e.getFollows().getType() + (fromSpawn ? ") spawns" : ") is cleared") + ", then spawns.");
        } else {
            followLabel.setText("Spawns on the wave's timer." + (followProblem.isEmpty() ? "" : " " + followProblem));
        }
        int running = sandbox.getRunningWave();
        String runState = sandbox.isLevelClear() ? "Level clear!"
                : running < 0 ? "Waiting for wave 1"
                : String.format("Running wave %d, %.1fs in", running + 1, sandbox.getTimeInWave(running));
        levelInfo.setText(runState + String.format("   Flying: %d   Hits: %d",
                sandbox.getEnemies().size(), sandbox.getHits()));
        refreshingPanel = false;
    }

    /** The Moves tab: the phase's acceleration and curve, and the step being edited. */
    private void refreshBulletMoves(ShotPhase p) {
        movesTitle.setText("Every bullet of this pattern starts with:");
        showNumber(accelSpinner, p.getAccel());
        showNumber(curveSpinner, p.getCurve());
        showNumber(waveSpinner, p.getWave());
        showNumber(waveRateSpinner, p.getWaveRate());
        waveRateSpinner.setDisable(p.getWave() <= 0);
        BulletStep st = step();
        stepBox.setDisable(st == null);
        if (st == null) {
            stepTitle.setText("None yet");
            return;
        }
        stepTitle.setText("Change " + (selectedStep + 1) + "/" + p.getSteps().size());
        showNumber(stepTimeSpinner, st.getTime());
        showNumber(stepSpeedSpinner, st.getSpeed());
        showNumber(stepAccelSpinner, st.getAccel());
        showNumber(stepCurveSpinner, st.getCurve());
        showNumber(stepTurnSpinner, st.getTurn());
        showNumber(stepSplitSpinner, st.getSplit());
        stepAimCheck.setSelected(st.isAim());
    }

    /** The Bullets tab: which pattern is picked, what it does, and only the boxes that pattern uses. */
    private void refreshBulletSettings(ShotPhase e) {
        Pattern pattern = e == null ? Pattern.NONE : e.getPattern();
        ToggleButton[] buttons = {patternNone, patternAimed, patternFan, patternRing, patternSpiral, patternRandom, patternLaser, patternWall};
        for (ToggleButton button : buttons) {
            showPicked(button, e != null && pattern.name().equals(button.getUserData()));
        }
        patternHint.setText(PATTERN_HINTS.get(pattern));
        boolean shoots = pattern != Pattern.NONE;
        boolean laser = pattern == Pattern.LASER;
        boolean usesSpread = pattern == Pattern.FAN || pattern == Pattern.RANDOM || laser;
        boolean usesSpin = pattern == Pattern.SPIRAL;
        show(bulletCountSpinner.getParent(), shoots);
        show(bulletSpeedSpinner.getParent(), shoots && !laser);
        show(bulletSizeSpinner.getParent(), shoots);
        show(colorButton, shoots);
        show(shapeButton, shoots && !laser);
        show(bulletPictureRow, shoots && !laser);
        show(pictureSizeSpinner.getParent(), shoots && !laser && e != null && e.getPicture() != null);
        show(bouncesSpinner.getParent(), shoots && !laser);
        show(intervalSpinner.getParent(), shoots);
        show(spreadSpinner.getParent(), usesSpread);
        show(spinSpinner.getParent(), usesSpin);
        show(beamSpinner.getParent(), laser);
        show(wallWidthSpinner.getParent(), pattern == Pattern.WALL);
        bulletCountLabel.setText("Bullets per shot");
        spreadLabel.setText("Spread, degrees");
        bulletSpeedLabel.setText("Bullet speed, px/s");
        intervalLabel.setText("Fires every, seconds");
        firstShotLabel.setText("1st shot, s after it shows");
        spinLabel.setText("Spin, degrees per shot");
        // The Aim tab
        Aim aim = e == null ? Aim.PLAYER : e.getAim();
        for (ToggleButton button : new ToggleButton[]{aimPlayer, aimOnce, aimFixed}) {
            showPicked(button, e != null && aim.name().equals(button.getUserData()));
            button.setDisable(!shoots);
        }
        aimTitle.setText(shoots ? "Where this pattern shoots" : "");
        aimHint.setText(shoots ? AIM_HINTS.get(aim) : "This pattern doesn't shoot (None). Pick a shot pattern on the Bullets tab first.");
        boolean fixed = aim == Aim.FIXED;
        show(aimButtons, shoots);
        show(aimSettings, shoots);
        show(directionBox, fixed);
        directionLabel.setText("Direction, degrees");
    }

    /**
     * Turns a Spinner into a number box: values from min to max, the arrows step by step, shown with
     * the given number of decimals. A typed value is kept (within min and max) when Enter is pressed or
     * the box loses focus; then onChange gets it.
     */
    private void setUpNumberBox(Spinner<Double> box, double min, double max, double step, int decimals,
                                DoubleConsumer onChange) {
        SpinnerValueFactory.DoubleSpinnerValueFactory numbers =
                new SpinnerValueFactory.DoubleSpinnerValueFactory(min, max, min, step);
        String format = decimals == 0 ? "%.0f" : "%." + decimals + "f";
        numbers.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(Double value) {
                return value == null ? "" : String.format(Locale.ROOT, format, value);
            }

            @Override
            public Double fromString(String text) {
                try {
                    return Double.parseDouble(text.strip().replace(',', '.'));
                } catch (NumberFormatException notANumber) {
                    return numbers.getValue(); // keep the old value
                }
            }
        });
        box.setValueFactory(numbers);
        box.setTooltip(new Tooltip("From " + numbers.getConverter().toString(min) + " to "
                + numbers.getConverter().toString(max) + ". A number outside that is set to the nearest limit."));
        box.setFocusTraversable(false);
        box.valueProperty().addListener((obs, old, value) -> {
            if (!refreshingPanel && value != null) onChange.accept(value);
        });
        // Keep what was typed when the box loses focus (Enter also ends up here)
        box.getEditor().focusedProperty().addListener((obs, was, focused) -> {
            if (!focused) commitNumberBox(box);
        });
        box.focusedProperty().addListener((obs, was, focused) -> {
            if (!focused) commitNumberBox(box);
        });
        // Clicking into a box selects what's there, so typing replaces the old number instead of adding to it
        box.getEditor().focusedProperty().addListener((obs, was, focused) -> {
            if (focused) Platform.runLater(box.getEditor()::selectAll);
        });
    }

    /**
     * Flashes the box red for a moment if what was typed can't be kept as it is: it isn't a number
     * (the old value comes back) or it's outside the box's limits (the nearest limit is used).
     */
    private static void warnIfNotKept(Spinner<Double> box) {
        SpinnerValueFactory.DoubleSpinnerValueFactory numbers =
                (SpinnerValueFactory.DoubleSpinnerValueFactory) box.getValueFactory();
        boolean kept;
        try {
            double typed = Double.parseDouble(box.getEditor().getText().strip().replace(',', '.'));
            kept = typed >= numbers.getMin() && typed <= numbers.getMax();
        } catch (NumberFormatException notANumber) {
            kept = false;
        }
        if (!kept) {
            box.getEditor().setStyle("-fx-background-color: #ff9a9a;");
            PauseTransition flash = new PauseTransition(Duration.seconds(1));
            flash.setOnFinished(e -> box.getEditor().setStyle(""));
            flash.play();
        }
    }

    /** Reads the typed text into the box's value, kept within its limits; puts the old value back if it isn't a number. */
    private static void commitNumberBox(Spinner<Double> box) {
        SpinnerValueFactory.DoubleSpinnerValueFactory numbers =
                (SpinnerValueFactory.DoubleSpinnerValueFactory) box.getValueFactory();
        try {
            double typed = numbers.getConverter().fromString(box.getEditor().getText());
            numbers.setValue(Math.max(numbers.getMin(), Math.min(numbers.getMax(), typed)));
        } catch (NumberFormatException e) {
            // not a number: fall through and show the old value again
        }
        box.getEditor().setText(numbers.getConverter().toString(numbers.getValue()));
    }

    /** The number box the keyboard is in right now, or null if the keys belong to the game. */
    private Spinner<Double> numberBoxBeingTyped(Scene scene) {
        Object focused = scene.getFocusOwner();
        for (Spinner<Double> box : List.of(speedSpinner, countSpinner, healthSpinner, repeatsSpinner, repeatGapSpinner, spacingSpinner, spawnSpinner, waitSpinner, bulletCountSpinner,
                spreadSpinner, bulletSpeedSpinner, intervalSpinner, firstShotSpinner, spinSpinner, stopSpinner, lastsSpinner, accelSpinner, curveSpinner, waveSpinner, waveRateSpinner,
                stepTimeSpinner, stepSpeedSpinner, stepAccelSpinner, stepCurveSpinner, stepTurnSpinner, bulletSizeSpinner, pictureSizeSpinner,
                bouncesSpinner, stepSplitSpinner, directionSpinner, sweepSpinner, swingSpinner, beamSpinner, wallWidthSpinner,
                cardHealthSpinner, hopSpinner, delaySpinner, routeStopSpinner, routeSpeedSpinner, pointShotsSpinner)) {
            if (focused == box || focused == box.getEditor()) {
                return box;
            }
        }
        return null;
    }

    /** Keys that edit the text of a number box: digits, the decimal point, minus, deleting and moving the cursor. */
    private static boolean isTypingKey(KeyEvent e) {
        KeyCode code = e.getCode();
        return code.isDigitKey() || code.isNavigationKey() || code.isModifierKey() || e.isShortcutDown()
                || code == KeyCode.PERIOD || code == KeyCode.DECIMAL || code == KeyCode.COMMA
                || code == KeyCode.MINUS || code == KeyCode.SUBTRACT
                || code == KeyCode.BACK_SPACE || code == KeyCode.DELETE;
    }

    /** True if the clicked thing is the given node or something inside it (like a number box's text or arrows). */
    private static boolean isInside(Object target, javafx.scene.Node node) {
        for (javafx.scene.Node n = target instanceof javafx.scene.Node t ? t : null; n != null; n = n.getParent()) {
            if (n == node) {
                return true;
            }
        }
        return false;
    }

    /** Esc in a number box: forget what was typed and show the current value again. */
    private static void revertNumberBox(Spinner<Double> box) {
        box.getEditor().setText(box.getValueFactory().getConverter().toString(box.getValue()));
    }

    /** Shows a value in a number box, unless someone is typing in it right now. */
    private static void showNumber(Spinner<Double> box, double value) {
        if (!box.isFocused() && !box.getEditor().isFocused() && (box.getValue() == null || box.getValue() != value)) {
            box.getValueFactory().setValue(value);
        }
    }

    /** The wave section: which wave is being edited and when it starts. */
    private void refreshWaveSettings() {
        Wave wave = sandbox.getWaves().get(editWave);
        waveTitle.setText("Wave " + (editWave + 1) + " of " + sandbox.getWaves().size());
        boolean first = editWave == 0;
        waveRuleLabel.setText(first ? "Wave 1 starts with the level, after:"
                : "Starts once wave " + editWave + " has been:");
        waveRuleButtons.setDisable(first);
        showPicked(afterClearedButton, !first && wave.isAfterCleared());
        showPicked(afterStartedButton, !first && !wave.isAfterCleared());
        waitLabel.setText("Then wait, seconds");
        showNumber(waitSpinner, wave.getWait());
        waveBombCheck.setSelected(wave.isDropsBomb());
    }

    /** Marks a tool or enemy-type button as picked: pressed in and orange, so it's easy to see. */
    private static void showPicked(ButtonBase button, boolean picked) {
        if (button instanceof ToggleButton toggle) {
            toggle.setSelected(picked);
        }
        button.setStyle(picked ? "-fx-base: orange; -fx-font-weight: bold;" : "");
    }

    /**
     * Makes the game bigger so the window reaches about from the top of the screen to the bottom. The canvas
     * is still drawn at its normal size and then scaled up, so the game code and mouse clicks don't change
     * (mouse positions on the canvas come back in the canvas's own unscaled pixels).
     */
    private void fitCanvasToScreen() {
        var monitor = javafx.stage.Screen.getPrimary().getVisualBounds();
        double scale = Math.min((monitor.getHeight() - WINDOW_EXTRA_HEIGHT) / canvas.getHeight(),
                (monitor.getWidth() - WINDOW_EXTRA_WIDTH) / canvas.getWidth());
        if (scale <= 1.0) {
            return;       // a small screen: keep the normal size
        }
        var holder = (javafx.scene.layout.Pane) canvas.getParent();
        int at = holder.getChildren().indexOf(canvas);
        holder.getChildren().remove(canvas);
        canvas.getTransforms().add(new javafx.scene.transform.Scale(scale, scale));
        holder.getChildren().add(at, new javafx.scene.Group(canvas));
    }

    /** Shows or hides the editor panel and resizes the window to fit. */
    private void setSandboxPanelVisible(boolean visible) {
        sandboxPanel.setVisible(visible);
        sandboxPanel.setManaged(visible);
        if (root.getScene() != null && root.getScene().getWindow() != null) {
            // Resized after the next layout pass, once the panel's wrapped text knows its real height
            Platform.runLater(() -> {
                if (root.getScene() != null && root.getScene().getWindow() != null) {
                    root.getScene().getWindow().sizeToScene();
                }
            });
        }
    }

    /** Dragging in path mode draws the path: a waypoint is dropped every DRAG_POINT_SPACING pixels. */
    private void onSandboxDrag(MouseEvent e) {
        mouseX = e.getX();
        mouseY = e.getY();
        if (screen == Screen.SANDBOX && draggingSpot != null) {
            draggingSpot.setFromSpot(e.getX(), e.getY());
            return;
        }
        if (screen == Screen.SANDBOX && draggingGroup && selectedEnemy != null) {
            double dx = e.getX() - dragFromX;
            double dy = e.getY() - dragFromY;
            if (groupMoved || Math.hypot(dx, dy) >= MOVE_THRESHOLD) {
                groupMoved = true;
                selectedEnemy.moveBy(dx, dy);
                dragFromX = e.getX();
                dragFromY = e.getY();
            }
            return;
        }
        if (screen != Screen.SANDBOX || !drawingPath || selectedEnemy == null) {
            return;
        }
        double[] end = selectedEnemy.getPathEnd();
        if (Math.hypot(e.getX() - end[0], e.getY() - end[1]) >= DRAG_POINT_SPACING) {
            selectedEnemy.addWaypoint(e.getX(), e.getY());
        }
    }

    /** -1 when the first key is held, 1 for the second, 0 when both or neither are held. */
    private int axis(KeyCode negative, KeyCode positive) {
        int value = 0;
        if (heldKeys.contains(negative)) value -= 1;
        if (heldKeys.contains(positive)) value += 1;
        return value;
    }

    /** Whether a menu option is showing. Everything shows except SANDBOX while it's hidden. */
    private boolean menuOptionShown(int option) {
        return (option != SANDBOX && option != DEMO_LEVEL) || sandboxOnMenu;
    }

    /** Moves the yellow arrow one showing option up (-1) or down (+1), wrapping around and skipping hidden ones. */
    private void moveMenuArrow(int step) {
        do {
            selectedOption = (selectedOption + step + MENU_OPTIONS.length) % MENU_OPTIONS.length;
        } while (!menuOptionShown(selectedOption));
    }

    /** Up/Down move the yellow arrow, Space picks the option it points at, F12 shows or hides SANDBOX and DEMO LEVEL. */
    private void onMenuKey(KeyCode code) {
        switch (code) {
            case UP -> moveMenuArrow(-1);
            case DOWN -> moveMenuArrow(1);
            case F12 -> {
                sandboxOnMenu = !sandboxOnMenu;
                if (!menuOptionShown(selectedOption)) {
                    selectedOption = START_GAME;
                }
            }
            case SPACE -> {
                waitForSpaceRelease = true;
                switch (selectedOption) {
                    case START_GAME -> showModeSelect();
                    case SANDBOX -> openSandbox();
                    case DEMO_LEVEL -> startDemoLevel();
                    case SCOREBOARD -> showScoreboard(-1);
                    case BACK_TO_MAIN_MENU -> onMainMenu();
                    default -> { }
                }
            }
            default -> { }
        }
    }

    /** Up/Down move the yellow arrow between modes, Space picks one, Esc goes back to the menu. */
    private void onModeSelectKey(KeyCode code) {
        if (modeFizzleLeft > 0) {
            return; // already on the way into the picked mode
        }
        switch (code) {
            case UP -> selectedMode = (selectedMode + MODE_OPTIONS.length - 1) % MODE_OPTIONS.length;
            case DOWN -> selectedMode = (selectedMode + 1) % MODE_OPTIONS.length;
            case ESCAPE -> showMenu();
            case SPACE -> {
                waitForSpaceRelease = true;
                switch (selectedMode) {
                    case PLANET_DEFENSE -> {
                        fizzleToDefense = true;
                        modeFizzleLeft = FIZZLE_TIME; // fizzles out, then the intro fizzles in
                    }
                    case EXTERMINATION -> {
                        demoRun = false;
                        fizzleToDefense = false;
                        modeFizzleLeft = FIZZLE_TIME; // fizzles out, then starts the run
                    }
                    case MODE_BACK -> showMenu();
                    default -> { }
                }
            }
            default -> { }
        }
    }

    /** DEMO LEVEL on the menu: fizzles straight into the short demo run of Extermination. */
    private void startDemoLevel() {
        demoRun = true;
        screen = Screen.MODE_SELECT;
        selectedMode = EXTERMINATION;
        fizzleToDefense = false;
        modeFizzleLeft = FIZZLE_TIME;
    }

    private void showModeSelect() {
        screen = Screen.MODE_SELECT;
        modeFizzleLeft = 0;
        selectedMode = PLANET_DEFENSE;
        drawModeSelect();
    }

    /** Shows the Space Invaders menu. Any game in progress is dropped. */
    @FXML
    private void onShowTitle() {
        showMenu();
    }

    private void showMenu() {
        endRun();
        screen = Screen.MENU;
        selectedOption = START_GAME;
        // The menu is only the title and the options, so the score bar and controls line are hidden
        setBarsVisible(false);
        if (sandboxPanel.isVisible()) {
            topBar.setManaged(true);
            setSandboxPanelVisible(false);
        }
        drawMenu();
        root.requestFocus();
    }

    /** The Planet Defense intro: what each alien is worth, before the game starts. */
    private void showIntro() {
        screen = Screen.INTRO;
        introTimeLeft = INTRO_SECONDS;
        drawIntro();
    }

    private void startGame() {
        game = new SpaceInvadersMechanics();
        startDefenseRecord();
        heldKeys.remove(KeyCode.ENTER);
        screen = Screen.PLAYING;
        // The score bar is drawn on the canvas in the pixel font, so only the controls line shows
        topBar.setVisible(false);
        controlsLabel.setVisible(true);
        controlsLabel.setText(GAME_CONTROLS);
        defenseFizzleInLeft = FIZZLE_TIME; // fizzles in from black, like an Extermination stage after its map
        root.requestFocus();
    }

    private void setBarsVisible(boolean visible) {
        topBar.setVisible(visible);
        controlsLabel.setVisible(visible);
    }

    /** The developer sandbox for designing Extermination levels, shown on this same canvas. */
    private void openSandbox() {
        // The level is kept while the app is open, so leaving the sandbox by accident doesn't lose it
        if (sandbox == null) {
            sandbox = new Extermination();
            saveMessage.setText("");
        }
        sandbox.resetEnemies();
        selectedEnemy = null;
        paused = true;
        pathMode = false;
        screen = Screen.SANDBOX;
        topBar.setVisible(false);
        topBar.setManaged(false); // the empty score bar takes no room, so the editor panel fits
        controlsLabel.setVisible(true);
        controlsLabel.setText(SANDBOX_CONTROLS);
        setSandboxPanelVisible(true);
        refreshPanel();
        root.requestFocus();
    }

    /** Back to the arcade's game selection. */
    @FXML
    private void onMainMenu() {
        loop.stop();
        audio.stopAll();
        SceneSwitcher.showMenu(root);
    }

    // ------------------------------------------------------------------ Extermination run

    /** Starts a run of Extermination: the run's levels one after another, keeping lives, bombs, power and score. */
    private void startRun() {
        runLevels = demoRun ? List.of(Extermination.demoLevel(Stages.STAGES[0])) : Extermination.runLevels();
        if (runLevels.isEmpty()) {
            return; // no levels in STAGES yet
        }
        if (!inRun) {
            editorLevel = sandbox; // the sandbox's level is kept for when the run ends
            inRun = true;
        }
        sandbox = new Extermination();
        sandbox.setDemo(demoRun);
        sandbox.resetRun();
        runStage = 0;
        runStartNanos = System.nanoTime();
        recordPlayer = edu.farmingdale.csc311capstone.ArcadeRecords.currentPlayer();
        sandbox.startNextLevel(runLevels.get(0));
        showMapOrPlay();
        runPaused = false;
        runTimeOwed = 0;
        bombQueued = false;
        screen = Screen.RUN;
        topBar.setVisible(false);
        controlsLabel.setVisible(true);
        controlsLabel.setText(RUN_CONTROLS);
        root.requestFocus();
    }

    /** Puts the sandbox's own level back after a run. */
    private void endRun() {
        if (inRun) {
            sandbox = editorLevel;
            editorLevel = null;
            inRun = false;
        }
    }

    /**
     * After a stage is cleared the ship flies itself out: it glides to the bottom center, waits while
     * "STAGE CLEAR" blinks, pulls back a little, then boosts off the top. Times are seconds from the clear.
     */
    private static final double CLEAR_GLIDE_END = 1.0;     // reached the bottom center
    private static final double CLEAR_RECOIL_START = 2.4;  // starts pulling back
    private static final double CLEAR_BOOST_START = 2.9;   // starts boosting up
    private static final double CLEAR_BOOST_END = 3.5;     // gone off the top
    private static final double CLEAR_TOTAL = 4.1;         // then the map
    private static final double CLEAR_RECOIL = 22;         // pixels it pulls back
    /** Seconds "ALL CLEAR!" shows after the ship flies off the last stage. */
    private static final double ALL_CLEAR_TIME = 2;
    /** Where the ship was when the stage was cleared (it glides from here). */
    private double clearShipX, clearShipY;

    /** Seconds left of the mode screen fizzling out after a mode is picked (0 = not fizzling). */
    private double modeFizzleLeft;
    /** True when the fizzle out leads to the Planet Defense intro, false when it leads to an Extermination run. */
    private boolean fizzleToDefense;
    /** Seconds left of a Planet Defense game fizzling in from black after the intro. */
    private double defenseFizzleInLeft;

    /** Seconds left of the stage fizzling in from black after the map. */
    private double fizzleInLeft;

    /** Before a stage: the journey map if that stage has a destination, otherwise straight into play. */
    private void showMapOrPlay() {
        fizzleInLeft = 0;
        if (runStage < DESTINATIONS.length) {
            runPhase = RunPhase.MAP;
            runTimer = MAP_TIME;
        } else {
            runPhase = RunPhase.PLAYING;
        }
    }

    /** Plays the run in fixed ticks and moves it on: next level, game over, all clear, then the name. */
    private void updateRun(double deltaSeconds) {
        if (runPaused || runPhase == RunPhase.NAME) {
            return;
        }
        if (runPhase == RunPhase.MAP) {
            runTimer -= deltaSeconds; // the stage waits, so its clock starts when the map goes away
            if (runTimer <= 0) {
                runPhase = RunPhase.PLAYING;
                fizzleInLeft = FIZZLE_TIME;
            }
            return;
        }
        fizzleInLeft = Math.max(0, fizzleInLeft - deltaSeconds);
        if (runPhase == RunPhase.CONTINUE) {
            runTimer -= deltaSeconds;
            if (runTimer <= 0) {
                answerContinue(false); // the countdown ran out: no
            }
            return;
        }
        if (runPhase == RunPhase.ENDED) {
            runTimer -= deltaSeconds;
            if (runWon) {
                tickRun(deltaSeconds, false); // the last items still fly in
            }
            if (runTimer <= 0) {
                int levelReached = runWon ? GameSettings.RUN_LEVELS : runStage + 1;
                saveRecord("Extermination", sandbox.getScore(), levelReached, runWon ? GameSettings.RUN_LEVELS : runStage,
                        runWon, runStartNanos);
                showingDefenseBoard = false; // the scoreboard after a run shows Extermination's board
                if (scoreboard().qualifies(sandbox.getScore())) {
                    runPhase = RunPhase.NAME;
                    nameSlot = 0;
                    java.util.Arrays.fill(nameLetters, 'A');
                    // A held fire key must be let go first, or its key repeat would type the name by itself
                    waitForSpaceRelease = heldKeys.contains(KeyCode.SPACE) || heldKeys.contains(KeyCode.Z);
                } else {
                    showScoreboard(-1);
                }
            }
            return;
        }
        tickRun(deltaSeconds, runPhase == RunPhase.PLAYING, runPhase == RunPhase.PLAYING);
        if (runPhase == RunPhase.PLAYING) {
            if (sandbox.isShipExploding()) {
                // Let the ship's explosion play out before the continue or game over screen
            } else if (sandbox.isOutOfLives() && sandbox.getContinuesLeft() > 0) {
                runPhase = RunPhase.CONTINUE; // the game holds still while the player decides
                continueYes = true;
                runTimer = GameSettings.CONTINUE_TIME;
                waitForSpaceRelease = heldKeys.contains(KeyCode.SPACE) || heldKeys.contains(KeyCode.Z);
            } else if (sandbox.isOutOfLives()) {
                runPhase = RunPhase.ENDED;
                runWon = false;
                runTimer = 3;
            } else if (sandbox.isLevelClear()) {
                runPhase = RunPhase.STAGE_CLEAR; // the ship flies off, even after the last stage
                runTimer = CLEAR_TOTAL;
                clearShipX = sandbox.getPlayerX();
                clearShipY = sandbox.getPlayerY();
            }
        } else if (runPhase == RunPhase.STAGE_CLEAR) {
            runTimer -= deltaSeconds;
            if (runTimer <= 0) {
                if (runStage == runLevels.size() - 1) {
                    runPhase = RunPhase.ENDED; // that was the last stage: "ALL CLEAR!", then the name or scoreboard
                    runWon = true;
                    runTimer = ALL_CLEAR_TIME;
                } else {
                    runStage++;
                    sandbox.startNextLevel(runLevels.get(runStage));
                    showMapOrPlay();
                }
            }
        }
    }

    /** Runs the game's 1/60 s ticks owed for this frame; firing and bombs only while a level is on. */
    private void tickRun(double deltaSeconds, boolean canShoot) {
        tickRun(deltaSeconds, canShoot, true);
    }

    /** The same, and the arrow keys only move the ship when canMove (not while it flies itself out). */
    private void tickRun(double deltaSeconds, boolean canShoot, boolean canMove) {
        // The boss waits until the asteroid has passed
        double[] asteroid = bossAsteroid.state(sandbox);
        sandbox.setHeldWave(asteroid != null && asteroid[1] < 1 ? (int) asteroid[2] : -1);
        if (asteroid != null && asteroid[1] == 0) {
            sandbox.clearEnemyBullets(); // the ship is hidden under the rock, so nothing may hit it
        }
        boolean fire = canShoot && heldKeys.contains(KeyCode.Z) && !waitForSpaceRelease;
        runTimeOwed += deltaSeconds;
        while (runTimeOwed >= GameSettings.TICK) {
            bossAsteroid.step(sandbox, GameSettings.TICK);
            sandbox.tick(canMove ? axis(KeyCode.LEFT, KeyCode.RIGHT) : 0, canMove ? axis(KeyCode.UP, KeyCode.DOWN) : 0,
                    heldKeys.contains(KeyCode.SHIFT), fire, bombQueued && canShoot);
            bombQueued = false;
            runTimeOwed -= GameSettings.TICK;
        }
    }

    /** Keys during a run: X bombs, Enter pauses, Esc quits; typing the name uses the arrows and Space. */
    private void onRunKey(KeyCode code) {
        if (runPhase == RunPhase.NAME) {
            onNameKey(code);
            return;
        }
        if (runPhase == RunPhase.CONTINUE) {
            switch (code) {
                case UP, DOWN, LEFT, RIGHT -> continueYes = !continueYes;
                case SPACE, Z, ENTER -> {
                    if (!(code != KeyCode.ENTER && waitForSpaceRelease)) {
                        answerContinue(continueYes);
                    }
                }
                case ESCAPE -> answerContinue(false);
                default -> { }
            }
            return;
        }
        if (runPhase == RunPhase.MAP) {
            // Z or Space skips the map (after a moment, so the key that started the run doesn't skip it)
            if ((code == KeyCode.Z || code == KeyCode.SPACE) && !waitForSpaceRelease && runTimer < MAP_TIME - 0.5) {
                runTimer = Math.min(runTimer, FIZZLE_TIME); // go straight to the fizzle out
            } else if (code == KeyCode.ESCAPE) {
                showMenu();
            }
            return;
        }
        switch (code) {
            case X -> bombQueued = !runPaused;
            case P, M -> {
                if (demoRun) {
                    sandbox.setPower(GameSettings.MAX_POWER); // DEMO LEVEL only: P or M gives full power right away
                }
            }
            case ENTER -> runPaused = !runPaused && runPhase == RunPhase.PLAYING;
            case ESCAPE -> showMenu();
            default -> { }
        }
    }

    /**
     * Typing the 3-letter name, like the arcade: Up/Down change the letter, Left/Right move between the
     * letters, Space (or Z) keeps the letter and moves on; on the last one, or with Enter, the name is saved.
     */
    private void onNameKey(KeyCode code) {
        switch (code) {
            case UP -> nameLetters[nameSlot] = nameLetters[nameSlot] == 'Z' ? 'A' : (char) (nameLetters[nameSlot] + 1);
            case DOWN -> nameLetters[nameSlot] = nameLetters[nameSlot] == 'A' ? 'Z' : (char) (nameLetters[nameSlot] - 1);
            case LEFT -> nameSlot = Math.max(0, nameSlot - 1);
            case RIGHT -> nameSlot = Math.min(nameLetters.length - 1, nameSlot + 1);
            case SPACE, Z -> {
                if (waitForSpaceRelease) {
                    return;
                }
                if (nameSlot < nameLetters.length - 1) {
                    nameSlot++;
                } else {
                    saveName();
                }
            }
            case ENTER -> saveName();
            case ESCAPE -> {
                showingDefenseBoard = screen == Screen.DEFENSE_NAME;
                showScoreboard(-1); // leave without putting a name on the board
            }
            default -> { }
        }
    }

    /** Yes: the run goes on with a fresh set of lives and bombs. No: game over. */
    private void answerContinue(boolean yes) {
        if (yes && sandbox.useContinue()) {
            runPhase = RunPhase.PLAYING;
            waitForSpaceRelease = true; // the Space that said yes doesn't also start firing
        } else {
            runPhase = RunPhase.ENDED;
            runWon = false;
            runTimer = 2;
        }
    }

    private void saveName() {
        if (screen == Screen.DEFENSE_NAME) {
            int place = defenseScoreboard().add(new String(nameLetters), game.getScore(), game.getWave());
            waitForSpaceRelease = true; // the Space that saved the name doesn't also leave the scoreboard
            showingDefenseBoard = true;
            showScoreboard(place);
            return;
        }
        int levelReached = runWon ? GameSettings.RUN_LEVELS + 1 : runStage + 1; // past the last level: cleared them all
        int place = scoreboard().add(new String(nameLetters), sandbox.getScore(), levelReached);
        waitForSpaceRelease = true; // the Space that saved the name doesn't also leave the scoreboard
        showScoreboard(place);
    }

    private Scoreboard scoreboard() {
        if (scoreboard == null) {
            scoreboard = new Scoreboard();
        }
        return scoreboard;
    }

    private Scoreboard defenseScoreboard() {
        if (defenseScoreboard == null) {
            defenseScoreboard = new Scoreboard(SaveFile.FOLDER.resolve("defense_scoreboard.properties"));
        }
        return defenseScoreboard;
    }

    // ------------------------------------------------------------------ Planet Defense high scores

    /** A new Planet Defense game: the clock, the player and the game over steps start over. */
    private void startDefenseRecord() {
        defenseStartNanos = System.nanoTime();
        defenseOverTime = 0;
        defenseResultSaved = false;
        defenseNameOffered = false;
        recordPlayer = edu.farmingdale.csc311capstone.ArcadeRecords.currentPlayer();
        if (!defenseScoreboard().getEntries().isEmpty()) {
            highScore = (int) Math.max(highScore, defenseScoreboard().getEntries().get(0).score());
        }
    }

    /** Called every frame after Planet Defense's game over: saves the game, then opens the name entry if it made the board. */
    private void defenseGameOver(double deltaSeconds) {
        if (!defenseResultSaved) {
            defenseResultSaved = true;
            saveRecord("Planet Defense", game.getScore(), game.getWave(), game.getWave() - 1, false, defenseStartNanos);
        }
        defenseOverTime += deltaSeconds;
        if (defenseOverTime >= DEFENSE_NAME_DELAY && !defenseNameOffered) {
            afterDefenseGameOver();
        }
    }

    /** After game over: the name entry if the score made the board, otherwise straight to the board. */
    private void afterDefenseGameOver() {
        defenseNameOffered = true;
        if (defenseScoreboard().qualifies(game.getScore())) {
            enterDefenseName();
        } else {
            showingDefenseBoard = true;
            showScoreboard(-1);
        }
    }

    private void enterDefenseName() {
        screen = Screen.DEFENSE_NAME;
        nameSlot = 0;
        java.util.Arrays.fill(nameLetters, 'A');
        // A held fire key must be let go first, or its key repeat would type the name by itself
        waitForSpaceRelease = heldKeys.contains(KeyCode.SPACE) || heldKeys.contains(KeyCode.Z);
        setBarsVisible(false);
    }

    /**
     * Sends a finished game to the arcade's records (ArcadeRecords), under the signed-in player, so it shows up in
     * the arcade's statistics. mode is "Planet Defense" or "Extermination". A signed-in player's score also goes
     * to the team's database (space_hpd / space_he on dbo.player), where it's kept only if it beats their best.
     */
    private void saveRecord(String mode, long score, int levelReached, int levelsCleared, boolean won, long startNanos) {
        try {
            var result = new edu.farmingdale.csc311capstone.GameResult(java.util.UUID.randomUUID(), recordPlayer,
                    "invaders", "Space Invaders", mode, Math.max(0, score), Math.max(1, levelReached),
                    Math.max(0, Math.min(levelsCleared, Math.max(1, levelReached))),
                    won ? edu.farmingdale.csc311capstone.GameResult.Outcome.VICTORY
                            : edu.farmingdale.csc311capstone.GameResult.Outcome.DEFEAT,
                    java.time.Duration.ofNanos(Math.max(0, System.nanoTime() - startNanos)), java.time.Instant.now());
            edu.farmingdale.csc311capstone.ArcadeRecords.save(result).exceptionally(failure -> {
                System.err.println("Couldn't save the " + mode + " result: " + failure.getMessage());
                return null;
            });
            String column = mode.equals("Planet Defense") ? "space_hpd" : "space_he";
            edu.farmingdale.csc311capstone.Database.HighScores.submit(recordPlayer, column,
                    (int) Math.min(Integer.MAX_VALUE, Math.max(0, score))).exceptionally(failure -> {
                System.err.println("Couldn't save the " + mode + " high score online: " + failure.getMessage());
                return null;
            });
        } catch (RuntimeException e) {
            System.err.println("Couldn't save the " + mode + " result: " + e.getMessage());
        }
    }

    /** The scoreboard screen; highlight is the line to light up (a name just added), or -1. */
    private void showScoreboard(int highlight) {
        endRun();
        scoreboardHighlight = highlight;
        screen = Screen.SCORES;
        setBarsVisible(false);
        drawScoreboard();
        root.requestFocus();
    }

    /** A run in play: the enemies, items, bullets, bombs and ship, the counters, and the level banners. */
    /** How far (px) the screen shakes each way while the laser bomb fires. */
    private static final double LASER_SHAKE = 4;

    private void drawRun() {
        GraphicsContext g = canvas.getGraphicsContext2D();
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        if (runPhase == RunPhase.NAME) {
            drawNameEntry(g, runWon ? "ALL CLEAR!" : "GAME OVER", runWon ? Color.web("#ffe08a") : Color.RED, sandbox.getScore());
            return;
        }
        if (runPhase == RunPhase.MAP) {
            drawJourneyMap(g);
            return;
        }
        g.setFill(Color.BLACK);
        g.fillRect(0, 0, w, h);
        // The laser bomb shakes everything but the HUD
        g.save();
        double beamLeft = sandbox.getBeamTimeLeft();
        if (beamLeft > 0) {
            double t = sandbox.getLevelTime();
            double strength = LASER_SHAKE * Math.min(1, beamLeft / 0.4); // calms down as the beam fades
            g.translate(strength * Math.sin(t * 91), strength * Math.sin(t * 73 + 1.3));
        }
        double[] asteroid = bossAsteroid.state(sandbox);
        // The boss background takes over once the asteroid is over the middle of the screen
        boolean bossBackground = runStage < BOSS_BACKGROUNDS.length && BOSS_BACKGROUNDS[runStage] && bossAsteroid.isPast(sandbox);
        if (bossBackground) {
            Backgrounds.drawBossBackground(g, sandbox.getLevelTime());
        } else {
            Backgrounds.drawStageBackground(g, runStage < STAGE_BACKGROUNDS.length ? STAGE_BACKGROUNDS[runStage] : null, sandbox.getLevelTime());
        }
        boolean asteroidPassing = asteroid != null && asteroid[1] == 0;
        if (!asteroidPassing) {
            bossAsteroid.draw(g, sandbox); // creeping in: behind everything
        }
        for (Enemy enemy : sandbox.getEnemies()) {
            if (enemy.isAppearing()) {
                ExterminationDraw.drawAppearing(g, enemy);
            } else {
                ExterminationDraw.drawEnemy(g, enemy);
                ExterminationDraw.drawEnemyHealth(g, enemy);
            }
        }
        ExterminationDraw.drawBossBar(g, sandbox);
        ExterminationDraw.drawItems(g, sandbox, screen == Screen.SANDBOX);
        ExterminationDraw.drawEnemyBullets(g, sandbox);
        ExterminationDraw.drawBombs(g, sandbox);
        ExterminationDraw.drawDeaths(g, sandbox);
        ExterminationDraw.drawFlaks(g, sandbox);
        ExterminationDraw.drawPlayerShots(g, sandbox);
        drawShip(g);
        if (asteroidPassing) {
            bossAsteroid.draw(g, sandbox); // passing: over the ship and all
        }
        g.restore();
        ExterminationDraw.drawRunHud(g, sandbox, screen == Screen.SANDBOX);

        String banner = null;
        if (runPhase == RunPhase.PLAYING && sandbox.getLevelTime() < 2.5) {
            banner = "STAGE " + (runStage + 1);
        } else if (runPhase == RunPhase.STAGE_CLEAR) {
            double since = CLEAR_TOTAL - runTimer;
            boolean blinkOn = since > CLEAR_GLIDE_END * 0.5 && since < CLEAR_BOOST_END && (int) (since * 4) % 2 == 0;
            banner = blinkOn ? "STAGE CLEAR" : null;
        } else if (runPhase == RunPhase.ENDED) {
            banner = runWon ? "ALL CLEAR!" : "GAME OVER";
        } else if (runPaused) {
            banner = "PAUSED";
        }
        if (banner != null) {
            g.setFill(runPhase == RunPhase.ENDED && !runWon ? Color.RED : Color.web("#ffe08a"));
            PixelFont.drawPixelTextCentered(g, banner, h / 2 - 60, 6);
        }
        if (fizzleInLeft > 0) {
            drawFizzle(g, fizzleInLeft / FIZZLE_TIME); // black squares clearing away
        }
        if (runPhase == RunPhase.CONTINUE) {
            // CONTINUE? with a countdown, YES / NO, and how many continues are left
            g.setFill(Color.color(0, 0, 0, 0.6));
            g.fillRect(0, 0, w, h);
            g.setFill(Color.web("#ffe08a"));
            PixelFont.drawPixelTextCentered(g, "CONTINUE?", 150, 6);
            g.setFill(OPTION);
            PixelFont.drawPixelTextCentered(g, String.valueOf((int) Math.ceil(Math.max(0, runTimer - 0.001))), 215, 8);
            double scale = 4;
            double optionX = w / 2 - PixelFont.pixelTextWidth("YES", scale) / 2;
            PixelFont.drawPixelText(g, "YES", optionX, 320, scale);
            PixelFont.drawPixelText(g, "NO", optionX, 370, scale);
            PixelFont.drawMenuArrow(g, optionX - 30, continueYes ? 320 : 370, scale);
            g.setFill(Color.GRAY);
            int left = sandbox.getContinuesLeft();
            PixelFont.drawPixelTextCentered(g, left + (left == 1 ? " CONTINUE LEFT" : " CONTINUES LEFT"), 440, 2);
        }
    }

    /** The name entry: the banner, the score, and three big letters with the one being picked marked. */
    private void drawNameEntry(GraphicsContext g, String banner, Color bannerColor, long score) {
        double w = canvas.getWidth();
        g.setFill(Color.BLACK);
        g.fillRect(0, 0, w, canvas.getHeight());
        g.setFill(bannerColor);
        PixelFont.drawPixelTextCentered(g, banner, 60, 6);
        g.setFill(TITLE);
        PixelFont.drawPixelTextCentered(g, "NEW HIGH SCORE", 150, 4);
        g.setFill(OPTION);
        PixelFont.drawPixelTextCentered(g, String.format("%09d", score), 200, 4);
        PixelFont.drawPixelTextCentered(g, "ENTER YOUR NAME", 270, 3);
        double scale = 10;
        double letterW = 5 * scale;
        double gap = 30;
        double left = (w - (3 * letterW + 2 * gap)) / 2;
        boolean blinkOn = (System.nanoTime() / 300_000_000) % 2 == 0;
        for (int i = 0; i < nameLetters.length; i++) {
            double x = left + i * (letterW + gap);
            boolean picked = i == nameSlot;
            g.setFill(picked ? MENU_ARROW : OPTION);
            if (!picked || blinkOn) {
                PixelFont.drawPixelText(g, String.valueOf(nameLetters[i]), x, 320, scale);
            }
            if (picked) {
                g.fillRect(x, 320 + 8 * scale, letterW, 6);
                // Little arrows above and below: Up/Down change it
                g.fillPolygon(new double[]{x + letterW / 2 - 10, x + letterW / 2 + 10, x + letterW / 2}, new double[]{310, 310, 296}, 3);
                g.fillPolygon(new double[]{x + letterW / 2 - 10, x + letterW / 2 + 10, x + letterW / 2}, new double[]{416, 416, 430}, 3);
            }
        }
        g.setFill(Color.GRAY);
        g.setFont(Font.font("Monospaced", 13));
        g.setTextAlign(TextAlignment.CENTER);
        g.fillText("Up/Down: letter    Left/Right: move    Space: OK    Enter: done", w / 2, 480);
        g.setTextAlign(TextAlignment.LEFT);
    }

    /** The scoreboard: the best runs, highest first, with the name just entered lit up. */
    private void drawScoreboard() {
        GraphicsContext g = canvas.getGraphicsContext2D();
        double w = canvas.getWidth();
        g.setFill(Color.BLACK);
        g.fillRect(0, 0, w, canvas.getHeight());
        Backgrounds.drawMenuBackground(g);
        g.setFill(Color.color(0, 0, 0, 0.6)); // darker here so the table is easy to read
        g.fillRect(0, 0, w, canvas.getHeight());
        g.setFill(TITLE);
        PixelFont.drawPixelTextCentered(g, "SCOREBOARD", 30, 6);
        // Which mode's board, with arrows to switch
        g.setFill(MENU_ARROW);
        String mode = showingDefenseBoard ? "PLANET DEFENSE" : "EXTERMINATION";
        PixelFont.drawPixelTextCentered(g, mode, 90, 3);
        // Little arrows either side: Left/Right switch boards
        double half = PixelFont.pixelTextWidth(mode, 3) / 2, mid = w / 2, arrowY = 90 + 10.5;
        g.fillPolygon(new double[]{mid - half - 14, mid - half - 26, mid - half - 14}, new double[]{arrowY - 8, arrowY, arrowY + 8}, 3);
        g.fillPolygon(new double[]{mid + half + 14, mid + half + 26, mid + half + 14}, new double[]{arrowY - 8, arrowY, arrowY + 8}, 3);
        double scale = 3;
        g.setFill(Color.GRAY);
        String header = showingDefenseBoard ? " NO  NAME     SCORE WAVE" : " NO  NAME     SCORE  LVL";
        double left = (w - PixelFont.pixelTextWidth(header, scale)) / 2;
        PixelFont.drawPixelText(g, header, left, 128, scale);
        List<Scoreboard.Entry> entries = (showingDefenseBoard ? defenseScoreboard() : scoreboard()).getEntries();
        for (int i = 0; i < GameSettings.SCOREBOARD_SIZE; i++) {
            String line;
            if (i < entries.size()) {
                Scoreboard.Entry e = entries.get(i);
                String stage = showingDefenseBoard ? String.format("%3d", Math.min(999, e.levelReached()))
                        : e.levelReached() > GameSettings.RUN_LEVELS ? "ALL" : " " + e.levelReached() + " ";
                line = String.format("%3d  %s  %09d  %s", i + 1, e.name(), e.score(), stage);
            } else {
                line = String.format("%3d  ---  ---------  ---", i + 1);
            }
            g.setFill(i == scoreboardHighlight ? MENU_ARROW : i < entries.size() ? OPTION : Color.web("#555555"));
            PixelFont.drawPixelText(g, line, left, 160 + i * 34, scale);
        }
        g.setFill(Color.GRAY);
        PixelFont.drawPixelTextCentered(g, "LEFT RIGHT: OTHER MODE   SPACE: BACK", 520, 2);
    }

    // ------------------------------------------------------------------ drawing

    /** The menu: a big pixel title with the options under it and a yellow arrow on the selected one. */
    private void drawMenu() {
        GraphicsContext g = canvas.getGraphicsContext2D();
        double w = canvas.getWidth();
        g.setFill(Color.BLACK);
        g.fillRect(0, 0, w, canvas.getHeight());
        Backgrounds.drawMenuBackground(g);

        // Title: two lines of big blocky letters filling most of the screen
        g.setFill(TITLE);
        PixelFont.drawPixelTextCentered(g, "SPACE", 60, 11);
        PixelFont.drawPixelTextCentered(g, "INVADERS", 160, 11);

        // Options, all starting at the same x so the arrow lines up
        double scale = 4;
        double optionX = w / 2 - PixelFont.pixelTextWidth("BACK TO MAIN MENU", scale) / 2;
        int row = 0;
        for (int i = 0; i < MENU_OPTIONS.length; i++) {
            if (!menuOptionShown(i)) {
                continue;
            }
            double y = 320 + row * 50;
            row++;
            g.setFill(i == SANDBOX || i == DEMO_LEVEL ? OPTION_DEVELOPER : OPTION);
            PixelFont.drawPixelText(g, MENU_OPTIONS[i], optionX, y, scale);
            if (i == selectedOption) {
                PixelFont.drawMenuArrow(g, optionX - 30, y, scale);
            }
        }
    }

    /** The mode select: a heading and the modes, with the same yellow arrow as the menu. */
    private void drawModeSelect() {
        GraphicsContext g = canvas.getGraphicsContext2D();
        double w = canvas.getWidth();
        g.setFill(Color.BLACK);
        g.fillRect(0, 0, w, canvas.getHeight());
        Backgrounds.drawMenuBackground(g);

        g.setFill(TITLE);
        PixelFont.drawPixelTextCentered(g, "SELECT MODE", 110, 7);

        double scale = 4;
        double optionX = w / 2 - PixelFont.pixelTextWidth("PLANET DEFENSE", scale) / 2;
        for (int i = 0; i < MODE_OPTIONS.length; i++) {
            double y = 260 + i * 60;
            g.setFill(OPTION);
            PixelFont.drawPixelText(g, MODE_OPTIONS[i], optionX, y, scale);
            if (i == selectedMode) {
                PixelFont.drawMenuArrow(g, optionX - 30, y, scale);
            }
        }
    }

    /** The Planet Defense intro: the mode name and the points table, like the arcade attract screen. */
    private void drawIntro() {
        GraphicsContext g = canvas.getGraphicsContext2D();
        double w = canvas.getWidth();
        g.setFill(Color.BLACK);
        g.fillRect(0, 0, w, canvas.getHeight());

        g.setFill(TITLE);
        PixelFont.drawPixelTextCentered(g, "PLANET DEFENSE", 70, 6);

        double scale = 4;
        double textX = w / 2 - PixelFont.pixelTextWidth("= ? MYSTERY", scale) / 2 + 25;
        double iconX = textX - 40;
        String[] lines = {"= ? MYSTERY", "= 30 POINTS", "= 20 POINTS", "= 10 POINTS"};
        for (int i = 0; i < lines.length; i++) {
            double y = 200 + i * 70;
            double iconY = y + 7 * scale / 2;
            switch (i) {
                case 0 -> ClassicDraw.drawMysteryShape(g, iconX, iconY);
                case 1 -> ClassicDraw.drawAlien(g, Alien.Type.SQUID, iconX, iconY);
                case 2 -> ClassicDraw.drawAlien(g, Alien.Type.CRAB, iconX, iconY);
                default -> ClassicDraw.drawAlien(g, Alien.Type.OCTOPUS, iconX, iconY);
            }
            g.setFill(OPTION);
            PixelFont.drawPixelText(g, lines[i], textX, y, scale);
        }
        // Fizzles in from black at the start and out to black at the end, like the Extermination map
        double shown = INTRO_SECONDS - introTimeLeft;
        double cover = Math.max(1 - shown / FIZZLE_TIME, 1 - introTimeLeft / FIZZLE_TIME);
        if (cover > 0) {
            drawFizzle(g, Math.min(1, cover));
        }
    }

    private void draw() {
        GraphicsContext g = canvas.getGraphicsContext2D();
        Backgrounds.drawStarField(g);
        ClassicDraw.drawCity(g); // the planet being defended

        ClassicDraw.drawShields(g, game);
        ClassicDraw.drawAliens(g, game);
        ClassicDraw.drawMystery(g, game);
        ClassicDraw.drawShot(g, game);
        ClassicDraw.drawPlayer(g, game);
        ClassicDraw.drawGround(g);

        drawHud();
        ClassicDraw.drawHud(g, game, highScore);
        if (game.isGameOver()) {
            ClassicDraw.drawGameOver(g, game);
        }
        if (defenseFizzleInLeft > 0) {
            drawFizzle(g, defenseFizzleInLeft / FIZZLE_TIME); // black squares clearing away
        }
    }

    /**
     * For a phase with a fixed direction, a dashed cyan line from the point shows where it will shoot;
     * with a swing, two lines show the ends it sweeps between.
     */
    private void drawAimPreview(GraphicsContext g, ShotPhase p, double x, double y) {
        if (p == null || p.getAim() != Aim.FIXED || p.getPattern() == Pattern.NONE) {
            return;
        }
        g.setStroke(Color.CYAN);
        g.setLineWidth(1);
        g.setLineDashes(6, 5);
        List<Double> angles = p.getSwing() > 0 && p.getSweep() != 0
                ? List.of(p.getDirection() - p.getSwing() / 2, p.getDirection() + p.getSwing() / 2)
                : List.of(p.getDirection());
        for (double degrees : angles) {
            double a = Math.toRadians(degrees);
            g.strokeLine(x, y, x + Math.cos(a) * 120, y + Math.sin(a) * 120);
        }
        g.setLineDashes((double[]) null);
    }

    /**
     * The journey map: black, the destinations in a row joined by a dotted track (the legs already flown
     * bright, the rest dim), a blinking box on the stage about to start, and "DESTINATION: NAME" above.
     * At the end it fizzles into black, square by square.
     */
    private void drawJourneyMap(GraphicsContext g) {
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        double shown = MAP_TIME - runTimer; // seconds the map has been up
        g.setFill(Color.BLACK);
        g.fillRect(0, 0, w, h);
        g.save();
        g.setImageSmoothing(false); // keeps pixel art sharp
        // The track: a dot every 10 pixels between each planet and the next
        for (int i = 0; i + 1 < DESTINATIONS.length; i++) {
            double x1 = (double) DESTINATIONS[i][2], y1 = (double) DESTINATIONS[i][3];
            double x2 = (double) DESTINATIONS[i + 1][2], y2 = (double) DESTINATIONS[i + 1][3];
            double length = Math.hypot(x2 - x1, y2 - y1);
            g.setFill(i < runStage ? Color.web("#ffe08a") : Color.web("#ffe08a", 0.35));
            for (double d = 55; d < length - 55; d += 10) {
                g.fillRect(x1 + (x2 - x1) * d / length - 2, y1 + (y2 - y1) * d / length - 2, 4, 4);
            }
        }
        for (int i = 0; i < DESTINATIONS.length; i++) {
            javafx.scene.image.Image planet = (javafx.scene.image.Image) DESTINATIONS[i][1];
            double x = (double) DESTINATIONS[i][2], y = (double) DESTINATIONS[i][3];
            double pw = planet.getWidth() * MAP_PIXEL_SCALE;
            double ph = planet.getHeight() * MAP_PIXEL_SCALE;
            g.setGlobalAlpha(i <= runStage ? 1 : 0.55); // places still ahead are a little dim
            g.drawImage(planet, x - pw / 2, y - ph / 2, pw, ph);
            g.setGlobalAlpha(1);
        }
        // The blinking box on this stage's destination
        Object[] here = DESTINATIONS[runStage];
        javafx.scene.image.Image planet = (javafx.scene.image.Image) here[1];
        double x = (double) here[2], y = (double) here[3];
        double half = planet.getWidth() * MAP_PIXEL_SCALE / 2 + 10;
        if ((int) (shown * 3) % 2 == 0) {
            g.setStroke(Color.web("#ffe08a"));
            g.setLineWidth(3);
            double c = 14; // corner length
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sy = -1; sy <= 1; sy += 2) {
                    double cx = x + sx * half, cy = y + sy * half;
                    g.strokeLine(cx, cy, cx - sx * c, cy);
                    g.strokeLine(cx, cy, cx, cy - sy * c);
                }
            }
        }
        // The label, centered above the row
        g.setFill(Color.web("#ffe08a"));
        PixelFont.drawPixelTextCentered(g, "DESTINATION: " + here[0], y - 130, 4);
        g.restore();
        if (shown < FIZZLE_TIME) {
            drawFizzle(g, 1 - shown / FIZZLE_TIME); // fizzling in from black
        }
        if (runTimer < FIZZLE_TIME) {
            drawFizzle(g, 1 - runTimer / FIZZLE_TIME); // squares going black
        }
    }

    /** Covers the screen with black squares, a random amount of them: none at 0, all at 1. */
    private void drawFizzle(GraphicsContext g, double amount) {
        int across = (int) Math.ceil(canvas.getWidth() / FIZZLE_BLOCK);
        g.setFill(Color.BLACK);
        for (int i = 0; i < FIZZLE_ORDER.length; i++) {
            if (FIZZLE_ORDER[i] < amount) {
                g.fillRect((i % across) * FIZZLE_BLOCK, (i / across) * FIZZLE_BLOCK, FIZZLE_BLOCK, FIZZLE_BLOCK);
            }
        }
    }

    /** The sandbox: flight paths, the enemies, a preview of the next one, and the ship and its shots. */
    private void drawSandbox() {
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.setFill(Color.BLACK);
        g.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());

        // The edited wave's paths go under everything else, with a faint alien where each group starts;
        // the selected enemy's path is drawn last so it's on top
        for (EnemyDesign design : sandbox.getLayout()) {
            if (design.getWave() != editWave) {
                continue;
            }
            if (design != selectedEnemy) {
                drawPath(g, design, PATH);
            }
            g.setGlobalAlpha(0.3);
            // A formation shows its whole shape; a line shows just the first enemy
            int shown = design.getFormation() == Formation.LINE ? 1 : design.getCount();
            for (int i = 0; i < shown; i++) {
                double[] offset = design.turnedOffset(i, design.startTurn());
                ClassicDraw.drawAlien(g, design.getType(), design.getMarkerX() + offset[0], design.getMarkerY() + offset[1], design.getScale());
            }
            g.setGlobalAlpha(1);
            // Its number in the wave, and an arrow from the group it waits for
            g.setFill(Color.GRAY);
            g.setFont(Font.font("Monospaced", 11));
            g.fillText("#" + sandbox.groupNumber(design), design.getMarkerX() - 22, design.getMarkerY() - 12);
            EnemyDesign leader = design.getFollows();
            if (leader != null) {
                g.setStroke(Color.ORANGE);
                g.setLineWidth(1);
                g.setLineDashes(3, 4);
                g.strokeLine(leader.getMarkerX(), leader.getMarkerY(), design.getMarkerX(), design.getMarkerY());
                g.setLineDashes((double[]) null);
                double angle = Math.atan2(design.getMarkerY() - leader.getMarkerY(), design.getMarkerX() - leader.getMarkerX());
                double tipX = design.getMarkerX() - Math.cos(angle) * 14;
                double tipY = design.getMarkerY() - Math.sin(angle) * 14;
                g.strokeLine(tipX, tipY, tipX - Math.cos(angle - 0.5) * 8, tipY - Math.sin(angle - 0.5) * 8);
                g.strokeLine(tipX, tipY, tipX - Math.cos(angle + 0.5) * 8, tipY - Math.sin(angle + 0.5) * 8);
            }
        }
        if (selectedEnemy != null) {
            drawPath(g, selectedEnemy, PATH_SELECTED);
            drawRoute(g);
            // The point whose stop is being edited
            int shown = Math.min(selectedPoint, selectedEnemy.getWaypoints().size());
            double[] point = shown == 0
                    ? new double[]{selectedEnemy.getMarkerX(), selectedEnemy.getMarkerY()}
                    : selectedEnemy.getWaypoints().get(shown - 1);
            g.setStroke(Color.YELLOW);
            g.setLineWidth(1.5);
            g.strokeOval(point[0] - 7, point[1] - 7, 14, 14);
            // Spots the selected enemy's patterns fire from: the picked pattern's bright, the others faint
            for (ShotPhase other : selectedEnemy.getPhases()) {
                if (other.hasFromSpot()) {
                    boolean picked = other == phase();
                    g.setStroke(picked ? Color.CYAN : Color.CYAN.deriveColor(0, 1, 0.6, 0.5));
                    g.setLineWidth(picked ? 2 : 1);
                    double fx = other.getFromX(), fy = other.getFromY();
                    g.strokeLine(fx - 9, fy, fx + 9, fy);
                    g.strokeLine(fx, fy - 9, fx, fy + 9);
                    g.strokeOval(fx - 5, fy - 5, 10, 10);
                }
            }
            ShotPhase picked = phase();
            if (picked != null && picked.hasFromSpot()) {
                drawAimPreview(g, picked, picked.getFromX(), picked.getFromY());
            } else {
                drawAimPreview(g, picked, point[0], point[1]);
            }
            // When groups are stacked on its spot, say which one this is and how to get to the others
            List<EnemyDesign> stacked = sandbox.findEnemiesNear(
                    selectedEnemy.getMarkerX(), selectedEnemy.getMarkerY(), editWave);
            stacked.removeIf(d -> Math.hypot(d.getMarkerX() - selectedEnemy.getMarkerX(),
                    d.getMarkerY() - selectedEnemy.getMarkerY()) > 6);
            if (stacked.size() > 1) {
                double labelX = Math.max(4, Math.min(selectedEnemy.getMarkerX() - 60, canvas.getWidth() - 190));
                double labelY = Math.max(32, selectedEnemy.getMarkerY() + 32);
                g.setFill(Color.YELLOW);
                g.setFont(Font.font("Monospaced", 12));
                g.fillText((stacked.indexOf(selectedEnemy) + 1) + " of " + stacked.size() + " here, click again: next",
                        labelX, labelY);
            }
        }

        for (Enemy enemy : sandbox.getEnemies()) {
            if (enemy.isAppearing()) {
                ExterminationDraw.drawAppearing(g, enemy);
            } else {
                ExterminationDraw.drawEnemy(g, enemy);
                ExterminationDraw.drawEnemyHealth(g, enemy);
            }
        }
        ExterminationDraw.drawBossBar(g, sandbox);
        // A see-through preview of the enemy a click would place
        if (!pathMode && mouseX >= 0) {
            g.setGlobalAlpha(0.35);
            ClassicDraw.drawAlien(g, placingType, mouseX, mouseY);
            g.setGlobalAlpha(1);
        }

        g.setFill(Color.GRAY);
        g.setFont(Font.font("Monospaced", 13));
        g.fillText("EDITING WAVE " + (editWave + 1) + "    " + (pathMode ? "DRAW PATHS" : "PLACE ENEMIES"), 8, 18);

        ExterminationDraw.drawItems(g, sandbox, screen == Screen.SANDBOX);
        ExterminationDraw.drawEnemyBullets(g, sandbox);
        ExterminationDraw.drawBombs(g, sandbox);
        ExterminationDraw.drawDeaths(g, sandbox);
        ExterminationDraw.drawFlaks(g, sandbox);

        ExterminationDraw.drawPlayerShots(g, sandbox);
        drawShip(g);
        ExterminationDraw.drawRunHud(g, sandbox, screen == Screen.SANDBOX);

        if (pickingFollow || pickingUntil || pickingFromSpot) {
            g.setTextAlign(TextAlignment.CENTER);
            g.setFill(Color.ORANGE);
            g.setFont(Font.font("Monospaced", FontWeight.BOLD, 16));
            g.fillText(pickingFromSpot ? "Click where the bullets should come from" : pickingUntil ? "Click the group it keeps coming until" : "Click the group it should wait for", canvas.getWidth() / 2, 90);
            g.setTextAlign(TextAlignment.LEFT);
        }
        if (paused || sandbox.isLevelClear()) {
            g.setTextAlign(TextAlignment.CENTER);
            g.setFill(paused ? Color.ORANGE : Color.LIMEGREEN);
            g.setFont(Font.font("Monospaced", FontWeight.BOLD, 22));
            g.fillText(paused ? "PAUSED - press Enter to play" : "LEVEL CLEAR", canvas.getWidth() / 2, 60);
            g.setTextAlign(TextAlignment.LEFT);
        }
    }

    /**
     * A flight path: a line from the enemy's starting spot through each waypoint, with a dot on every
     * waypoint. A looping path also has a dashed line back to the start. When several enemies share the
     * path, the count is written next to the start.
     */
    private void drawPath(GraphicsContext g, EnemyDesign design, Color color) {
        List<double[]> points = design.getWaypoints();
        g.setStroke(color);
        g.setFill(color);
        g.setLineWidth(1.5);
        double lastX = design.getStartX();
        double lastY = design.getStartY();
        // The start: a circle where it appears, or a square on the edge where it flies in
        if (design.entersFromEdge()) {
            g.strokeRect(design.getMarkerX() - 5, design.getMarkerY() - 5, 10, 10);
        } else {
            g.strokeOval(lastX - 4, lastY - 4, 8, 8);
        }
        if (design.getCount() > 1 || design.getRepeats() > 0) {
            // x5 for a group of 5, x5 x4 when that batch is sent 4 times in all
            g.fillText("x" + design.getCount() + (design.getRepeats() > 0 ? " x" + (design.getRepeats() + 1) : ""),
                    design.getMarkerX() + 8, design.getMarkerY() + 14);
        }
        drawStop(g, design.getStopTime(0), design.getMarkerX(), design.getMarkerY());
        for (int i = 0; i < points.size(); i++) {
            double[] point = points.get(i);
            g.strokeLine(lastX, lastY, point[0], point[1]);
            g.fillOval(point[0] - 2, point[1] - 2, 4, 4);
            drawStop(g, design.getStopTime(i + 1), point[0], point[1]);
            lastX = point[0];
            lastY = point[1];
        }
        if (design.isLoop() && !points.isEmpty()) {
            g.setLineDashes(6, 6);
            g.strokeLine(lastX, lastY, design.getStartX(), design.getStartY());
            g.setLineDashes((double[]) null);
        }
    }

    /** A stop on a path: a ring around the point with how many seconds the enemy waits there. */
    /**
     * The selected boss attack's own movement path, in gold: from where the boss fights (the end of
     * its entry path) through each numbered point, with a dashed line back to point 1 when it loops.
     */
    private void drawRoute(GraphicsContext g) {
        ShotPhase attack = lead();
        if (attack == null || !selectedEnemy.isBoss() || attack.getMove() != BossMove.PATH) {
            return;
        }
        List<double[]> points = attack.getMovePath();
        List<double[]> entry = selectedEnemy.getWaypoints();
        double fromX = entry.isEmpty() ? selectedEnemy.getStartX() : entry.get(entry.size() - 1)[0];
        double fromY = entry.isEmpty() ? selectedEnemy.getStartY() : entry.get(entry.size() - 1)[1];
        Color gold = Color.web("#ffcc33");
        g.setStroke(gold);
        g.setFill(gold);
        g.setLineWidth(1.5);
        g.setFont(Font.font("Monospaced", 11));
        g.setLineDashes(2, 4);
        if (!points.isEmpty()) {
            g.strokeLine(fromX, fromY, points.get(0)[0], points.get(0)[1]);
        }
        g.setLineDashes((double[]) null);
        for (int i = 0; i < points.size(); i++) {
            double[] point = points.get(i);
            if (i > 0) {
                g.strokeLine(points.get(i - 1)[0], points.get(i - 1)[1], point[0], point[1]);
            }
            g.fillOval(point[0] - 4, point[1] - 4, 8, 8);
            g.fillText(String.valueOf(i + 1) + firesAtText(i + 1), point[0] + 6, point[1] + 14);
            drawStop(g, point[2], point[0], point[1]);
        }
        if (attack.isMoveLoop() && !attack.isMoveBounce() && points.size() > 1) {
            g.setLineDashes(6, 5);
            double[] last = points.get(points.size() - 1);
            g.strokeLine(last[0], last[1], points.get(0)[0], points.get(0)[1]);
            g.setLineDashes((double[]) null);
        }
        if (!points.isEmpty()) {
            double[] picked = points.get(Math.min(routePoint, points.size() - 1));
            g.setStroke(Color.YELLOW);
            g.strokeOval(picked[0] - 8, picked[1] - 8, 16, 16);
        }
        if (drawingRoute) {
            g.setFill(gold);
            g.setFont(Font.font("Monospaced", FontWeight.BOLD, 13));
            g.fillText("DRAWING ATTACK " + selectedEnemy.attackNumber(selectedPhase) + "'S PATH", 8, canvas.getHeight() - 10);
        }
    }

    /** For a point on a boss attack's path: the patterns that fire only there, like "  fires pattern 1 x3, pattern 2". */
    private String firesAtText(int point) {
        int start = selectedEnemy.attackStart(selectedPhase);
        List<String> firing = new java.util.ArrayList<>();
        for (int i = start; i < selectedEnemy.attackEnd(start); i++) {
            ShotPhase p = selectedEnemy.getPhases().get(i);
            if (p.getAtPoints().contains(point)) {
                firing.add("#" + (i + 1) + (p.getVolleys() > 0 ? " x" + p.getVolleys() : ""));
            }
        }
        return firing.isEmpty() ? "" : "  fires " + String.join(", ", firing);
    }

    private static void drawStop(GraphicsContext g, double seconds, double x, double y) {
        if (seconds <= 0) {
            return;
        }
        g.strokeOval(x - 5, y - 5, 10, 10);
        g.fillText(String.format(Locale.ROOT, "%.1fs", seconds), x + 8, y - 6);
    }

    private void drawShip(GraphicsContext g) {
        if (sandbox.isShipExploding()) {
            return; // it's blowing up; it comes back when the stop is over
        }
        if (sandbox.isOutOfLives() && screen != Screen.SANDBOX) {
            return; // the run is over (continue or game over screen), so the ship is gone
        }
        if (screen == Screen.RUN && runPhase == RunPhase.ENDED && runWon) {
            return; // it flew off after the last stage
        }
        double x = sandbox.getPlayerX();
        double y = sandbox.getPlayerY();
        boolean flyingOut = screen == Screen.RUN && runPhase == RunPhase.STAGE_CLEAR;
        if (flyingOut) {
            double since = CLEAR_TOTAL - runTimer;
            double centerX = canvas.getWidth() / 2;
            double bottomY = GameSettings.PLAYER_START_Y;
            if (since < CLEAR_GLIDE_END) {
                double k = since / CLEAR_GLIDE_END;
                k = k * k * (3 - 2 * k); // eases in and out
                x = clearShipX + (centerX - clearShipX) * k;
                y = clearShipY + (bottomY - clearShipY) * k;
            } else if (since < CLEAR_RECOIL_START) {
                x = centerX;
                y = bottomY;
            } else if (since < CLEAR_BOOST_START) {
                double k = (since - CLEAR_RECOIL_START) / (CLEAR_BOOST_START - CLEAR_RECOIL_START);
                x = centerX;
                y = bottomY + CLEAR_RECOIL * Math.sin(k * Math.PI / 2); // pulls back, slowing at the end
            } else {
                double k = Math.min(1, (since - CLEAR_BOOST_START) / (CLEAR_BOOST_END - CLEAR_BOOST_START));
                x = centerX;
                y = bottomY + CLEAR_RECOIL - (bottomY + CLEAR_RECOIL + 80) * k * k; // speeds up off the top
            }
        }
        double w = GameSettings.PLAYER_WIDTH;
        double h = GameSettings.PLAYER_HEIGHT;
        // Leans the way it's flying, easing in and out
        boolean flying = !flyingOut && (screen == Screen.RUN ? !runPaused : screen == Screen.SANDBOX && !paused);
        double target = flying ? axis(KeyCode.LEFT, KeyCode.RIGHT) : 0;
        shipLean += (target - shipLean) * 0.2;
        // Blinks see-through while it can't be hit
        boolean blink = sandbox.isInvincible() && (System.nanoTime() / 80_000_000) % 2 == 0;
        if (PLAYER_SHIP != null) {
            g.save();
            g.setGlobalAlpha(blink ? 0.35 : 1);
            g.setImageSmoothing(false); // keeps pixel art sharp
            g.translate(x, y);
            g.rotate(shipLean * SHIP_LEAN_ANGLE);
            g.scale(1 - SHIP_LEAN_SQUASH * Math.abs(shipLean), 1);
            double iw = PLAYER_SHIP.getWidth();
            double ih = PLAYER_SHIP.getHeight();
            // Engine flames go under the ship; the two engines are a couple of pictures apart so they don't flicker together
            long frame = System.nanoTime() / 1_000_000 / EXHAUST_FRAME_MS;
            for (int e = 0; e < EXHAUST_X.length; e++) {
                javafx.scene.image.Image flame = EXHAUST[(int) ((frame + e * 2) % EXHAUST.length)];
                if (flame != null) {
                    g.drawImage(flame, EXHAUST_X[e] - flame.getWidth() / 2 - iw / 2, EXHAUST_Y - ih / 2,
                            flame.getWidth(), flame.getHeight());
                }
            }
            g.drawImage(PLAYER_SHIP, -iw / 2, -ih / 2, iw, ih);
            g.restore();
        } else {
            g.setFill(blink ? Color.RED : SHIP);
            g.fillPolygon(new double[]{x, x + w / 2, x, x - w / 2},
                    new double[]{y - h / 2, y + h / 2, y + h / 4, y + h / 2}, 4);
        }
        if (sandbox.isFocused()) {
            // The graze zone: bullets that pass through this ring without touching the dot score points
            double gr = GameSettings.GRAZE_RADIUS;
            g.setStroke(Color.web("#ffffff", 0.25));
            g.setLineWidth(1);
            g.strokeOval(x - gr, y - gr, gr * 2, gr * 2);
            // The hitbox: a white dot with a red ring, so it shows up on any ship color
            double r = GameSettings.HITBOX_RADIUS;
            g.setFill(HITBOX);
            g.fillOval(x - r - 1.5, y - r - 1.5, r * 2 + 3, r * 2 + 3);
            g.setFill(Color.WHITE);
            g.fillOval(x - r, y - r, r * 2, r * 2);
        }
    }

    private void drawHud() {
        highScore = Math.max(highScore, game.getScore());
        scoreLabel.setText(String.format("Score: %05d", game.getScore()));
        bestLabel.setText(String.format("Best: %05d", highScore));
        livesLabel.setText("Lives: " + game.getLives());
        waveLabel.setText("Wave: " + game.getWave());
    }

}
