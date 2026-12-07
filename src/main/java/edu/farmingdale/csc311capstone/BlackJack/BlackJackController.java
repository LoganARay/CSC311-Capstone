package edu.farmingdale.csc311capstone.BlackJack;

import edu.farmingdale.csc311capstone.BlackJack.BlackJackMechanics.Card;
import edu.farmingdale.csc311capstone.BlackJack.BlackJackMechanics.Mode;
import edu.farmingdale.csc311capstone.BlackJack.BlackJackMechanics.Outcome;
import edu.farmingdale.csc311capstone.BlackJack.BlackJackMechanics.State;
import edu.farmingdale.csc311capstone.ArcadeRecords;
import edu.farmingdale.csc311capstone.CheatTerminal;
import edu.farmingdale.csc311capstone.CheatTerminal.Arrow;
import edu.farmingdale.csc311capstone.CrtTv;
import edu.farmingdale.csc311capstone.Database.HighScores;
import edu.farmingdale.csc311capstone.GameResult;
import edu.farmingdale.csc311capstone.SceneSwitcher;
import edu.farmingdale.csc311capstone.TerminalScreen;
import edu.farmingdale.csc311capstone.TvBootIntro;
import edu.farmingdale.csc311capstone.TvPowerOff;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.paint.Color;
import javafx.scene.paint.ImagePattern;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;

import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Blackjack at a candlelit table in a dark cabin, inside the same CRT TV as Snake.
 *
 * The look (inspired by Inscryption): the table is drawn on a small canvas at half the
 * screen's resolution, lit by the candle, its dark colors reduced to a few flat shades,
 * then doubled in size without smoothing, so everything is slightly pixelated.
 *
 * The rules are all in {@link BlackJackMechanics}; this class only draws and reads input.
 *
 * Keys: Left/Right (A/D) change the bet, Enter deals, H hits, S stands, D doubles,
 * Esc opens the menu. Everything can also be clicked.
 */
public class BlackJackController {

    // ------------------------------------------------------------------ look
    /** The table is drawn at 1/PIXEL_SIZE of the screen's resolution, then scaled up. */
    private static final int PIXEL_SIZE = 2;
    /** How much of the room you can see with no light on it (0-1). */
    private static final double AMBIENT = 0.05;
    /** Every color is mapped onto one black-red-orange-cream ramp in this many flat steps... */
    private static final int GRADE_STEPS = 18;
    /** ...keeping this much of the real color (0 = all orange, 1 = no grading). */
    private static final double KEEP_COLOR = 0.18;
    private static final int[] GRADE = makeGrade();

    // the slanted table: the flat tabletop is drawn at FLAT_W x FLAT_H, then tilted
    private static final int FLAT_W = 300;
    private static final int FLAT_H = 190;
    /** The table's far edge is this many times further away than its near edge. */
    private static final double FAR_DEPTH = 2.8;
    /** Half the table's width at the near edge, as a fraction of the screen's width. */
    private static final double NEAR_HALF_WIDTH = 0.75;
    /** The table's far edge sits this far down the screen (0-1). */
    private static final double HORIZON = 0.42;
    private static final int MAT_X = 50;
    private static final int MAT_Y = 26;
    private static final int MAT_W = 200;
    private static final int MAT_H = 96;
    private static final int DECK_X = 14;
    private static final int DECK_Y = 22;
    /** Where the hand lying on the table starts (flat tabletop pixels from the left). */
    private static final int HAND_U = 6;

    // your cards, held in a fan (low-res pixels)
    private static final double HELD_W = 100;
    private static final double HELD_H = 150;
    private static final double HELD_PIVOT = 100;   // the fan turns around a point this far below the screen
    private static final double HELD_REACH = 240;   // from that point to the top of a card
    /** The candle is drawn this big (low-res pixels); its 6 frames change every CANDLE_FRAME_MS. */
    private static final int CANDLE_SIZE = 64;
    private static final long CANDLE_FRAME_MS = 120;
    private static final long CHEST_FRAME_MS = 60;
    // the ending when you lose all your chips (times in ms)
    private static final long ENDING_LINE_MS = 1800;   // each of the dealer's two lines
    private static final long ENDING_SLAM_MS = 2200;   // the slam, start to static
    private static final long SLAM_RAISE_MS = 800;     // his hand rising out of the dark
    private static final long SLAM_DROP_MS = 140;      // ...and coming down
    private static final double MASK_RISE = 14;        // how far the mask rises before the slam (low-res pixels)
    /** Where on the lying hand the slam lands (tabletop pixels from its left; smaller = further left). */
    private static final double SLAM_U = 56;
    private static final double SLAM_LIFT = 70;        // how high it rises above your hand (low-res pixels)
    private static final long SHAKE_MS = 350;          // the screen shakes when it hits
    private static final double MUSIC_VOLUME = 0.45;
    private static final int MUSIC_TRACKS = 5;
    private static final double BEEP_VOLUME = 0.5;
    private static final long ENDING_STATIC_MS = 2500; // static at full strength
    private static final double SHOULDER_FROM_MIDDLE = 95;  // the dealer's shoulder, left of the mask...
    private static final double SHOULDER_ABOVE_TABLE = 50;  // ...and behind the table (low-res pixels)
    private static final double ARM_SLACK = 1.28;      // arm length vs. shoulder-to-wrist when it lands (more = bendier)
    private static final double WRIST_WIDTH = 52;      // the sleeve's width where it leaves hand-black.png
    /** Which way the fingers point in hand-black.png once it is mirrored (degrees, 0 = right, 90 = down). */
    private static final double FINGERS_DEG_MIRRORED = Math.toDegrees(Math.atan2(-0.81, -0.58));
    private static final int GRAVE_W = 456;            // one frame of graveyard.png
    private static final int GRAVE_FRAMES = 8;

    // winning Survival (times in ms)
    private static final String[] WIN_LINES = {"You're no fun.", "Leave.", "NOW."};
    private static final long[] WIN_LINE_MS = {1900, 1500, 2000};   // "NOW." stays up while he roars
    private static final long CANDLE_OUT_MS = 3600;    // blown out, then completely black for a few seconds
    private static final double CANDLE_DIE_MS = 300;   // the flame gutters out
    private static final double ROOM_DARKEN_MS = 450;
    private static final double DARK_ROOM = 0;         // what's left of the light in the dark (0 = pitch black)
    private static final double SMOKE_MS = 900;
    private static final double DOOR_WAIT_MS = 400;    // the door stays shut (unseen) this long,
    private static final double DOOR_OPEN_MS = 3200;   // ...opens slowly (with the sound),
    private static final double DOOR_HOLD_MS = 900;    // ...and stands open this long before you walk in
    private static final long WALK_MS = 3400;          // walking slowly into the light
    private static final double WALK_STEPS_PER_SECOND = 1.4;
    private static final long WHITE_MS = 1000;         // all white
    private static final long SKY_FADE_MS = 1800;      // white fading into the night sky
    private static final int DOOR_W = 96;              // one frame of door.png (4 frames: shut to open)
    private static final int DOOR_H = 90;
    private static final int DOOR_SCALE = 3;           // drawn this many times bigger, filling most of the view
    private static final int SKY_W = 360;              // one frame of night-sky.png
    private static final int SKY_H = 182;
    private static final int SKY_COLS = 11;
    private static final int SKY_FRAMES = 107;
    private static final long SKY_FRAME_MS = 75;       // the GIF was 30 ms a frame: this is 2.5 times slower
    private static final double CLOTH_VOLUME = 0.8;
    private static final double LETTER_MS = 55;        // the dealer's words appear a letter every this long...
    private static final double PUNCTUATION_PAUSE_MS = 220;   // ...pausing a little after . , ! ?
    private static final double VOICE_VOLUME = 0.6;
    private static final long GRAVE_FRAME_MS = 80;

    /** How far from the top the mode, round and bet buttons sit (full-size pixels). */
    private static final double TOP_Y = 12;
    /** The chest's 48x48 frames are drawn this many times bigger. */
    private static final int CHEST_SCALE = 2;
    /** The mask rises and sinks this many low-res pixels, once every BREATH_SECONDS. */
    private static final double BREATH_PIXELS = 3;
    private static final double BREATH_SECONDS = 4.5;
    /** How much the fire lights the dealer's mask (0 = invisible). */
    private static final double MASK_LIGHT = 0.12;
    /** How far (low-res pixels) your hand drops while SHIFT or the right mouse button is held. */
    private static final double LOWER_BY = 110;

    private static final Color CREAM = Color.web("#f6dcae");
    private static final Color DIM = Color.web("#a8683c");
    private static final Color FLAME = Color.web("#ff9a3c");
    private static final Color BLOOD = Color.web("#e0402a");
    private static final Color GOOD = Color.web("#ffd27a");

    // ------------------------------------------------------------------ timing (ms)
    private static final long DEAL_GAP_MS = 260;     // time between cards being dealt
    private static final long DEAL_MS = 220;         // how long a card takes to slide out
    private static final long FLIP_MS = 260;         // turning over the dealer's hidden card

    // ------------------------------------------------------------------ files
    private static final String GRAPHICS = "/edu/farmingdale/csc311capstone/BlackJackGraphics/";
    private static final String SOUNDS = "/edu/farmingdale/csc311capstone/BlackJackSounds/";
    private static final String FONT = "/edu/farmingdale/csc311capstone/SnakeFonts/PressStart2P-Regular.ttf";
    private static final int CARD_W = 50;
    private static final int CARD_H = 75;

    // Cards: "Pixel Cards" by jfredd (CC0). Everything else drawn for this project. See CREDITS.md.
    private static final Map<String, Image> IMAGES = new HashMap<>();
    private static final String PIXEL_FONT = loadPixelFont();

    @FXML private StackPane root;

    private CrtTv tv;
    private TvBootIntro intro;   // the TV powering on with the test card, when the game opens
    private boolean poweringOff; // Quit: the TV is switching off, then it's back to the menu
    private Canvas canvas;            // what's shown on the TV (full size)
    private Canvas low;               // the table, drawn at low resolution
    private int lw;                   // low-resolution width and height
    private int lh;
    private WritableImage snap;
    private WritableImage lit;
    private int[] pixels;
    private int horizon;              // the table's far edge (low-res y)
    private float[] candleLight;      // how much each low-res pixel is lit by the candle (0-1)
    private float[] roomLight;        // ... and by the light over the table and on your hand
    private float[] doorLight;        // ... and by the open door at the end of Survival
    private Canvas flat;              // the tabletop, flat, before it's tilted
    private WritableImage flatSnap;
    private int[] flatPixels;
    private int[] tableIndex;         // for each screen pixel, which flat pixel lands there (-1 = none)
    private int[] tablePixels;
    private WritableImage tableImage;
    private int hoveredCard = -1;     // the card in your hand under the mouse
    private boolean lowerHeld;        // SHIFT or the right mouse button is held
    private double handDown;          // 0 = hand up, 1 = lowered
    private boolean handPutDown;      // you lost the hand: your cards are put down until the next deal
    private final double[][] embers = new double[40][3];

    private BlackJackMechanics game;
    private Mode mode = Mode.CLASSIC;
    private int bet = 25;

    // high score (peak chips) for this mode, saved in the Azure database for signed-in players
    private GameResult.Player scorePlayer = GameResult.Player.guest();
    private int bestChips;       // saved best for this mode (0 = none yet, or a guest)
    private int submittedPeak;   // highest peak already sent, so each new peak is sent once

    // dev mode (EXTRA menu): every hand is dealt 21. Stays on until the code is typed again.
    private static final Arrow[] DEV_CODE = {Arrow.UP, Arrow.RIGHT, Arrow.DOWN, Arrow.DOWN, Arrow.DOWN};
    private static boolean devMode;
    private CheatTerminal terminal;     // the EXTRA terminal while it's open, else null
    private boolean cheatedRun;         // dev mode was on during this run: no high score is saved

    // run history for the Statistics tab (saved on this computer, like the other games)
    private BlackJackMechanics historyGame;   // the last run saved to the history, so each is saved once
    private long runStartedNs;
    private final Random random = new Random();
    private AudioClip[] cardSounds = new AudioClip[0];

    // cards on the table, with when they were dealt (for the sliding animation)
    private static final class ShownCard {
        final Card card;
        final long dealtAt;           // nanoTime when it starts sliding out of the deck
        boolean faceDown;
        long flipAt;                  // nanoTime when it turns over (0 = never)
        boolean soundPlayed;
        boolean flipSoundPlayed;

        ShownCard(Card card, boolean faceDown, long dealtAt) {
            this.card = card;
            this.faceDown = faceDown;
            this.dealtAt = dealtAt;
        }
    }

    private final List<ShownCard> dealerShown = new ArrayList<>();
    private final List<ShownCard> playerShown = new ArrayList<>();
    private long nextDealAt;          // nanoTime the next card may start sliding
    private long shotClockDeadline;   // Speed mode (0 = not running)
    private boolean gameOverStaticDone;   // the losing ending has started for this game
    private Ending ending = Ending.NONE;
    private long endingAt;                // nanoTime the current part of the ending started
    private boolean slamDone;             // his hand has hit the table
    private long maskRiseFrom;            // nanoTime the mask starts rising up
    private long shakeUntil;              // nanoTime the screen stops shaking
    private AudioClip slamSound;
    private AudioClip beepSound;          // hovering, moving the selection, selecting
    private AudioClip clothDown;          // lowering your hand
    private AudioClip clothUp;            // raising it again
    private AudioClip candleOutSound;     // the dealer blowing the candle out
    private AudioClip doorSound;          // the door unlocking and opening
    private AudioClip voiceSound;         // the dealer's voice, a blip per letter
    private AudioClip roarSound;          // his roar on "NOW."
    private boolean roarPlayed;
    private String speechId = "";         // the line he's saying now
    private long speechStart;             // nanoTime he started saying it
    private int speechShown;              // how many of its letters are showing
    private boolean doorSoundPlayed;
    private Color skyTop;             // colors just above and below the night sky picture
    private Color skyBottom;
    private boolean restartHovered;       // the mouse is on NEW GAME in the graveyard
    private MediaPlayer tableMusic;       // the table's music (paused during an ending)
    private MediaPlayer endMusic;         // the graveyard / night sky music
    private int track;                    // which of the table's tracks it is (0-4)
    private final List<String[]> barButtons = new ArrayList<>();   // {id, label} along the bottom
    private int barSelected;          // which of them arrows/WASD have picked
    private double betX = Double.NaN; // where the bet's button is now (it glides to its spot)
    private double betY;
    private String barSignature = ""; // the ids, so we notice when the buttons change
    private boolean chestOpen;        // C or the mouse is held on the chest
    private long chestChangedAt;      // nanoTime the chest last started opening or closing

    // ------------------------------------------------------------------ menus
    private record Choice(String label, String detail, Runnable action) { }

    private boolean menuOpen;
    private String menuTitle;
    private final List<Choice> choices = new ArrayList<>();
    private int selected;
    private final List<double[]> choiceBoxes = new ArrayList<>();   // where each choice was drawn
    private final Map<String, double[]> buttons = new HashMap<>();  // clickable words at the bottom

    private final AnimationTimer loop = new AnimationTimer() {
        @Override
        public void handle(long now) {
            tv.animate(now);
            runShotClock(now);
            drawFrame(now);
        }
    };

    @FXML
    private void initialize() {
        tv = new CrtTv(root);
        double sw = tv.screenWidth();
        double sh = tv.screenHeight();
        lw = (int) (sw / PIXEL_SIZE);
        lh = (int) (sh / PIXEL_SIZE);

        canvas = new Canvas(sw, sh);
        low = new Canvas(lw, lh);
        tv.screen().getChildren().add(canvas);
        snap = new WritableImage(lw, lh);
        lit = new WritableImage(lw, lh);
        pixels = new int[lw * lh];
        horizon = (int) (lh * HORIZON);
        flat = new Canvas(FLAT_W, FLAT_H);
        flatSnap = new WritableImage(FLAT_W, FLAT_H);
        flatPixels = new int[FLAT_W * FLAT_H];
        tablePixels = new int[lw * lh];
        tableImage = new WritableImage(lw, lh);
        makeTableMap();
        makeLightMaps();
        for (double[] m : embers) {
            m[0] = Math.random() * sw;
            m[1] = Math.random() * sh;
            m[2] = Math.random() * 10;
        }

        loadSounds();
        canvas.setOnMouseMoved(this::onMouseMoved);
        canvas.setOnMouseClicked(this::onMouseClicked);
        canvas.setOnMousePressed(e -> {
            if (ending != Ending.NONE) {
                return;
            }
            double[] lower = buttons.get("lower");
            if (e.getButton() == MouseButton.SECONDARY
                    || (!menuOpen && lower != null && inside(lower, e.getX(), e.getY()))) {
                setLower(true);
            } else if (!menuOpen && onChest(e.getX(), e.getY())) {
                setChest(true);
            }
        });
        canvas.setOnMouseReleased(e -> {
            setLower(false);
            setChest(false);
        });

        root.sceneProperty().addListener((obs, oldScene, scene) -> {
            if (scene != null) {
                attachTo(scene);
            }
        });

        newGame(Mode.CLASSIC);
        showStartMenu();
        // The TV powers on, shows the test card, then static clears to the start menu.
        intro = TvBootIntro.play(tv.screen(), -1, 0, 0, sw, sh,
                atPeak -> tv.staticBurst(300, 500, 700, atPeak, null),
                () -> playGameMusic(0));
        loop.start();
    }

    private void attachTo(Scene scene) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::onKey);
        scene.addEventFilter(KeyEvent.KEY_RELEASED, e -> {
            if (e.getCode() == KeyCode.SHIFT) {
                setLower(false);
            } else if (e.getCode() == KeyCode.C) {
                setChest(false);
            }
        });
        scene.windowProperty().addListener((obs, oldWin, win) -> {
            if (win == null) {
                saveRunIfLeft();
                intro.stop();
                loop.stop();
                tv.stop();
                stopMusic();
            }
        });
    }

    // ------------------------------------------------------------------ game actions

    private void newGame(Mode m) {
        mode = m;
        saveRunIfLeft();                  // switching modes in the middle of a run
        game = new BlackJackMechanics(m);
        runStartedNs = System.nanoTime();
        game.setDevMode(devMode);
        cheatedRun = devMode;
        dealerShown.clear();
        playerShown.clear();
        nextDealAt = 0;
        shotClockDeadline = 0;
        gameOverStaticDone = false;
        bet = clampBet(Math.max(game.minimumBet(), 25));
        loadBestChips();
    }

    // ------------------------------------------------------------------ high scores (Azure database)

    /** dbo.player column holding the best peak chips for each mode. */
    static String highScoreColumn(Mode m) {
        // The same list the leaderboard reads, so saving and ranking always use the same column.
        return HighScores.ArcadeMode.forRun("blackjack", m.name()).column();
    }

    /** Looks up the signed-in player's best for the mode just started. */
    private void loadBestChips() {
        BlackJackMechanics started = game;
        scorePlayer = ArcadeRecords.currentPlayer();
        bestChips = 0;
        submittedPeak = game.peakChips();   // the starting chips aren't a score
        HighScores.best(scorePlayer, highScoreColumn(started.mode())).whenComplete((best, failure) -> {
            if (failure != null) {
                System.err.println("Couldn't load the Blackjack high score: " + failure.getMessage());
                return;
            }
            Platform.runLater(() -> {
                if (game == started) {
                    bestChips = Math.max(bestChips, best);
                }
            });
        });
    }

    /** A run that was played but not finished (left or switched modes) goes in the history as abandoned. */
    private void saveRunIfLeft() {
        if (game != null && historyGame != game && game.roundsCompleted() > 0 && !game.isGameFinished()) {
            saveRun(GameResult.Outcome.ABANDONED);
        }
    }

    /**
     * Saves this run to the history shown on the Statistics tab. Its score is the most chips held,
     * the same as the leaderboard. Dev mode runs aren't saved.
     */
    private void saveRun(GameResult.Outcome outcome) {
        historyGame = game;
        if (cheatedRun) {
            return;
        }
        java.time.Duration played = java.time.Duration.ofNanos(Math.max(0, System.nanoTime() - runStartedNs));
        GameResult run = new GameResult(java.util.UUID.randomUUID(), ArcadeRecords.currentPlayer(), "blackjack",
                "Blackjack", game.mode().displayName(), game.peakChips(), 1,
                outcome == GameResult.Outcome.VICTORY ? 1 : 0, outcome, played, java.time.Instant.now());
        ArcadeRecords.save(run).exceptionally(failure -> {
            System.err.println("Couldn't save the Blackjack run to the history: " + failure.getMessage());
            return null;
        });
    }

    /** After each hand: a new peak above the starting chips goes to the database; a finished run goes in the history. */
    private void recordPeak() {
        if (game.isGameFinished() && historyGame != game) {
            saveRun(game.state() == State.WON ? GameResult.Outcome.VICTORY : GameResult.Outcome.DEFEAT);
        }
        if (cheatedRun) {
            return;                       // dev mode wins don't count
        }
        int peak = game.peakChips();
        if (peak <= submittedPeak) {
            return;
        }
        submittedPeak = peak;
        bestChips = Math.max(bestChips, peak);
        BlackJackMechanics current = game;
        HighScores.submit(scorePlayer, highScoreColumn(current.mode()), peak).whenComplete((best, failure) -> {
            if (failure != null) {
                System.err.println("Couldn't save the Blackjack high score: " + failure.getMessage());
                return;
            }
            Platform.runLater(() -> {
                if (game == current) {
                    bestChips = Math.max(bestChips, best);
                }
            });
        });
    }

    /** Keeps a bet between the table minimum and the chips you have (you can't bet more than that). */
    private int clampBet(int b) {
        return Math.max(game.minimumBet(), Math.min(game.chips(), b));
    }

    private boolean canBet() {
        return game.state() == State.BETTING || game.state() == State.ROUND_OVER;
    }

    /** True while cards are still sliding or turning over: the player waits for the dealer. */
    private boolean dealing(long now) {
        return now < nextDealAt + DEAL_MS * 1_000_000L;
    }

    private void deal() {
        if (bet > game.chips()) {
            return;                     // never bet more than you have
        }
        try {
            game.deal(bet);
        } catch (IllegalArgumentException | IllegalStateException e) {
            return;
        }
        syncCards(System.nanoTime(), true);
        recordPeak();   // a natural blackjack settles the hand right away
    }

    private void hit() {
        if (game.state() == State.PLAYER_TURN) {
            game.hit();
            afterAction();
        }
    }

    private void stand() {
        if (game.state() == State.PLAYER_TURN) {
            game.stand();
            afterAction();
        }
    }

    private void doubleDown() {
        if (game.canDoubleDown()) {
            game.doubleDown();
            afterAction();
        }
    }

    private void afterAction() {
        shotClockDeadline = 0;
        syncCards(System.nanoTime(), false);
        recordPeak();
    }

    /** Speed mode: a fresh shot clock for each decision, once the cards have landed. */
    private void runShotClock(long now) {
        if (!game.usesShotClock() || game.state() != State.PLAYER_TURN || menuOpen || dealing(now)) {
            if (game.state() != State.PLAYER_TURN) {
                shotClockDeadline = 0;
            }
            return;
        }
        if (shotClockDeadline == 0) {
            shotClockDeadline = now + (long) (game.turnSeconds() * 1e9);
        } else if (now >= shotClockDeadline) {
            shotClockDeadline = 0;
            game.timeExpired();
            afterAction();
        }
    }

    /**
     * Lines up what's drawn with the game's hands: new cards get dealt one after another,
     * and the dealer's hidden card turns over before he draws more.
     */
    private void syncCards(long now, boolean newRound) {
        if (newRound) {
            dealerShown.clear();
            playerShown.clear();
            nextDealAt = now;
        }
        nextDealAt = Math.max(nextDealAt, now);
        List<Card> player = game.playerHand().cards();
        List<Card> dealer = game.dealerHand().cards();

        if (newRound && player.size() >= 2 && dealer.size() >= 2) {
            // The usual order: you, dealer, you, dealer (his second card face down).
            addCard(playerShown, player.get(0), false);
            addCard(dealerShown, dealer.get(0), false);
            addCard(playerShown, player.get(1), false);
            addCard(dealerShown, dealer.get(1), true);
        }
        for (int i = playerShown.size(); i < player.size(); i++) {
            addCard(playerShown, player.get(i), false);
        }
        if (dealerShown.size() >= 2 && dealerShown.get(1).faceDown && !game.isDealerHoleCardHidden()) {
            dealerShown.get(1).flipAt = nextDealAt;          // turn over the hidden card
            nextDealAt += FLIP_MS * 1_000_000L;
        }
        for (int i = dealerShown.size(); i < dealer.size(); i++) {
            addCard(dealerShown, dealer.get(i), false);
        }
    }

    private void addCard(List<ShownCard> hand, Card card, boolean holeCard) {
        boolean faceDown = holeCard && game.isDealerHoleCardHidden();
        hand.add(new ShownCard(card, faceDown, nextDealAt));
        nextDealAt += DEAL_GAP_MS * 1_000_000L;
    }

    /** Quit: the TV switches off, stays dark for a moment, then it's back to the arcade menu. */
    private void quitToMainMenu() {
        if (poweringOff) {
            return;
        }
        poweringOff = true;
        stopMusic();
        loop.stop();                     // the table freezes as the picture goes
        // in the dark screen: the snake, as if it was the one at the table
        TvPowerOff.play(tv.screen(), -1, 0, 0, tv.screenWidth(), tv.screenHeight(),
                TvPowerOff.snakeReflection(tv.screenWidth(), tv.screenHeight()), () -> {
            tv.stop();
            SceneSwitcher.showMenu(root);
        });
    }

    // ------------------------------------------------------------------ menus

    /** The first screen: pick a mode (or quit). */
    private void showStartMenu() {
        showStartMenu(mode.ordinal());
    }

    private void showStartMenu(int startAt) {
        List<Choice> list = new ArrayList<>();
        for (Mode m : Mode.values()) {
            list.add(new Choice(m.displayName(), m.description(), () -> {
                closeMenu();
                tv.staticBurst(150, 150, 400, () -> newGame(m), null);
            }));
        }
        list.add(new Choice("Extra", "Secrets?", this::openTerminal));
        list.add(new Choice("Quit", "Back to the arcade.", this::quitToMainMenu));
        openMenu("BLACKJACK", list, startAt);
    }

    // ------------------------------------------------------------------ EXTRA: the cheat terminal

    /** EXTRA: a terminal pops up for typing a cheat code with the arrow keys. */
    private void openTerminal() {
        terminal = new CheatTerminal(devMode, "DEV MODE ACTIVATED", "DEV MODE OFF", DEV_CODE);
    }

    /** Esc: back to the start menu, with EXTRA still highlighted. */
    private void closeTerminal() {
        terminal = null;
        showStartMenu(Mode.values().length);
    }

    private void onTerminalKey(KeyCode k) {
        Arrow arrow = switch (k) {
            case UP -> Arrow.UP;
            case RIGHT -> Arrow.RIGHT;
            case DOWN -> Arrow.DOWN;
            case LEFT -> Arrow.LEFT;
            default -> null;
        };
        if (arrow != null) {
            beep();
            CheatTerminal.Result result = terminal.press(arrow);
            if (result == CheatTerminal.Result.TURNED_ON || result == CheatTerminal.Result.TURNED_OFF) {
                devMode = terminal.isOn();
                game.setDevMode(devMode);
                cheatedRun |= devMode;
            }
        } else if (k == KeyCode.BACK_SPACE) {
            terminal.erase();
        } else if (k == KeyCode.ESCAPE) {
            beep();
            closeTerminal();
        }
    }

    /** Esc during a game. */
    private void showPauseMenu() {
        List<Choice> list = new ArrayList<>();
        list.add(new Choice("Continue", "Back to the table.", this::closeMenu));
        list.add(new Choice("New Game", "Start over with fresh chips.", () -> {
            closeMenu();
            newGame(mode);
        }));
        list.add(new Choice("Change Mode", "Pick a different way to play.", this::showStartMenu));
        list.add(new Choice("Quit", "Back to the arcade.", this::quitToMainMenu));
        openMenu("PAUSED", list, 0);
    }

    private void openMenu(String title, List<Choice> list, int startAt) {
        menuOpen = true;
        menuTitle = title;
        choices.clear();
        choices.addAll(list);
        selected = Math.max(0, Math.min(startAt, list.size() - 1));
    }

    private void closeMenu() {
        menuOpen = false;
        shotClockDeadline = 0;   // the clock starts fresh after a pause
    }

    // ------------------------------------------------------------------ input

    private void onKey(KeyEvent e) {
        e.consume();
        if (poweringOff) {
            return;                     // the TV is switching off
        }
        if (intro != null && intro.isRunning()) {
            intro.skip();               // any key skips the test card
            return;
        }
        if (ending != Ending.NONE) {
            if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.SPACE) {
                leaveGraveyard();
            }
            return;                     // no menu, no way out but NEW GAME
        }
        if (terminal != null) {
            onTerminalKey(e.getCode());
            return;
        }
        if (e.getCode() == KeyCode.SHIFT) {
            setLower(true);             // (held keys repeat; setLower only reacts to a change)
            return;
        }
        if (e.getCode() == KeyCode.C) {
            setChest(true);
            return;
        }
        if (tv.isStaticRunning()) {
            return;
        }
        KeyCode k = e.getCode();
        if (menuOpen) {
            switch (k) {
                case UP, W -> {
                    selected = Math.floorMod(selected - 1, choices.size());
                    beep();
                }
                case DOWN, S -> {
                    selected = Math.floorMod(selected + 1, choices.size());
                    beep();
                }
                case ENTER, SPACE -> {
                    beep();
                    choices.get(selected).action().run();
                }
                case ESCAPE -> {
                    if ("PAUSED".equals(menuTitle)) {
                        closeMenu();
                    }
                }
                default -> { }
            }
            return;
        }
        if (k == KeyCode.ESCAPE) {
            showPauseMenu();
            return;
        }
        if (dealing(System.nanoTime())) {
            return;                                   // wait for the cards to land
        }
        switch (k) {
            case LEFT, A -> {
                barSelected = Math.floorMod(barSelected - 1, Math.max(1, barButtons.size()));
                beep();
            }
            case RIGHT, D -> {
                barSelected = Math.floorMod(barSelected + 1, Math.max(1, barButtons.size()));
                beep();
            }
            case UP, W -> {
                if (canBet()) {
                    bet = clampBet(bet + 25);     // quick way to raise the bet
                    beep();
                }
            }
            case DOWN, S -> {
                if (canBet()) {
                    bet = clampBet(bet - 25);
                    beep();
                }
            }
            case ENTER, SPACE -> {
                if (barSelected < barButtons.size()) {
                    pressButton(barButtons.get(barSelected)[0]);
                }
            }
            case H -> hit();
            default -> { }
        }
    }

    private void onMouseMoved(MouseEvent e) {
        if (!menuOpen) {
            hoveredCard = heldCardAt(e.getX() / PIXEL_SIZE, e.getY() / PIXEL_SIZE);
            if (endScreen()) {
                double[] restart = buttons.get("restart");
                boolean on = restart != null && inside(restart, e.getX(), e.getY());
                if (on && !restartHovered) {
                    beep();
                }
                restartHovered = on;
                return;
            }
            if (ending != Ending.NONE) {
                return;
            }
            for (int i = 0; i < barButtons.size(); i++) {
                double[] box = buttons.get(barButtons.get(i)[0]);
                if (box != null && inside(box, e.getX(), e.getY()) && barSelected != i) {
                    barSelected = i;
                    beep();
                }
            }
            return;
        }
        for (int i = 0; i < choiceBoxes.size(); i++) {
            if (inside(choiceBoxes.get(i), e.getX(), e.getY()) && selected != i) {
                selected = i;
                beep();
            }
        }
    }

    private void onMouseClicked(MouseEvent e) {
        if (terminal != null || poweringOff) {
            return;                     // the terminal is keyboard only
        }
        if (e.getButton() == MouseButton.SECONDARY || tv.isStaticRunning()) {
            return;
        }
        if (ending != Ending.NONE) {
            double[] restart = buttons.get("restart");
            if (restart != null && inside(restart, e.getX(), e.getY())) {
                leaveGraveyard();
            }
            return;
        }
        if (menuOpen) {
            for (int i = 0; i < choiceBoxes.size() && i < choices.size(); i++) {
                if (inside(choiceBoxes.get(i), e.getX(), e.getY())) {
                    beep();
                    choices.get(i).action().run();
                    return;
                }
            }
            return;
        }
        if (dealing(System.nanoTime())) {
            return;
        }
        for (Map.Entry<String, double[]> b : buttons.entrySet()) {
            if (inside(b.getValue(), e.getX(), e.getY())) {
                pressButton(b.getKey());
                return;
            }
        }
    }

    /** Which card in your hand is at this low-res point (-1 for none): the one whose angle is closest. */
    private int heldCardAt(double x, double y) {
        int n = playerShown.size();
        double py = lh + HELD_PIVOT + handDown * LOWER_BY;
        double reach = Math.hypot(x - lw / 2.0, py - y);
        if (n == 0 || reach > HELD_REACH || reach < HELD_REACH - HELD_H) {
            return -1;
        }
        double angle = Math.toDegrees(Math.atan2(x - lw / 2.0, py - y));
        double step = heldStep(n);
        int best = -1;
        double bestDiff = 14;
        for (int i = n - 1; i >= 0; i--) {                // the cards on top first
            double diff = Math.abs(angle - (i - (n - 1) / 2.0) * step);
            if (diff < bestDiff - 3) {
                best = i;
                bestDiff = diff;
            }
        }
        return best;
    }

    private static boolean inside(double[] box, double x, double y) {
        return x >= box[0] && x <= box[0] + box[2] && y >= box[1] && y <= box[1] + box[3];
    }

    // ------------------------------------------------------------------ drawing

    private void drawFrame(long now) {
        double flicker = 0.88 + 0.12 * Math.random() * Math.random();   // candle flames aren't steady

        updatePutDown(now);
        double target = lowerHeld || handPutDown ? 1 : 0;   // ease the hand down / back up
        handDown += (target - handDown) * (handPutDown && !lowerHeld ? 0.12 : 0.25);
        if (ending == Ending.DOOR || ending == Ending.WALK) {
            drawDoorScene(now);         // just the door, in the dark
        } else {
            drawFlatTable(now);
            tiltTable();
            drawScene(now);
        }
        lightAndGrade(flicker);

        GraphicsContext g = canvas.getGraphicsContext2D();
        g.setImageSmoothing(false);
        g.setFill(Color.BLACK);
        g.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        double sx = 0;
        double sy = 0;
        if (now < shakeUntil) {                          // the slam shakes everything
            sx = (Math.random() * 2 - 1) * 4 * PIXEL_SIZE;
            sy = (Math.random() * 2 - 1) * 4 * PIXEL_SIZE;
        }
        if (ending == Ending.WALK) {
            drawWalk(g, now);           // walking into the light
        } else {
            g.drawImage(lit, sx, sy, lw * PIXEL_SIZE, lh * PIXEL_SIZE);
        }

        if (candleLevel(now) > 0.5) {
            drawGlows(g, now, flicker); // the candle's glow and the embers, over the darkness
        }
        drawSmoke(g, now);
        buttons.clear();
        if (ending == Ending.GRAVEYARD) {
            drawGraveyard(g, now);
        } else if (ending == Ending.WHITE) {
            g.setFill(Color.WHITE);
            g.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        } else if (ending == Ending.SKY) {
            drawSky(g, now);
        } else if (ending == Ending.WIN_TALKING) {
            drawWinText(g, now);
        } else if (ending != Ending.NONE) {
            drawEndingText(g, now);
        } else if (menuOpen && terminal != null) {
            TerminalScreen.draw(g, terminal, canvas.getWidth(), canvas.getHeight(), pixelFont(16), now);
        } else if (menuOpen) {
            drawMenu(g);
        } else {
            drawTableText(g, now);
        }
        runEnding(now);
    }

    // ------------------------------------------------------------------ losing everything

    /**
     * When you run out of chips (in any mode): the dealer says "No more chips." then "You lose.",
     * his black hand comes out of the darkness and slams down on the hand lying on the table
     * (the music cuts out), the TV fills with static, and you're left in a graveyard, with its
     * own music, until you press NEW GAME.
     */
    private enum Ending {
        NONE,
        TALKING, SLAM, STATIC, GRAVEYARD,                    // you lost everything
        WIN_TALKING, CANDLE_OUT, DOOR, WALK, WHITE, SKY      // you won Survival
    }

    /** The screens at the very end, which you can only leave with NEW GAME. */
    private boolean endScreen() {
        return ending == Ending.GRAVEYARD || ending == Ending.SKY;
    }

    private void runEnding(long now) {
        if (ending == Ending.NONE && !menuOpen && !dealing(now) && game.state() == State.GAME_OVER
                && !gameOverStaticDone) {
            gameOverStaticDone = true;
            ending = Ending.TALKING;
            pauseTableMusic();
            endingAt = now;
            maskRiseFrom = now + ENDING_LINE_MS * 1_000_000L;   // he starts rising on "You lose."
            lowerHeld = false;
            setChest(false);
        }
        if (ending == Ending.NONE && !menuOpen && !dealing(now) && game.state() == State.WON
                && !gameOverStaticDone) {
            startWinEnding(now);                          // you won Survival: he wants you gone
        }
        long ms = (now - endingAt) / 1_000_000L;
        runWinEnding(now, ms);
        if (ending == Ending.TALKING && ms >= 2 * ENDING_LINE_MS) {
            ending = Ending.SLAM;
            endingAt = now;
            slamDone = false;
        } else if (ending == Ending.SLAM && !slamDone && ms >= SLAM_RAISE_MS + SLAM_DROP_MS) {
            slamDone = true;                              // it hits the table
            if (slamSound != null) {
                slamSound.play(1.0);
            }
            shakeUntil = now + SHAKE_MS * 1_000_000L;
        } else if (ending == Ending.SLAM && ms >= ENDING_SLAM_MS) {
            ending = Ending.STATIC;
            endingAt = now;
            tv.staticBurst(300, ENDING_STATIC_MS, 600, () -> {
                ending = Ending.GRAVEYARD;
                playGameOverMusic();
            }, null);
        }
    }

    // ------------------------------------------------------------------ winning Survival

    /*
     * When you reach the Survival goal: the dealer says "You're no fun.", "Leave.", "NOW.",
     * blows the candle out (darkness), a door opens behind him with a bright light, you walk
     * slowly into it until everything is white, and that fades into a night sky (with the
     * graveyard's music) until you press NEW GAME.
     */

    /** Moves the win ending along: at most one step per frame, so each part gets its full time. */
    private void runWinEnding(long now, long ms) {
        if (ending == Ending.WIN_TALKING && !roarPlayed && ms >= WIN_LINE_MS[0] + WIN_LINE_MS[1]) {
            roarPlayed = true;                            // "NOW." - with a roar
            if (roarSound != null) {
                roarSound.play(1.0);
            }
        }
        if (ending == Ending.WIN_TALKING && ms >= winTalkMs()) {
            ending = Ending.CANDLE_OUT;
            endingAt = now;
            if (candleOutSound != null) {
                candleOutSound.play(1.0);
            }
        } else if (ending == Ending.CANDLE_OUT && ms >= CANDLE_OUT_MS) {
            ending = Ending.DOOR;
            endingAt = now;
            doorSoundPlayed = false;
        } else if (ending == Ending.DOOR && !doorSoundPlayed && ms >= DOOR_WAIT_MS) {
            doorSoundPlayed = true;                       // it starts to open
            if (doorSound != null) {
                doorSound.play(1.0);
            }
        } else if (ending == Ending.DOOR && ms >= DOOR_WAIT_MS + DOOR_OPEN_MS + DOOR_HOLD_MS) {
            ending = Ending.WALK;
            endingAt = now;
        } else if (ending == Ending.WALK && ms >= WALK_MS) {
            ending = Ending.WHITE;
            endingAt = now;
        } else if (ending == Ending.WHITE && ms >= WHITE_MS) {
            ending = Ending.SKY;
            endingAt = now;
            playGameOverMusic();
        }
    }

    private void startWinEnding(long now) {
        gameOverStaticDone = true;
        roarPlayed = false;
        pauseTableMusic();
        ending = Ending.WIN_TALKING;
        endingAt = now;
        lowerHeld = false;
        setChest(false);
        shotClockDeadline = 0;
    }

    private static long winTalkMs() {
        long total = 0;
        for (long t : WIN_LINE_MS) {
            total += t;
        }
        return total;
    }

    /** "You're no fun." "Leave." "NOW." - the last one big, and shaking. */
    private void drawWinText(GraphicsContext g, long now) {
        long ms = (now - endingAt) / 1_000_000L;
        int line = 0;
        long until = WIN_LINE_MS[0];
        while (line < WIN_LINES.length - 1 && ms >= until) {
            line++;
            until += WIN_LINE_MS[line];
        }
        boolean last = line == WIN_LINES.length - 1;
        g.setFont(pixelFont(last ? 40 : 24));
        g.setTextAlign(TextAlignment.CENTER);
        double shake = last ? (Math.random() * 2 - 1) * 3 * PIXEL_SIZE : (Math.random() < 0.2 ? PIXEL_SIZE : 0);
        // "NOW." gets no voice blips: just the roar
        speak(g, "win" + line, WIN_LINES[line], canvas.getWidth() / 2 + shake, (dealerY() + 64) * PIXEL_SIZE, BLOOD, !last);
    }

    /** How bright the candle is: 1 normally; once he blows it out it gutters and dies. */
    private double candleLevel(long now) {
        if (ending.ordinal() < Ending.CANDLE_OUT.ordinal()) {
            return 1;
        }
        if (ending != Ending.CANDLE_OUT) {
            return 0;
        }
        double ms = (now - endingAt) / 1e6;
        if (ms > CANDLE_DIE_MS) {
            return 0;
        }
        return (1 - ms / CANDLE_DIE_MS) * (0.5 + 0.5 * Math.random());   // a last flicker
    }

    /** How much of the room's light is left (the candle lit it): fades to almost nothing. */
    private double roomLevel(long now) {
        if (ending.ordinal() < Ending.CANDLE_OUT.ordinal()) {
            return 1;
        }
        double ms = ending == Ending.CANDLE_OUT ? (now - endingAt) / 1e6 : 1e9;
        return Math.max(DARK_ROOM, 1 - ms / ROOM_DARKEN_MS);
    }

    /** 0-1: how far open the door is (0 while it's still shut in the dark). */
    private double doorOpen(long now) {
        if (ending == Ending.DOOR) {
            double ms = (now - endingAt) / 1e6;
            return Math.max(0, Math.min(1, (ms - DOOR_WAIT_MS) / DOOR_OPEN_MS));
        }
        return ending == Ending.WALK ? 1 : 0;
    }

    /** How strong the light through the door is: grows as it opens, and as you walk toward it. */
    private double doorLevel(long now) {
        double open = doorOpen(now);
        if (ending == Ending.WALK) {
            double p = (now - endingAt) / (WALK_MS * 1e6);
            return 1 + 1.5 * p;
        }
        return open;
    }

    /**
     * After the dark: the table is gone, and a door stands right in front of you, alone in the
     * black. Four frames from shut to open, with bright light behind it. It's only lit by its
     * own light, so it can't be seen until it starts to open.
     */
    private void drawDoorScene(long now) {
        GraphicsContext g = low.getGraphicsContext2D();
        g.setImageSmoothing(false);
        g.setFill(Color.BLACK);
        g.fillRect(0, 0, lw, lh);
        Image door = image("props/door.png");
        double open = doorOpen(now);
        int frame = (int) Math.min(3, Math.floor(open * 4));
        double w = DOOR_W * DOOR_SCALE;
        double h = DOOR_H * DOOR_SCALE;
        double x = Math.round(doorX() - w / 2);
        double y = doorBase() - h;
        if (open > 0) {
            g.drawImage(image("props/door-light.png"), x, y, w, h);
        }
        g.drawImage(door, frame * DOOR_W, 0, DOOR_W, DOOR_H, x, y, w, h);
    }

    private int doorX() { return lw / 2; }                                  // right in front of you
    private int doorBase() { return (int) (lh / 2.0 + DOOR_H * DOOR_SCALE / 2.0); }   // its bottom

    /** Walking into the light: the view moves toward the door and swells, bobbing with each step, then turns white. */
    private void drawWalk(GraphicsContext g, long now) {
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        double p = Math.min(1, (now - endingAt) / (WALK_MS * 1e6));
        double zoom = 1 + 5 * p * p;
        double steps = now / 1e9 * 2 * Math.PI * WALK_STEPS_PER_SECOND;
        double bob = Math.sin(steps) * 4 * PIXEL_SIZE * (1 - p);
        double dx = doorX() * PIXEL_SIZE;
        double dy = (doorBase() - DOOR_H * DOOR_SCALE / 2.0) * PIXEL_SIZE;
        double toX = dx + (w / 2 - dx) * Math.min(1, p * 1.5);   // the door comes to the middle of the view
        double toY = dy + (h / 2 - dy) * Math.min(1, p * 1.5);
        g.drawImage(lit, toX - dx * zoom, toY - dy * zoom + bob, lw * PIXEL_SIZE * zoom, lh * PIXEL_SIZE * zoom);
        double white = Math.max(0, Math.min(1, (p - 0.35) / 0.65));
        g.setFill(Color.rgb(255, 255, 255, Math.pow(white, 1.5)));
        g.fillRect(0, 0, w, h);
    }

    /** A thin wisp of smoke from the wick after the candle goes out. */
    private void drawSmoke(GraphicsContext g, long now) {
        if (ending != Ending.CANDLE_OUT) {
            return;
        }
        double ms = (now - endingAt) / 1e6;
        if (ms < CANDLE_DIE_MS || ms > CANDLE_DIE_MS + SMOKE_MS) {
            return;
        }
        double life = (ms - CANDLE_DIE_MS) / SMOKE_MS;
        int s = PIXEL_SIZE;
        double baseX = candleX() * s;
        double baseY = (candleBase() - CANDLE_SIZE + 9 * 2) * s;
        for (int i = 0; i < 8; i++) {
            double rise = (life * 60 + i * 6) % 60;           // low-res pixels above the wick
            double sway = Math.sin(rise / 9 + i) * 3;
            double alpha = 0.35 * (1 - rise / 60) * (1 - life);
            g.setFill(Color.rgb(150, 140, 130, Math.max(0, alpha)));
            g.fillRect(Math.floor(baseX / s + sway) * s, Math.floor(baseY / s - rise) * s, s, s);
        }
    }

    /** The night sky (107 frames, 11 to a row in night-sky.png), played slowly, fading in from white, and NEW GAME. */
    private void drawSky(GraphicsContext g, long now) {
        Image sheet = image("night-sky.png");
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        int frame = (int) (now / (SKY_FRAME_MS * 1_000_000L) % SKY_FRAMES);
        double sx = (frame % SKY_COLS) * SKY_W;
        double sy = (frame / SKY_COLS) * SKY_H;
        // the whole picture fits across the screen; above and below it, its own top and bottom colors carry on
        double k = Math.min(w / SKY_W, h / SKY_H);
        double top = (h - SKY_H * k) / 2;
        if (skyTop == null) {
            skyTop = sheet.getPixelReader().getColor(SKY_W / 2, 0);
            skyBottom = sheet.getPixelReader().getColor(SKY_W / 2, SKY_H - 1);
        }
        g.setFill(skyTop);
        g.fillRect(0, 0, w, top + 1);
        g.setFill(skyBottom);
        g.fillRect(0, top + SKY_H * k - 1, w, h);
        g.setImageSmoothing(false);
        g.drawImage(sheet, sx, sy, SKY_W, SKY_H, (w - SKY_W * k) / 2, top, SKY_W * k, SKY_H * k);
        double fade = 1 - Math.min(1, (now - endingAt) / (SKY_FADE_MS * 1e6));
        if (fade > 0) {
            g.setFill(Color.rgb(255, 255, 255, fade));
            g.fillRect(0, 0, w, h);
        }
        String label = "NEW GAME";
        double bw = fancyWidth(label);
        double[] box = fancyButton(g, label, w - 12 - bw, h - 18 - 19 * 2, 2, CREAM);
        buttons.put("restart", box);
    }

    /** What the dealer says as you lose: one line, then the other. */
    private void drawEndingText(GraphicsContext g, long now) {
        if (ending != Ending.TALKING) {
            return;
        }
        long ms = (now - endingAt) / 1_000_000L;
        String line = ms < ENDING_LINE_MS ? "No more chips." : "You lose.";
        g.setFont(pixelFont(24));
        g.setTextAlign(TextAlignment.CENTER);
        double shake = Math.random() < 0.2 ? PIXEL_SIZE : 0;     // his voice trembles
        speak(g, "lose" + line, line, canvas.getWidth() / 2 + shake, (dealerY() + 64) * PIXEL_SIZE, BLOOD);
    }

    /**
     * The dealer's black hand (flipped): it comes out of the darkness beside his mask, rises
     * above the hand lying on the table, then drops straight down onto it. The hand keeps the
     * same angle the whole time (so it doesn't spin), and its arm bends at the elbow on the way
     * back to his shoulder, which is beside the mask, so the mask is never covered.
     */
    private void drawSlam(GraphicsContext g, long now) {
        long ms = ending == Ending.SLAM ? (now - endingAt) / 1_000_000L : Long.MAX_VALUE;
        double[] target = toScreen(HAND_U + SLAM_U, FLAT_H - 46);   // on the back of the hand lying on the table
        double shoulderX = lw / 2.0 - SHOULDER_FROM_MIDDLE;      // the mask's right side (your left)
        double shoulderY = horizon - SHOULDER_ABOVE_TABLE;
        double angle = Math.toDegrees(Math.atan2(target[1] - shoulderY, target[0] - shoulderX));
        double dx = Math.cos(Math.toRadians(angle));
        double dy = Math.sin(Math.toRadians(angle));
        double aboveX = target[0];
        double aboveY = target[1] - SLAM_LIFT;             // raised, ready to come down

        double x;
        double y;
        double size;
        if (ms < SLAM_RAISE_MS) {                          // out of the dark beside the mask, up over your hand
            double p = ms / (double) SLAM_RAISE_MS;
            double ease = p * p * (3 - 2 * p);
            double startX = shoulderX + dx * 30;
            double startY = shoulderY + dy * 30;
            x = startX + (aboveX - startX) * ease;
            y = startY + (aboveY - startY) * ease;
            size = 0.8 + 0.45 * ease;
        } else if (ms < SLAM_RAISE_MS + SLAM_DROP_MS) {    // straight down, fast
            double p = (ms - SLAM_RAISE_MS) / (double) SLAM_DROP_MS;
            double ease = p * p;
            x = aboveX;
            y = aboveY + (target[1] - aboveY) * ease;
            size = 1.25 + 0.2 * ease;
        } else {                                           // pressed down on the table
            x = target[0];
            y = target[1];
            size = 1.45;
        }
        double turn = angle - FINGERS_DEG_MIRRORED;

        // the arm: wrist -> elbow -> shoulder, a fixed length, so it bends more the closer the hand is
        double[] wrist = handPoint(0, x, y, size, turn);
        double[] wristAtEnd = handPoint(0, target[0], target[1], 1.45, turn);
        double armLength = ARM_SLACK * Math.hypot(shoulderX - wristAtEnd[0], shoulderY - wristAtEnd[1]);
        double d = Math.min(Math.hypot(shoulderX - wrist[0], shoulderY - wrist[1]), armLength * 0.999);
        double bend = Math.sqrt(Math.max(0, armLength * armLength / 4 - d * d / 4));
        double midX = (wrist[0] + shoulderX) / 2;
        double midY = (wrist[1] + shoulderY) / 2;
        double px = -(shoulderY - wrist[1]);               // sideways from the wrist-shoulder line...
        double py = shoulderX - wrist[0];
        double len = Math.max(1e-6, Math.hypot(px, py));
        if (px > 0) {                                      // ...always out to the left, away from the mask
            px = -px;
            py = -py;
        }
        double elbowX = midX + px / len * bend;
        double elbowY = midY + py / len * bend;
        double cuff = WRIST_WIDTH * size;
        g.setFill(Color.BLACK);
        limb(g, wrist[0], wrist[1], elbowX, elbowY, cuff, cuff * 0.85);
        limb(g, elbowX, elbowY, shoulderX, shoulderY, cuff * 0.85, cuff * 0.7);
        g.fillOval(elbowX - cuff * 0.425, elbowY - cuff * 0.425, cuff * 0.85, cuff * 0.85);

        // the hand itself, flipped, on top of the end of the arm
        Image hand = image("props/hand-black.png");
        g.save();
        g.translate(x, y);
        g.rotate(turn);
        g.scale(-size, size);
        g.drawImage(hand, -hand.getWidth() / 2, -hand.getHeight() / 2);
        g.restore();

        // the mask always stays in front of the arm
        g.save();
        g.beginPath();
        g.rect(0, 0, lw, horizon);
        g.clip();
        drawMask(g, now);
        g.restore();
    }

    /**
     * Where the middle of the sleeve's cut end (bottom edge of hand-black.png, x 1-53) lands
     * once the hand is flipped, turned and placed at (x, y). The offset says how far along the
     * cut to go (0 = middle).
     */
    private static double[] handPoint(double offset, double x, double y, double size, double turn) {
        double hx = -(27 + offset - 42);                   // flipped
        double hy = 72 - 36.5;
        double r = Math.toRadians(turn);
        return new double[] {
                x + size * (hx * Math.cos(r) - hy * Math.sin(r)),
                y + size * (hx * Math.sin(r) + hy * Math.cos(r))};
    }

    /** A straight, tapering piece of arm from (ax, ay) to (bx, by). */
    private static void limb(GraphicsContext g, double ax, double ay, double bx, double by, double wa, double wb) {
        double len = Math.max(1e-6, Math.hypot(bx - ax, by - ay));
        double nx = -(by - ay) / len;
        double ny = (bx - ax) / len;
        g.fillPolygon(
                new double[] {ax + nx * wa / 2, bx + nx * wb / 2, bx - nx * wb / 2, ax - nx * wa / 2},
                new double[] {ay + ny * wa / 2, by + ny * wb / 2, by - ny * wb / 2, ay - ny * wa / 2}, 4);
    }

    /** The graveyard (8 frames side by side in graveyard.png), filling the screen, and NEW GAME. */
    private void drawGraveyard(GraphicsContext g, long now) {
        Image sheet = image("graveyard.png");
        double fw = GRAVE_W;
        double fh = sheet.getHeight();
        int frame = (int) (now / (GRAVE_FRAME_MS * 1_000_000L) % GRAVE_FRAMES);
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        double k = Math.max(w / fw, h / fh);               // cover the whole screen
        g.setImageSmoothing(false);
        g.drawImage(sheet, frame * fw, 0, fw, fh, (w - fw * k) / 2, (h - fh * k) / 2, fw * k, fh * k);

        String label = "NEW GAME";
        double bw = fancyWidth(label);
        double[] box = fancyButton(g, label, w - 12 - bw, h - 18 - 19 * 2, 2, CREAM);
        buttons.put("restart", box);
    }

    /** NEW GAME in the graveyard or under the night sky: static, and you're back at the table with fresh chips. */
    private void leaveGraveyard() {
        if (!endScreen() || tv.isStaticRunning()) {
            return;
        }
        beep();
        tv.staticBurst(200, 400, 600, () -> {
            ending = Ending.NONE;
            newGame(mode);
            stopEndMusic();
            resumeTableMusic();
        }, null);
    }

    // ---- layout (low-resolution pixels)

    private int candleX() { return lw - 100; }      // the middle of the candle
    private int chestX() { return lw - 60; }       // the middle of the chest
    private int chestBase() { return lh - 22; }    // where the chest sits on the table
    private int candleBase() { return horizon + 90; }
    private int dealerX() { return lw / 2 - 75; }
    private int dealerY() { return horizon - 104; }

    // ---- the tabletop, drawn flat (as if from straight above)

    /** Wood, the dealer's mat, the deck, the dealer's cards and your bet, on the flat tabletop. */
    private void drawFlatTable(long now) {
        GraphicsContext g = flat.getGraphicsContext2D();
        g.setImageSmoothing(false);

        Image table = image("table.png");
        g.setFill(new ImagePattern(table, 0, 0, table.getWidth(), table.getHeight(), false));
        g.fillRect(0, 0, FLAT_W, FLAT_H);
        g.setFill(Color.web("#1c0c06"));                       // the far edge
        g.fillRect(0, 0, FLAT_W, 2);

        // the dealer's mat, where his cards go
        Image mat = prop("mat.png");
        if (mat != null) {
            g.drawImage(mat, MAT_X, MAT_Y, MAT_W, MAT_H);
        } else {
            drawMat(g);
        }

        // the deck, a little stack of card backs
        for (int i = 3; i >= 0; i--) {
            g.drawImage(cardBack(), DECK_X + i, DECK_Y - i);
        }

        drawDealerRow(g, now);

        // a hand lying on the table at the left, its arm coming in from off the screen
        Image hand = image("props/hand.png");
        g.drawImage(hand, HAND_U, FLAT_H - hand.getHeight());

    }

    /** A plain mat with an orange border (used when there's no mat.png). */
    private void drawMat(GraphicsContext g) {
        g.setFill(Color.web("#3a1a0e"));
        g.fillRect(MAT_X, MAT_Y, MAT_W, MAT_H);
        g.setFill(Color.web("#c0662c"));
        g.fillRect(MAT_X, MAT_Y, MAT_W, 2);
        g.fillRect(MAT_X, MAT_Y + MAT_H - 2, MAT_W, 2);
        g.fillRect(MAT_X, MAT_Y, 2, MAT_H);
        g.fillRect(MAT_X + MAT_W - 2, MAT_Y, 2, MAT_H);
        g.setFill(Color.web("#7a3416"));
        g.fillRect(MAT_X + 5, MAT_Y + 5, MAT_W - 10, 1);
        g.fillRect(MAT_X + 5, MAT_Y + MAT_H - 6, MAT_W - 10, 1);
        g.fillRect(MAT_X + 5, MAT_Y + 5, 1, MAT_H - 10);
        g.fillRect(MAT_X + MAT_W - 6, MAT_Y + 5, 1, MAT_H - 10);
    }

    /** The dealer's cards on his mat, each sliding out of the deck when it's dealt. */
    private void drawDealerRow(GraphicsContext g, long now) {
        int n = dealerShown.size();
        if (n == 0) {
            return;
        }
        double room = MAT_W - 16;
        double gap = n == 1 ? 0 : Math.min(6, (room - n * CARD_W) / (n - 1));
        double total = n * CARD_W + (n - 1) * gap;
        double startX = FLAT_W / 2.0 - total / 2;
        double rowY = MAT_Y + 10;

        for (int i = 0; i < n; i++) {
            ShownCard c = dealerShown.get(i);
            if (now < c.dealtAt) {
                continue;
            }
            if (!c.soundPlayed) {
                c.soundPlayed = true;
                playCardSound();
            }
            double t = Math.min(1, (now - c.dealtAt) / (DEAL_MS * 1e6));
            double ease = 1 - Math.pow(1 - t, 3);
            double x = DECK_X + (startX + i * (CARD_W + gap) - DECK_X) * ease;
            double y = DECK_Y + (rowY - DECK_Y) * ease;

            boolean showFace = !c.faceDown;
            double widthScale = 1;
            if (c.flipAt != 0 && now >= c.flipAt) {
                double f = Math.min(1, (now - c.flipAt) / (FLIP_MS * 1e6));
                widthScale = Math.abs(Math.cos(Math.PI * f));
                showFace = f >= 0.5;
                if (!c.flipSoundPlayed) {
                    c.flipSoundPlayed = true;
                    playCardSound();
                }
                if (f >= 1) {
                    c.faceDown = false;
                }
            }
            Image img = showFace ? cardFace(c.card) : cardBack();
            double w = CARD_W * widthScale;
            g.drawImage(img, Math.round(x + (CARD_W - w) / 2), Math.round(y), Math.max(1, Math.round(w)), CARD_H);
        }
    }

    /**
     * Tilts the flat tabletop so you look down it at a slant: rows further away get squashed
     * and narrower. Which flat pixel lands on which screen pixel is worked out once (makeTableMap).
     */
    private void tiltTable() {
        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.BLACK);
        flat.snapshot(params, flatSnap);
        flatSnap.getPixelReader().getPixels(0, 0, FLAT_W, FLAT_H, PixelFormat.getIntArgbInstance(), flatPixels, 0, FLAT_W);
        for (int i = 0; i < tablePixels.length; i++) {
            int idx = tableIndex[i];
            tablePixels[i] = idx < 0 ? 0 : flatPixels[idx];
        }
        tableImage.getPixelWriter().setPixels(0, 0, lw, lh, PixelFormat.getIntArgbInstance(), tablePixels, 0, lw);
    }

    private void makeTableMap() {
        tableIndex = new int[lw * lh];
        java.util.Arrays.fill(tableIndex, -1);
        double nearHalf = lw * NEAR_HALF_WIDTH;
        for (int y = horizon; y < lh; y++) {
            double t = (y - horizon) / (double) (lh - horizon);
            double z = 1 / (1 / FAR_DEPTH + t * (1 - 1 / FAR_DEPTH));
            int v = (int) ((FAR_DEPTH - z) / (FAR_DEPTH - 1) * FLAT_H);
            if (v >= FLAT_H) {
                continue;
            }
            double half = nearHalf / z;
            for (int x = 0; x < lw; x++) {
                double u = FLAT_W / 2.0 + (x - lw / 2.0) / half * (FLAT_W / 2.0);
                if (u >= 0 && u < FLAT_W) {
                    tableIndex[y * lw + x] = v * FLAT_W + (int) u;
                }
            }
        }
    }

    /** Where a point on the flat tabletop ends up on the screen (low-resolution pixels). */
    private double[] toScreen(double u, double v) {
        double z = FAR_DEPTH - v / FLAT_H * (FAR_DEPTH - 1);
        double t = (1 / z - 1 / FAR_DEPTH) / (1 - 1 / FAR_DEPTH);
        double y = horizon + t * (lh - horizon);
        double x = lw / 2.0 + (u - FLAT_W / 2.0) / (FLAT_W / 2.0) * (lw * NEAR_HALF_WIDTH / z);
        return new double[] {x, y};
    }

    // ---- the whole scene, at low resolution

    private void drawScene(long now) {
        GraphicsContext g = low.getGraphicsContext2D();
        g.setImageSmoothing(false);
        g.setFill(Color.BLACK);
        g.fillRect(0, 0, lw, lh);

        // the dealer: a mask in the dark, barely lit by the candle (see makeLightMaps)
        drawMask(g, now);
        g.drawImage(tableImage, 0, 0);

        Image skull = image("props/skull.png");
        standing(g, skull, 80, horizon + 46, skull.getHeight() * 2);
        standing(g, image("props/bottle-1.png"), lw - 117, horizon + 64, 52);
        standing(g, image("props/bottle-2.png"), lw - 81, horizon + 58, 52);

        // the candle: 6 frames side by side in candle.png, drawn twice their size
        Image candle = image("props/candle.png");
        int frame = (int) (now / (CANDLE_FRAME_MS * 1_000_000L) % 6);
        int cs = CANDLE_SIZE;
        if (candleLevel(now) > 0) {
            g.drawImage(candle, frame * 32, 0, 32, 32, candleX() - cs / 2.0, candleBase() - cs, cs, cs);
        } else {                                           // blown out: just the candle, no flame (rows 0-8 are the flame)
            int k = cs / 32;
            g.drawImage(candle, 0, 9, 32, 23, candleX() - cs / 2.0, candleBase() - cs + 9 * k, cs, 23 * k);
        }

        drawChest(g, now);
        drawCountPlaques(g, now);
        drawHeldCards(g, now);
        if (ending == Ending.SLAM || ending == Ending.STATIC) {
            drawSlam(g, now);
        }
    }

    /**
     * Your chips are kept in a chest beside you. Hold C (or hold the mouse on it) and it opens
     * to show how much you have; let go and it slams shut. chest.png has two rows of 48x48
     * frames: closing (6 frames) and opening (10 frames).
     */
    private void drawChest(GraphicsContext g, long now) {
        int frames = (int) ((now - chestChangedAt) / (CHEST_FRAME_MS * 1_000_000L));
        int col = chestOpen ? Math.min(9, frames) : Math.min(5, frames);
        int row = chestOpen ? 1 : 0;
        int k = CHEST_SCALE;
        g.drawImage(image("props/chest.png"), col * 48, row * 48, 48, 48,
                chestX() - 24 * k, chestBase() - 41 * k, 48 * k, 48 * k);
    }

    /** True once the chest's lid is fully open (so the money shows). */
    private boolean chestShowsMoney(long now) {
        return chestOpen && (now - chestChangedAt) / (CHEST_FRAME_MS * 1_000_000L) >= 6;
    }

    /**
     * After every hand (win, lose or push) you put your cards down once the dealer's cards are
     * out, which shows both totals on the table: that's how you see what happened. They come
     * back up with the next deal. When you've lost everything, they stay down through the
     * dealer's last words and his hand slamming the table.
     */
    private void updatePutDown(long now) {
        boolean handOver = game.state() == State.ROUND_OVER || game.state() == State.GAME_OVER
                || game.state() == State.WON;
        boolean atTable = ending == Ending.NONE || ending == Ending.TALKING || ending == Ending.SLAM
                || ending == Ending.STATIC || ending == Ending.WIN_TALKING || ending == Ending.CANDLE_OUT;
        boolean down = handOver && atTable && !dealing(now);
        if (down != handPutDown) {
            handPutDown = down;
            AudioClip cloth = down ? clothDown : clothUp;
            if (cloth != null && !lowerHeld && ending == Ending.NONE) {   // no rustle over the endings
                cloth.play(CLOTH_VOLUME);
            }
        }
    }

    /** Lowers or raises your hand, with a rustle of cloth when it changes. */
    private void setLower(boolean down) {
        if (down != lowerHeld) {
            lowerHeld = down;
            AudioClip cloth = down ? clothDown : clothUp;
            if (cloth != null && !handPutDown) {      // cards put down after a loss: the hand doesn't move
                cloth.play(CLOTH_VOLUME);
            }
        }
    }

    private void setChest(boolean open) {
        if (open != chestOpen) {
            chestOpen = open;
            chestChangedAt = System.nanoTime();
            if (open) {
                playCardSound();
            }
        }
    }

    private boolean onChest(double x, double y) {
        int s = PIXEL_SIZE;
        int k = CHEST_SCALE;
        return x >= (chestX() - 18 * k) * s && x <= (chestX() + 18 * k) * s
                && y >= (chestBase() - 28 * k) * s && y <= chestBase() * s;
    }

    /**
     * The dealer's mask. He breathes: it rises and sinks slowly. When you've lost everything he
     * slowly rises up a little before his hand comes down. The light stays where it is, so the
     * mask moves through it (a bit darker as it rises away from the fire).
     */
    private void drawMask(GraphicsContext g, long now) {
        Image mask = image("props/mask.png");
        double breath = Math.sin(now / 1e9 * 2 * Math.PI / BREATH_SECONDS);
        g.drawImage(mask, Math.round(lw / 2.0 - mask.getWidth() / 2),
                horizon + 6 - mask.getHeight() + Math.round(breath * BREATH_PIXELS - maskRise(now)));
    }

    /** How far the mask has risen (low-res pixels): 0 normally, up to MASK_RISE once you've lost. */
    private double maskRise(long now) {
        boolean losing = ending == Ending.TALKING || ending == Ending.SLAM || ending == Ending.STATIC;
        if (!losing || now < maskRiseFrom) {
            return 0;
        }
        double p = Math.min(1, (now - maskRiseFrom) / ((ENDING_LINE_MS + SLAM_RAISE_MS) * 1e6));
        return MASK_RISE * p * p * (3 - 2 * p);
    }

    /** Draws a picture standing on the table: bottom-centered at (x, y), this many pixels tall. */
    private static void standing(GraphicsContext g, Image img, double x, double y, double height) {
        double w = img.getWidth() * height / img.getHeight();
        g.drawImage(img, Math.round(x - w / 2), Math.round(y - height), Math.round(w), height);
    }

    /** Your cards, held up in a fan in front of you; the one under the mouse lifts a little. */
    private void drawHeldCards(GraphicsContext g, long now) {
        int n = playerShown.size();
        if (n == 0 || now < playerShown.get(0).dealtAt) {
            return;
        }
        double down = handDown * LOWER_BY;                 // held key: your hand drops out of the way
        Color skin = Color.web("#4a2c1c");
        g.setFill(skin);                                   // your palm, behind the cards
        g.fillOval(lw / 2.0 - 78, lh - 46 + down, 150, 120);

        double step = heldStep(n);
        for (int i = 0; i < n; i++) {
            ShownCard c = playerShown.get(i);
            if (now < c.dealtAt) {
                continue;
            }
            if (!c.soundPlayed) {
                c.soundPlayed = true;
                playCardSound();
            }
            double t = Math.min(1, (now - c.dealtAt) / (DEAL_MS * 1.4e6));
            double rise = (1 - (1 - Math.pow(1 - t, 3))) * 220;   // slides up into your hand
            double lift = i == hoveredCard ? 10 : 0;
            double angle = (i - (n - 1) / 2.0) * step;

            g.save();
            g.translate(lw / 2.0, lh + HELD_PIVOT + down);
            g.rotate(angle);
            g.drawImage(cardFace(c.card), -HELD_W / 2.0, -HELD_REACH + rise - lift, HELD_W, HELD_H);
            g.restore();
        }

        g.save();                                          // your thumb, in front
        Image thumb = prop("thumb.png");
        if (thumb != null) {
            // thumb.png points left; turned 30 degrees it reaches up-left onto the cards
            double tw = thumb.getWidth() * 2;
            double th = thumb.getHeight() * 2;
            g.translate(lw / 2.0 + 58, lh - 2 + down);
            g.rotate(30);
            g.drawImage(thumb, -tw, -th * 0.6, tw, th);
        } else {
            g.translate(lw / 2.0 + 40, lh - 30 + down);
            g.rotate(-28);
            g.setFill(skin);
            g.fillRoundRect(-13, -26, 26, 60, 18, 18);
            g.setFill(Color.web("#5a3420"));
            g.fillRect(-8, -30, 7, 3);
        }
        g.restore();
    }

    /** Degrees between the fanned cards in your hand. */
    private static double heldStep(int n) {
        return n <= 1 ? 0 : Math.min(11, 44.0 / (n - 1));
    }

    /**
     * Lighting and the Inscryption look, pixel by pixel: everything is lit by the candle and
     * the pools of light, then every color is mapped onto one black-red-orange-cream ramp
     * (in flat steps), with a little of the real color left so red and black suits still differ.
     */
    private void lightAndGrade(double flicker) {
        long now = System.nanoTime();
        double candle = candleLevel(now) * flicker;
        double room = roomLevel(now);
        double door = doorLevel(now);
        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.BLACK);
        low.snapshot(params, snap);
        snap.getPixelReader().getPixels(0, 0, lw, lh, PixelFormat.getIntArgbInstance(), pixels, 0, lw);

        for (int i = 0; i < pixels.length; i++) {
            int p = pixels[i];
            double c = candleLight[i] * candle;
            double light = Math.min(1.2, (AMBIENT + roomLight[i]) * room + c + doorLight[i] * door);
            double r = ((p >> 16) & 0xFF) * light;
            double gr = ((p >> 8) & 0xFF) * light;
            double b = (p & 0xFF) * light;
            int lum = clamp(0.3 * r + 0.59 * gr + 0.11 * b);
            int ramp = GRADE[lum];
            r = ((ramp >> 16) & 0xFF) * (1 - KEEP_COLOR) + r * KEEP_COLOR;
            gr = ((ramp >> 8) & 0xFF) * (1 - KEEP_COLOR) + gr * KEEP_COLOR;
            b = (ramp & 0xFF) * (1 - KEEP_COLOR) + b * KEEP_COLOR;
            pixels[i] = 0xFF000000 | clamp(r) << 16 | clamp(gr) << 8 | clamp(b);
        }
        lit.getPixelWriter().setPixels(0, 0, lw, lh, PixelFormat.getIntArgbInstance(), pixels, 0, lw);
    }

    /** The color ramp, as brightness (0-255) → color, in GRADE_STEPS flat steps. */
    private static int[] makeGrade() {
        double[] at = {0, 0.07, 0.18, 0.32, 0.47, 0.62, 0.76, 0.88, 1};
        String[] hex = {"000000", "140403", "330b05", "6e1c07", "a83c0c", "d9681c", "eea24e", "f6d08e", "fff1d2"};
        int[] lut = new int[256];
        for (int v = 0; v < 256; v++) {
            double x = Math.round(v / 255.0 * GRADE_STEPS) / (double) GRADE_STEPS;
            int k = 0;
            while (k < at.length - 2 && x > at[k + 1]) {
                k++;
            }
            double f = (x - at[k]) / (at[k + 1] - at[k]);
            int a = Integer.parseInt(hex[k], 16);
            int b = Integer.parseInt(hex[k + 1], 16);
            int r = (int) (((a >> 16) & 0xFF) + f * (((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)));
            int g = (int) (((a >> 8) & 0xFF) + f * (((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)));
            int bl = (int) ((a & 0xFF) + f * ((b & 0xFF) - (a & 0xFF)));
            lut[v] = r << 16 | g << 8 | bl;
        }
        return lut;
    }

    private static int clamp(double v) {
        return (int) Math.max(0, Math.min(255, v));
    }

    /** How strongly each low-res pixel is lit by the candle, and by the other light. Worked out once. */
    private void makeLightMaps() {
        candleLight = new float[lw * lh];
        roomLight = new float[lw * lh];
        doorLight = new float[lw * lh];
        double doorCx = doorX();
        double doorCy = doorBase() - DOOR_H * DOOR_SCALE / 2.0;
        double cx = candleX();
        double cy = candleBase() - CANDLE_SIZE + 8;           // the flame
        for (int y = 0; y < lh; y++) {
            for (int x = 0; x < lw; x++) {
                double candle = falloff(Math.hypot(x - cx, y - cy), lw * 0.55, 1.5) * (y < horizon ? 0.4 : 0.85);
                double pool = falloff(Math.hypot((x - lw / 2.0) * 0.7, y - (horizon + 45)), lw * 0.42, 1.4) * 0.85;
                double hand = falloff(Math.hypot((x - lw / 2.0) * 0.8, y - (lh + 40)), lh * 0.8, 1.3) * 0.75
                        + falloff(Math.hypot(x - lw * 0.15, y - lh * 0.78), lw * 0.3, 1.2) * 0.4;   // the hand on the table
                // just enough light from the fire to make out the dealer's mask
                double mask = falloff(Math.hypot(x - lw / 2.0, y - (horizon - 50)), lw * 0.18, 1.3) * MASK_LIGHT;
                candleLight[y * lw + x] = (float) (candle + mask);
                // the lights hang over the table, so they barely reach the dealer behind it
                // (things standing on the table, like the skull and bottles, still get lit)
                double behind = y < horizon ? Math.min(1, Math.max(0.08, (Math.abs(x - lw / 2.0) - 55) / 30)) : 1;
                roomLight[y * lw + x] = (float) ((pool + hand) * behind);
                // light pouring out of the open door (strongest in the doorway itself)
                doorLight[y * lw + x] = (float) (1.15 * falloff(Math.hypot(x - doorCx, (y - doorCy) * 0.8), lw * 0.75, 1.3));
            }
        }
    }

    private static double falloff(double distance, double reach, double sharpness) {
        return Math.pow(Math.max(0, 1 - distance / reach), sharpness);
    }

    // ---- on top of the darkness, at full size

    /** The glow around the candle and drifting embers, drawn bright over the darkness. */
    private void drawGlows(GraphicsContext g, long now, double flicker) {
        int s = PIXEL_SIZE;
        // a soft halo around the candle's flame
        double fx = candleX() * s;
        double fy = (candleBase() - CANDLE_SIZE + 8) * s;
        g.setFill(Color.rgb(255, 150, 50, 0.10 * flicker));
        g.fillOval(fx - 24 * s, fy - 24 * s, 48 * s, 48 * s);

        // embers drifting up through the light
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        for (double[] m : embers) {
            m[1] -= 0.25;
            m[0] += Math.sin(now / 1e9 + m[2]) * 0.3;
            if (m[1] < 0) {
                m[1] = h;
                m[0] = Math.random() * w;
            }
            double glow = 0.35 + 0.45 * Math.abs(Math.sin(now / 4e8 + m[2]));
            g.setFill(Color.rgb(255, 140, 50, glow));
            g.fillRect(Math.floor(m[0] / s) * s, Math.floor(m[1] / s) * s, s, s);
        }
    }

    /** The prompt or result, hand values, chips, the bet and the keys. */
    private void drawTableText(GraphicsContext g, long now) {
        int s = PIXEL_SIZE;
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        boolean landed = !dealing(now);

        // your chips, shown inside the chest while it's open
        g.setFont(pixelFont(16));
        g.setTextAlign(TextAlignment.CENTER);
        if (chestShowsMoney(now)) {
            shadow(g, "$" + game.chips(), chestX() * s, (chestBase() - 22 * CHEST_SCALE) * s + 6, GOOD);
        } else if (!chestOpen) {
            shadow(g, "HOLD C", chestX() * s, (chestBase() - 26 * CHEST_SCALE) * s, DIM);
        }

        // dark strip at the bottom so the buttons read over your cards
        g.setFill(new javafx.scene.paint.LinearGradient(0, 0, 0, 1, true, javafx.scene.paint.CycleMethod.NO_CYCLE,
                new javafx.scene.paint.Stop(0, Color.TRANSPARENT), new javafx.scene.paint.Stop(1, Color.rgb(0, 0, 0, 0.85))));
        g.fillRect(0, h - 80, w, 80);

        // top left: the mode and the round (and the goal in Survival), each on its own button
        double tx = 12;
        tx += fancyButton(g, mode.displayName().toUpperCase(), tx, TOP_Y, 0, CREAM)[2] + 10;
        tx += fancyButton(g, "ROUND " + (game.roundsCompleted() + 1), tx, TOP_Y, 0, CREAM)[2] + 10;
        if (mode == Mode.SURVIVAL) {
            tx += fancyButton(g, "GOAL $" + BlackJackMechanics.SURVIVAL_TARGET, tx, TOP_Y, 0, FLAME)[2] + 10;
        }
        if (bestChips > 0) {
            tx += fancyButton(g, "BEST $" + bestChips, tx, TOP_Y, 0, GOOD)[2] + 10;
        }
        if (devMode) {
            fancyButton(g, "DEV MODE", 12, TOP_Y + 19 * 2 + 12, 0, BLOOD);   // second row, under the mode
        }
        // top right: the shot clock in Speed mode (under where the bet goes)
        if (game.usesShotClock() && game.state() == State.PLAYER_TURN && shotClockDeadline != 0) {
            double left = Math.max(0, (shotClockDeadline - now) / 1e9);
            String time = String.format("TIME %.1f", left);
            fancyButton(g, time, w - 12 - fancyWidth(time), TOP_Y + 19 * 2 + 12, 0, left < 3 ? BLOOD : FLAME);
        }

        // how the hand went: no result text, your cards go down to show both totals,
        // and the dealer says something about it
        g.setTextAlign(TextAlignment.CENTER);
        boolean result = landed && game.state() != State.PLAYER_TURN && game.state() != State.BETTING;
        if (result) {
            String quip = dealerLine();
            if (quip != null) {
                double shake = Math.random() < 0.15 ? s : 0;   // his voice trembles
                g.setFont(pixelFont(16));
                speak(g, "quip" + game.roundsCompleted() + game.state(), quip, w / 2 + shake,
                        (dealerY() + 64) * s, Color.web("#d8b48a"));
            }
        } else if (landed && game.state() == State.BETTING) {
            g.setFont(pixelFont(24));
            shadow(g, "PLACE YOUR BET.", w / 2, 104, FLAME);
            g.setFont(pixelFont(16));
        }

        if (landed) {
            updateButtonBar();
        }
        drawButtonBar(g, h - 18);
        drawBet(g, landed);

        // bottom left: hold to lower your hand (same as holding SHIFT)
        if (!playerShown.isEmpty()) {
            double[] box = fancyButton(g, "", 12, h - 18 - 19 * 2, lowerHeld ? 2 : 0, CREAM);
            drawDownArrow(g, box[0] + box[2] / 2, box[1] + box[3] / 2, lowerHeld ? CREAM : DIM);
            g.setFont(pixelFont(8));
            g.setTextAlign(TextAlignment.CENTER);
            shadow(g, "SHIFT", box[0] + box[2] / 2, box[1] - 20, DIM);   // above the gold crest
            buttons.put("lower", box);
        }
    }

    /**
     * The bet, on its own button. While you're betting it sits above DEAL; once the cards are
     * dealt it slides up to the top right corner.
     */
    private void drawBet(GraphicsContext g, boolean landed) {
        boolean betting = canBet() && landed;
        int amount = betting ? bet : game.currentBet();
        if (amount <= 0) {
            return;
        }
        String text = "BET $" + amount + (!betting && game.isDoubled() ? " x2" : "");
        double bw = fancyWidth(text);
        double tx;
        double ty;
        double[] deal = buttons.get("deal");
        if (betting && deal != null) {
            tx = deal[0] + deal[2] / 2 - bw / 2;
            ty = deal[1] - 19 * 2 - 26;                   // above DEAL (and its gold crest)
        } else {
            tx = canvas.getWidth() - 12 - bw;
            ty = TOP_Y;
        }
        if (Double.isNaN(betX)) {
            betX = tx;
            betY = ty;
        }
        betX += (tx - betX) * 0.18;                        // glide toward where it belongs
        betY += (ty - betY) * 0.18;
        fancyButton(g, text, betX, betY, 0, GOOD);
    }

    /** A chunky pixel arrow pointing down, centered at (cx, cy), with a drop shadow. */
    private static void drawDownArrow(GraphicsContext g, double cx, double cy, Color color) {
        for (int pass = 0; pass < 2; pass++) {
            double o = pass == 0 ? 2 : 0;                  // shadow first, then the arrow
            g.setFill(pass == 0 ? Color.rgb(0, 0, 0, 0.85) : color);
            g.fillRect(cx - 3 + o, cy - 10 + o, 6, 10);     // the shaft
            for (int row = 0; row < 5; row++) {             // the head, narrowing in 2-pixel steps
                double half = 10 - row * 2;
                g.fillRect(cx - half + o, cy + row * 2 + o, half * 2, 2);
            }
        }
    }

    /** How wide a fancy button with this text is (full-size pixels). */
    private double fancyWidth(String text) {
        return fancyWidth(text, 16, 2);
    }

    /** ...with text this size, and the button drawn k times the sheet's size. */
    private double fancyWidth(String text, double fontSize, int k) {
        return Math.max(32 * k, textWidth(text, pixelFont(fontSize)) + 28 * k);
    }

    /**
     * Draws one Dark Ages button (at twice the sheet's size) with its text: row 0 normal,
     * 1 hover, 2 selected (blue, with a gold crest). x, y is the body's top left. Returns {x, y, w, h}.
     */
    private double[] fancyButton(GraphicsContext g, String text, double x, double y, int row, Color color) {
        return fancyButton(g, text, x, y, row, color, 16, 2);
    }

    /** The same, with text this size and the button drawn k times the sheet's size (for titles). */
    private double[] fancyButton(GraphicsContext g, String text, double x, double y, int row, Color color,
                                 double fontSize, int k) {
        Image sheet = image("ui/buttons.png");
        double bodyH = 19 * k;
        double bw = fancyWidth(text, fontSize, k);
        double sy = row * 27 + 8;
        g.drawImage(sheet, 0, sy, 12, 19, x, y, 12 * k, bodyH);          // left end
        g.drawImage(sheet, 31, sy, 2, 19, x + 12 * k, y, bw - 24 * k, bodyH);   // stretched middle
        g.drawImage(sheet, 52, sy, 12, 19, x + bw - 12 * k, y, 12 * k, bodyH);  // right end
        if (row == 2) {
            g.drawImage(sheet, 18, row * 27, 28, 8, x + bw / 2 - 14 * k, y - 8 * k, 28 * k, 8 * k);
        }
        g.setFont(pixelFont(fontSize));
        g.setTextAlign(TextAlignment.CENTER);
        shadow(g, text, x + bw / 2, y + bodyH / 2 + fontSize / 2, color);
        return new double[] {x, y, bw, bodyH};
    }

    /** Which buttons the bar at the bottom has right now. Picks the main one when they change. */
    private void updateButtonBar() {
        if (canBet()) {
            bet = clampBet(bet);        // after a loss, the bet drops to what you still have
        }
        List<String[]> list = new ArrayList<>();
        switch (game.state()) {
            case BETTING, ROUND_OVER -> {
                list.add(new String[] {"less", "-"});
                list.add(new String[] {"deal", game.state() == State.ROUND_OVER ? "NEXT HAND" : "DEAL"});
                list.add(new String[] {"more", "+"});
            }
            case PLAYER_TURN -> {
                list.add(new String[] {"hit", "HIT"});
                list.add(new String[] {"stand", "STAND"});
                if (game.canDoubleDown()) {
                    list.add(new String[] {"double", "DOUBLE"});
                }
            }
            case GAME_OVER, WON -> list.add(new String[] {"new", "NEW GAME"});
        }
        list.add(new String[] {"menu", "MENU"});

        StringBuilder signature = new StringBuilder();
        for (String[] b : list) {
            signature.append(b[0]).append(',');
        }
        if (!signature.toString().equals(barSignature)) {
            barSignature = signature.toString();
            barButtons.clear();
            barButtons.addAll(list);
            barSelected = 0;
            for (int i = 0; i < list.size(); i++) {
                String id = list.get(i)[0];
                if (id.equals("deal") || id.equals("hit") || id.equals("new")) {
                    barSelected = i;
                }
            }
        }
    }

    /**
     * The buttons along the bottom (Dark Ages UI by Hypnobius): the selected one is blue with
     * a gold crest. buttons.png holds three 64x27 buttons stacked: normal, hover, selected;
     * each has an 8-pixel crest strip on top and a 19-pixel body.
     */
    private void drawButtonBar(GraphicsContext g, double bottom) {
        double gap = 14;
        double total = -gap;
        for (String[] b : barButtons) {
            total += fancyWidth(b[1]) + gap;
        }
        double x = canvas.getWidth() / 2 - total / 2;
        double y = bottom - 19 * 2;
        for (int i = 0; i < barButtons.size(); i++) {
            String[] b = barButtons.get(i);
            boolean on = i == barSelected;
            double[] box = fancyButton(g, b[1], x, y, on ? 2 : 0, on ? CREAM : DIM);
            buttons.put(b[0], box);
            x += box[2] + gap;
        }
    }

    /** Presses one of the bottom buttons (by click, or Enter on the selected one). */
    private void pressButton(String id) {
        if (!id.equals("lower")) {
            beep();
        }
        switch (id) {
            case "deal" -> deal();
            case "less" -> bet = clampBet(bet - 5);
            case "more" -> bet = clampBet(bet + 5);
            case "hit" -> hit();
            case "stand" -> stand();
            case "double" -> doubleDown();
            case "new" -> newGame(mode);
            case "menu" -> showPauseMenu();
            default -> { }
        }
    }

    /**
     * Your hand's total and the dealer's, on little plaques on the table. They sit behind your
     * cards, so you only see them while you lower your hand (SHIFT).
     */
    private void drawCountPlaques(GraphicsContext g, long now) {
        if (playerShown.isEmpty() || dealing(now)) {
            return;
        }
        String dealer = game.isDealerHoleCardHidden()
                ? "DEALER " + game.dealerHand().cards().get(0).rank().value() + "+?"
                : "DEALER " + game.dealerHand().value();
        var hand = game.playerHand();
        String you = "YOU " + (hand.isSoft() && !hand.isBlackjack() ? "SOFT " : "") + hand.value();
        plaque(g, dealer, horizon + 70);
        plaque(g, you, horizon + 95);
    }

    /** A dark button-shaped plaque with text, centered, at low resolution. */
    private void plaque(GraphicsContext g, String text, double top) {
        Image sheet = image("ui/buttons.png");
        Font font = pixelFont(8);
        double w = textWidth(text, font) + 24;
        double x = Math.round(lw / 2.0 - w / 2);
        g.drawImage(sheet, 0, 8, 12, 19, x, top, 12, 19);
        g.drawImage(sheet, 31, 8, 2, 19, x + 12, top, w - 24, 19);
        g.drawImage(sheet, 52, 8, 12, 19, x + w - 12, top, 12, 19);
        g.setFont(font);
        g.setTextAlign(TextAlignment.CENTER);
        g.setFill(Color.web("#f6e2b8"));
        g.fillText(text, lw / 2.0, top + 13);
    }

    /** What the dealer says after a hand. */
    private String dealerLine() {
        if (game.state() == State.GAME_OVER) {
            return "Your chips are mine now.";
        }
        if (game.state() == State.WON) {
            return "...You may leave. For now.";
        }
        Outcome o = game.lastOutcome();
        if (o == null) {
            return null;
        }
        return switch (o) {
            case PLAYER_BLACKJACK -> "Blackjack. How lucky.";
            case PLAYER_WIN -> "...Take it.";
            case DEALER_BUST -> "I reached too far.";
            case PUSH -> "Neither of us, then.";
            case DEALER_WIN -> "The house thanks you.";
            case PLAYER_BUST -> "Too greedy.";
        };
    }

    /** The start screen and the pause menu, over the darkened table. */
    private void drawMenu(GraphicsContext g) {
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        g.setFill(Color.rgb(0, 0, 0, 0.62));
        g.fillRect(0, 0, w, h);

        // the title, in white on a big Dark Ages button
        double titleW = fancyWidth(menuTitle, 40, 4);
        fancyButton(g, menuTitle, w / 2 - titleW / 2, h * 0.22 - 52, 0, Color.WHITE, 40, 4);
        g.setTextAlign(TextAlignment.CENTER);

        choiceBoxes.clear();
        Font font = pixelFont(24);
        g.setFont(font);
        double y = h * 0.36;
        for (int i = 0; i < choices.size(); i++) {
            String label = choices.get(i).label().toUpperCase();
            boolean on = i == selected;
            String shown = on ? "> " + label + " <" : label;
            shadow(g, shown, w / 2, y, on ? CREAM : DIM);
            double tw = textWidth(shown, font);
            choiceBoxes.add(new double[] {w / 2 - tw / 2 - 10, y - 26, tw + 20, 34});
            y += 46;
        }

        g.setFont(pixelFont(16));
        y += 14;
        for (String line : wrap(choices.get(selected).detail(), pixelFont(16), w * 0.75)) {
            shadow(g, line, w / 2, y, Color.web("#d8b48a"));
            y += 26;
        }
    }

    // ------------------------------------------------------------------ helpers

    private Image cardFace(Card card) {
        String suit = card.suit().name().toLowerCase();   // clubs, diamonds, hearts, spades
        return image("cards/" + suit + "/" + card.rank().label() + ".png");
    }

    private Image cardBack() {
        return image("cards/backs/red.png");
    }

    private static final Map<String, java.util.Optional<Image>> PROPS = new HashMap<>();

    /**
     * An optional picture from BlackJackGraphics/props/ (mat, candle, bottle, scale, thumb,
     * coin, eyes). Null when it isn't there, and the game draws its own version instead.
     */
    private static Image prop(String name) {
        return PROPS.computeIfAbsent(name, n -> {
            InputStream in = BlackJackController.class.getResourceAsStream(GRAPHICS + "props/" + n);
            return in == null ? java.util.Optional.empty() : java.util.Optional.of(new Image(in));
        }).orElse(null);
    }

    private static Image image(String name) {
        return IMAGES.computeIfAbsent(name, n -> {
            InputStream in = BlackJackController.class.getResourceAsStream(GRAPHICS + n);
            if (in == null) {
                throw new IllegalStateException("Missing Blackjack graphic: " + GRAPHICS + n);
            }
            return new Image(in);
        });
    }

    private void loadSounds() {
        List<AudioClip> list = new ArrayList<>();
        for (int i = 1; i <= 7; i++) {
            URL url = BlackJackController.class.getResource(SOUNDS + "card-" + i + ".wav");
            if (url != null) {
                try {
                    list.add(new AudioClip(url.toExternalForm()));
                } catch (RuntimeException e) {
                    System.err.println("Couldn't load a card sound: " + e.getMessage());
                }
            }
        }
        cardSounds = list.toArray(new AudioClip[0]);
        clothDown = clip("cloth-down.wav");
        clothUp = clip("cloth-up.wav");
        candleOutSound = clip("candle-out.wav");
        doorSound = clip("door-open.wav");
        voiceSound = clip("voice.wav");
        roarSound = clip("roar.wav");
        URL beep = BlackJackController.class.getResource(SOUNDS + "beep.wav");
        if (beep != null) {
            try {
                beepSound = new AudioClip(beep.toExternalForm());
            } catch (RuntimeException e) {
                System.err.println("Couldn't load the beep: " + e.getMessage());
            }
        }
        URL slam = BlackJackController.class.getResource(SOUNDS + "slam.wav");
        if (slam != null) {
            try {
                slamSound = new AudioClip(slam.toExternalForm());
            } catch (RuntimeException e) {
                System.err.println("Couldn't load the slam sound: " + e.getMessage());
            }
        }
    }

    /**
     * The music at the table: music-1.mp3 to music-5.mp3, one after another, round and round.
     * See CREDITS.md for who made each one.
     */
    private void playGameMusic(int which) {
        if (tableMusic != null) {
            tableMusic.stop();
            tableMusic.dispose();
        }
        track = Math.floorMod(which, MUSIC_TRACKS);
        tableMusic = musicPlayer("music-" + (track + 1) + ".mp3");
        if (tableMusic != null) {
            tableMusic.setVolume(MUSIC_VOLUME);
            tableMusic.setOnEndOfMedia(() -> playGameMusic(track + 1));
            tableMusic.play();
        }
    }

    /** When you lose or win, the table's music stops where it is... */
    private void pauseTableMusic() {
        if (tableMusic != null) {
            tableMusic.pause();
        }
    }

    /** ...and carries on from there when you start a new game. */
    private void resumeTableMusic() {
        if (tableMusic != null) {
            tableMusic.play();
        } else {
            playGameMusic(track);
        }
    }

    /** The end screens' music (graveyard or night sky), looping until you press NEW GAME. */
    private void playGameOverMusic() {
        stopEndMusic();
        endMusic = musicPlayer("music-game-over.mp3");
        if (endMusic != null) {
            endMusic.setVolume(MUSIC_VOLUME);
            endMusic.setCycleCount(MediaPlayer.INDEFINITE);
            endMusic.play();
        }
    }

    private void stopEndMusic() {
        if (endMusic != null) {
            endMusic.stop();
            endMusic.dispose();
            endMusic = null;
        }
    }

    /** Stops all music (leaving Blackjack). */
    private void stopMusic() {
        stopEndMusic();
        if (tableMusic != null) {
            tableMusic.stop();
            tableMusic.dispose();
            tableMusic = null;
        }
    }

    private static MediaPlayer musicPlayer(String name) {
        URL url = BlackJackController.class.getResource(SOUNDS + name);
        if (url == null) {
            return null;
        }
        try {
            return new MediaPlayer(new Media(url.toExternalForm()));
        } catch (RuntimeException e) {
            System.err.println("Couldn't play " + name + ": " + e.getMessage());
            return null;
        }
    }

    /** A short sound from BlackJackSounds/, or null if it can't be loaded. */
    private static AudioClip clip(String name) {
        URL url = BlackJackController.class.getResource(SOUNDS + name);
        if (url == null) {
            return null;
        }
        try {
            return new AudioClip(url.toExternalForm());
        } catch (RuntimeException e) {
            System.err.println("Couldn't load " + name + ": " + e.getMessage());
            return null;
        }
    }

    /**
     * The dealer talking, like in Undertale: his words appear left to right, a letter at a time,
     * with a short pause after punctuation, and a voice blip (gastervoice on Pixabay) for each
     * letter. The line stays where its full width would be, so it doesn't slide as it grows.
     * id says which line this is, so the same words said again later start over.
     * Uses the font that's already set.
     */
    private void speak(GraphicsContext g, String id, String text, double centerX, double y, Color color) {
        speak(g, id, text, centerX, y, color, true);
    }

    /** The same, with or without the voice blips. */
    private void speak(GraphicsContext g, String id, String text, double centerX, double y, Color color,
                       boolean voice) {
        long now = System.nanoTime();
        if (!id.equals(speechId)) {
            speechId = id;
            speechStart = now;
            speechShown = 0;
        }
        double elapsed = (now - speechStart) / 1e6;
        int shown = 0;
        double t = 0;
        while (shown < text.length() && t <= elapsed) {
            char c = text.charAt(shown);
            t += LETTER_MS + (".,!?".indexOf(c) >= 0 && shown < text.length() - 1 ? PUNCTUATION_PAUSE_MS : 0);
            shown++;
        }
        boolean newLetter = false;
        for (int i = speechShown; i < shown; i++) {
            if (Character.isLetterOrDigit(text.charAt(i))) {
                newLetter = true;
            }
        }
        if (voice && newLetter && voiceSound != null) {
            voiceSound.play(VOICE_VOLUME);              // one blip per frame, however many letters appeared
        }
        speechShown = shown;
        Font font = g.getFont();
        double left = centerX - textWidth(text, font) / 2;
        g.setTextAlign(TextAlignment.LEFT);
        shadow(g, text.substring(0, shown), left, y, color);
        g.setTextAlign(TextAlignment.CENTER);
    }

    /** The menu beep (liecio on Pixabay), for hovering, moving the selection and selecting. */
    private void beep() {
        if (beepSound != null) {
            beepSound.play(BEEP_VOLUME);
        }
    }

    /** A random card snap, so dealing doesn't sound the same every time. */
    private void playCardSound() {
        if (cardSounds.length > 0) {
            cardSounds[random.nextInt(cardSounds.length)].play(0.8);
        }
    }

    private static void shadow(GraphicsContext g, String text, double x, double y, Color color) {
        g.setFill(Color.rgb(0, 0, 0, 0.85));
        g.fillText(text, x + 2, y + 2);
        g.setFill(color);
        g.fillText(text, x, y);
    }

    private static Font pixelFont(double size) {
        return Font.font(PIXEL_FONT, size);
    }

    private static double textWidth(String text, Font font) {
        Text t = new Text(text);
        t.setFont(font);
        return t.getLayoutBounds().getWidth();
    }

    private static List<String> wrap(String text, Font font, double maxWidth) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String attempt = line.isEmpty() ? word : line + " " + word;
            if (textWidth(attempt, font) > maxWidth && !line.isEmpty()) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(attempt);
            }
        }
        if (!line.isEmpty()) {
            lines.add(line.toString());
        }
        return lines;
    }

    private static String loadPixelFont() {
        InputStream in = BlackJackController.class.getResourceAsStream(FONT);
        Font font = in == null ? null : Font.loadFont(in, 16);
        return font == null ? "Monospaced" : font.getFamily();
    }
}
