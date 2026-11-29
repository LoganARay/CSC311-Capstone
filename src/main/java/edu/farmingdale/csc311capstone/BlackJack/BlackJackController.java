package edu.farmingdale.csc311capstone.BlackJack;

import edu.farmingdale.csc311capstone.BlackJack.BlackJackMechanics.Card;
import edu.farmingdale.csc311capstone.BlackJack.BlackJackMechanics.Mode;
import edu.farmingdale.csc311capstone.BlackJack.BlackJackMechanics.Outcome;
import edu.farmingdale.csc311capstone.BlackJack.BlackJackMechanics.State;
import edu.farmingdale.csc311capstone.CrtTv;
import edu.farmingdale.csc311capstone.SceneSwitcher;
import javafx.animation.AnimationTimer;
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
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.media.AudioClip;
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
    private static final int COINS_Y = 150;
    private static final int COINS_X = 55;

    // your cards, held in a fan (low-res pixels)
    private static final double HELD_W = 100;
    private static final double HELD_H = 150;
    private static final double HELD_PIVOT = 100;   // the fan turns around a point this far below the screen
    private static final double HELD_REACH = 240;   // from that point to the top of a card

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
    private Canvas flat;              // the tabletop, flat, before it's tilted
    private WritableImage flatSnap;
    private int[] flatPixels;
    private int[] tableIndex;         // for each screen pixel, which flat pixel lands there (-1 = none)
    private int[] tablePixels;
    private WritableImage tableImage;
    private int hoveredCard = -1;     // the card in your hand under the mouse
    private final double[][] embers = new double[40][3];

    private BlackJackMechanics game;
    private Mode mode = Mode.CLASSIC;
    private int bet = 25;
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
    private boolean gameOverStaticDone;
    private Outcome eyesOutcome;      // the dealer's eyes turn red when he wins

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

        root.sceneProperty().addListener((obs, oldScene, scene) -> {
            if (scene != null) {
                attachTo(scene);
            }
        });

        newGame(Mode.CLASSIC);
        showStartMenu();
        tv.staticBurst(0, 250, 700, null, null);   // the TV switching on
        loop.start();
    }

    private void attachTo(Scene scene) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::onKey);
        scene.windowProperty().addListener((obs, oldWin, win) -> {
            if (win == null) {
                loop.stop();
                tv.stop();
            }
        });
    }

    // ------------------------------------------------------------------ game actions

    private void newGame(Mode m) {
        mode = m;
        game = new BlackJackMechanics(m);
        dealerShown.clear();
        playerShown.clear();
        nextDealAt = 0;
        shotClockDeadline = 0;
        gameOverStaticDone = false;
        eyesOutcome = null;
        bet = clampBet(Math.max(game.minimumBet(), 25));
    }

    private int clampBet(int b) {
        int max = Math.max(game.minimumBet(), game.chips());
        return Math.max(game.minimumBet(), Math.min(max, b));
    }

    private boolean canBet() {
        return game.state() == State.BETTING || game.state() == State.ROUND_OVER;
    }

    /** True while cards are still sliding or turning over: the player waits for the dealer. */
    private boolean dealing(long now) {
        return now < nextDealAt + DEAL_MS * 1_000_000L;
    }

    private void deal() {
        bet = clampBet(bet);
        try {
            game.deal(bet);
        } catch (IllegalArgumentException | IllegalStateException e) {
            return;
        }
        eyesOutcome = null;
        syncCards(System.nanoTime(), true);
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
        eyesOutcome = game.lastOutcome();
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

    private void quitToMainMenu() {
        loop.stop();
        tv.stop();
        SceneSwitcher.showMenu(root);
    }

    // ------------------------------------------------------------------ menus

    /** The first screen: pick a mode (or quit). */
    private void showStartMenu() {
        List<Choice> list = new ArrayList<>();
        for (Mode m : Mode.values()) {
            list.add(new Choice(m.displayName(), m.description(), () -> {
                closeMenu();
                tv.staticBurst(150, 150, 400, () -> newGame(m), null);
            }));
        }
        list.add(new Choice("Quit", "Back to the arcade.", this::quitToMainMenu));
        openMenu("BLACKJACK", list, mode.ordinal());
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
        if (tv.isStaticRunning()) {
            return;
        }
        KeyCode k = e.getCode();
        if (menuOpen) {
            switch (k) {
                case UP, W -> selected = Math.floorMod(selected - 1, choices.size());
                case DOWN, S -> selected = Math.floorMod(selected + 1, choices.size());
                case ENTER, SPACE -> choices.get(selected).action().run();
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
        switch (game.state()) {
            case BETTING, ROUND_OVER -> {
                switch (k) {
                    case LEFT, A -> bet = clampBet(bet - 5);
                    case RIGHT, D -> bet = clampBet(bet + 5);
                    case DOWN, S -> bet = clampBet(bet - 25);
                    case UP, W -> bet = clampBet(bet + 25);
                    case ENTER, SPACE -> deal();
                    default -> { }
                }
            }
            case PLAYER_TURN -> {
                switch (k) {
                    case H, W, UP -> hit();
                    case S, DOWN -> stand();
                    case D -> doubleDown();
                    default -> { }
                }
            }
            case GAME_OVER, WON -> {
                if (k == KeyCode.ENTER || k == KeyCode.SPACE) {
                    newGame(mode);
                }
            }
        }
    }

    private void onMouseMoved(MouseEvent e) {
        if (!menuOpen) {
            hoveredCard = heldCardAt(e.getX() / PIXEL_SIZE, e.getY() / PIXEL_SIZE);
            return;
        }
        for (int i = 0; i < choiceBoxes.size(); i++) {
            if (inside(choiceBoxes.get(i), e.getX(), e.getY())) {
                selected = i;
            }
        }
    }

    private void onMouseClicked(MouseEvent e) {
        if (tv.isStaticRunning()) {
            return;
        }
        if (menuOpen) {
            for (int i = 0; i < choiceBoxes.size() && i < choices.size(); i++) {
                if (inside(choiceBoxes.get(i), e.getX(), e.getY())) {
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
                switch (b.getKey()) {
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
                return;
            }
        }
    }

    /** Which card in your hand is at this low-res point (-1 for none): the one whose angle is closest. */
    private int heldCardAt(double x, double y) {
        int n = playerShown.size();
        double py = lh + HELD_PIVOT;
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

        drawFlatTable(now);
        tiltTable();
        drawScene(now);
        lightAndGrade(flicker);

        GraphicsContext g = canvas.getGraphicsContext2D();
        g.setImageSmoothing(false);
        g.setFill(Color.BLACK);
        g.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        g.drawImage(lit, 0, 0, lw * PIXEL_SIZE, lh * PIXEL_SIZE);

        drawGlows(g, now, flicker);     // the candle flame, the dealer's eyes and the dust glow over the darkness
        buttons.clear();
        if (menuOpen) {
            drawMenu(g);
        } else {
            drawTableText(g, now);
        }
    }

    // ---- layout (low-resolution pixels)

    private int candleX() { return lw - 100; }
    private int candleBase() { return horizon + 108; }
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

        // the deck, a little stack of card backs
        for (int i = 3; i >= 0; i--) {
            g.drawImage(cardBack(), DECK_X + i, DECK_Y - i);
        }

        drawDealerRow(g, now);
        drawCoins(g);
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

    /** Your bet as little stacks of gold coins in front of you. */
    private void drawCoins(GraphicsContext g) {
        int amount = game.currentBet() > 0 ? game.currentBet() : canBet() ? bet : 0;
        if (amount <= 0) {
            return;
        }
        int coins = Math.max(1, Math.min(40, amount / 10));
        int stacks = (coins + 7) / 8;
        for (int s = 0; s < stacks; s++) {
            double x = COINS_X - (stacks - 1) * 9 + s * 18;
            int inStack = Math.min(8, coins - s * 8);
            for (int k = 0; k < inStack; k++) {
                double y = COINS_Y - k * 2;
                g.setFill(Color.web("#6e4a14"));
                g.fillOval(x - 7, y + 1, 14, 6);
                g.setFill(Color.web("#d9a441"));
                g.fillOval(x - 7, y, 14, 5);
            }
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

        Image wall = image("wall.png");
        g.setFill(new ImagePattern(wall, 0, 0, wall.getWidth(), wall.getHeight(), false));
        g.fillRect(0, 0, lw, horizon);
        g.drawImage(image("dealer.png"), dealerX(), dealerY());

        g.drawImage(tableImage, 0, 0);

        g.drawImage(image("hand-left.png"), dealerX() - 4, horizon - 4);
        g.drawImage(image("hand-right.png"), dealerX() + 150 - 26, horizon - 4);

        drawScale(g, 80, horizon + 46);
        drawJar(g, lw - 130, horizon + 64);
        drawJar(g, lw - 94, horizon + 58);
        g.drawImage(image("candle.png"), candleX(), candleBase() - 34);

        drawHeldCards(g, now);
    }

    /** A brass balance scale, standing on the table. */
    private void drawScale(GraphicsContext g, int x, int y) {
        Color brass = Color.web("#c99a3e");
        Color dark = Color.web("#6b4a1c");
        Color shine = Color.web("#f0d080");
        g.setFill(dark);
        g.fillRect(x - 16, y - 4, 32, 4);
        g.setFill(brass);
        g.fillRect(x - 12, y - 8, 24, 4);
        g.fillRect(x - 1, y - 72, 3, 64);                  // the post
        g.fillRect(x - 3, y - 79, 7, 7);                   // the knob on top
        g.fillRect(x - 36, y - 70, 73, 2);                 // the beam
        g.fillRect(x - 38, y - 72, 4, 5);
        g.fillRect(x + 35, y - 72, 4, 5);
        g.setFill(shine);
        g.fillRect(x - 1, y - 72, 1, 64);
        g.fillRect(x - 2, y - 78, 2, 2);

        g.setStroke(dark);                                 // chains down to the pans
        g.setLineWidth(1);
        for (int side : new int[] {-36, 37}) {
            g.strokeLine(x + side, y - 67, x + side - 10, y - 36);
            g.strokeLine(x + side, y - 67, x + side + 10, y - 36);
            g.setFill(brass);
            g.fillRect(x + side - 12, y - 36, 25, 2);      // the pan
            g.setFill(dark);
            g.fillRect(x + side - 9, y - 34, 19, 2);
            g.fillRect(x + side - 5, y - 32, 11, 1);
        }
    }

    /** A corked glass jar with a bone on its label. */
    private void drawJar(GraphicsContext g, int x, int y) {
        Color glass = Color.web("#1f2a26");
        g.setFill(glass);
        g.fillRect(x, y - 36, 26, 36);
        g.fillRect(x + 4, y - 40, 18, 4);
        g.fillRect(x + 9, y - 46, 8, 6);
        g.setFill(Color.web("#4a6a5a"));
        g.fillRect(x + 3, y - 33, 2, 28);
        g.setFill(Color.web("#8a5a30"));                   // cork
        g.fillRect(x + 8, y - 52, 10, 6);
        g.setFill(Color.web("#e8d6a8"));                   // label
        g.fillRect(x + 3, y - 28, 20, 16);
        g.setFill(Color.web("#3a2010"));                   // a bone
        g.fillRect(x + 8, y - 21, 10, 2);
        g.fillRect(x + 6, y - 23, 3, 2);
        g.fillRect(x + 6, y - 19, 3, 2);
        g.fillRect(x + 17, y - 23, 3, 2);
        g.fillRect(x + 17, y - 19, 3, 2);
    }

    /** Your cards, held up in a fan in front of you; the one under the mouse lifts a little. */
    private void drawHeldCards(GraphicsContext g, long now) {
        int n = playerShown.size();
        if (n == 0 || now < playerShown.get(0).dealtAt) {
            return;
        }
        Color skin = Color.web("#4a2c1c");
        g.setFill(skin);                                   // your palm, behind the cards
        g.fillOval(lw / 2.0 - 78, lh - 46, 150, 120);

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
            g.translate(lw / 2.0, lh + HELD_PIVOT);
            g.rotate(angle);
            g.drawImage(cardFace(c.card), -HELD_W / 2.0, -HELD_REACH + rise - lift, HELD_W, HELD_H);
            g.restore();
        }

        g.save();                                          // your thumb, in front
        g.translate(lw / 2.0 + 40, lh - 30);
        g.rotate(-28);
        g.setFill(skin);
        g.fillRoundRect(-13, -26, 26, 60, 18, 18);
        g.setFill(Color.web("#5a3420"));
        g.fillRect(-8, -30, 7, 3);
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
        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.BLACK);
        low.snapshot(params, snap);
        snap.getPixelReader().getPixels(0, 0, lw, lh, PixelFormat.getIntArgbInstance(), pixels, 0, lw);

        for (int i = 0; i < pixels.length; i++) {
            int p = pixels[i];
            double c = candleLight[i] * flicker;
            double light = Math.min(1.2, AMBIENT + c + roomLight[i]);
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
        double cx = candleX() + 7;
        double cy = candleBase() - 40;
        for (int y = 0; y < lh; y++) {
            for (int x = 0; x < lw; x++) {
                double candle = falloff(Math.hypot(x - cx, y - cy), lw * 0.55, 1.5) * (y < horizon ? 0.4 : 0.85);
                double pool = falloff(Math.hypot((x - lw / 2.0) * 0.7, y - (horizon + 45)), lw * 0.42, 1.4) * 0.85;
                double hand = falloff(Math.hypot((x - lw / 2.0) * 0.8, y - (lh + 40)), lh * 0.8, 1.3) * 0.75;
                double dealer = falloff(Math.hypot(x - lw / 2.0, (y - (horizon - 55)) * 1.3), lw * 0.17, 2) * 0.5;
                candleLight[y * lw + x] = (float) candle;
                roomLight[y * lw + x] = (float) (pool + hand + dealer);
            }
        }
    }

    private static double falloff(double distance, double reach, double sharpness) {
        return Math.pow(Math.max(0, 1 - distance / reach), sharpness);
    }

    // ---- on top of the darkness, at full size

    /** The candle flame, the dealer's eyes and drifting embers, drawn bright so they glow. */
    private void drawGlows(GraphicsContext g, long now, double flicker) {
        int s = PIXEL_SIZE;
        // candle flame: a soft halo, an orange flame and a yellow-white core, swaying a little
        double fx = (candleX() + 7) * s + Math.sin(now / 1.7e8) * s;
        double fy = (candleBase() - 35) * s;
        g.setFill(Color.rgb(255, 150, 50, 0.12 * flicker));
        g.fillOval(fx - 22 * s / 2.0, fy - 26 * s / 2.0, 22 * s, 22 * s);
        g.setFill(Color.rgb(255, 130, 30, 0.9));
        g.fillOval(fx - 3 * s, fy - 9 * s * flicker, 6 * s, 9 * s * flicker);
        g.setFill(Color.rgb(255, 230, 160));
        g.fillOval(fx - 1.5 * s, fy - 6 * s * flicker, 3 * s, 5 * s * flicker);

        // the dealer's eyes: blink now and then, look toward the newest card, red when he wins
        boolean blink = (now / 1_000_000L) % 4200 < 140;
        if (!blink) {
            boolean settled = !dealing(now) && game.state() != State.PLAYER_TURN && game.state() != State.BETTING;
            boolean dealerWon = settled && (eyesOutcome == Outcome.DEALER_WIN || eyesOutcome == Outcome.PLAYER_BUST);
            Color eye = dealerWon ? BLOOD : Color.web("#ffe0b0");
            int look = playerShown.size() > dealerShown.size() ? 1 : 0;
            double ex = (dealerX() + 75) * s;
            double ey = (dealerY() + 40) * s;
            g.setFill(Color.rgb((int) (eye.getRed() * 255), (int) (eye.getGreen() * 255), (int) (eye.getBlue() * 255), 0.2));
            g.fillOval(ex - 16 * s, ey - 4 * s, 32 * s, 8 * s);
            g.setFill(eye);
            g.fillRect(ex - 9 * s, ey + look * s, 4 * s, 2 * s);
            g.fillRect(ex + 5 * s, ey + look * s, 4 * s, 2 * s);
        }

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

        // dark strip at the bottom so the keys read over your cards
        g.setFill(new javafx.scene.paint.LinearGradient(0, 0, 0, 1, true, javafx.scene.paint.CycleMethod.NO_CYCLE,
                new javafx.scene.paint.Stop(0, Color.TRANSPARENT), new javafx.scene.paint.Stop(1, Color.rgb(0, 0, 0, 0.85))));
        g.fillRect(0, h - 70, w, 70);

        // top corners: mode, round and chips; the bet and the shot clock
        g.setFont(pixelFont(16));
        g.setTextAlign(TextAlignment.LEFT);
        String top = mode.displayName().toUpperCase() + "  ROUND " + (game.roundsCompleted() + 1);
        if (mode == Mode.SURVIVAL) {
            top += "  GOAL $" + BlackJackMechanics.SURVIVAL_TARGET;
        }
        shadow(g, top, 16, 28, DIM);
        shadow(g, "CHIPS $" + game.chips(), 16, 54, FLAME);

        boolean betting = canBet() && landed;
        g.setTextAlign(TextAlignment.RIGHT);
        if (betting) {
            String b = "BET  <  $" + bet + "  >";
            shadow(g, b, w - 16, 28, CREAM);
            double bw = textWidth(b, pixelFont(16));
            buttons.put("less", new double[] {w - 16 - bw + textWidth("BET  ", pixelFont(16)) - 6, 10, 26, 24});
            buttons.put("more", new double[] {w - 16 - 22, 10, 26, 24});
        } else if (game.currentBet() > 0) {
            shadow(g, "BET $" + game.currentBet() + (game.isDoubled() ? " x2" : ""), w - 16, 28, CREAM);
        }
        if (game.usesShotClock() && game.state() == State.PLAYER_TURN && shotClockDeadline != 0) {
            double left = Math.max(0, (shotClockDeadline - now) / 1e9);
            shadow(g, String.format("TIME %.1f", left), w - 16, 54, left < 3 ? BLOOD : FLAME);
        }

        // the prompt, or how the hand went
        g.setTextAlign(TextAlignment.CENTER);
        boolean result = landed && game.state() != State.PLAYER_TURN && game.state() != State.BETTING;
        if (result) {
            Color c = switch (game.lastOutcome() == null ? Outcome.PUSH : game.lastOutcome()) {
                case PLAYER_BLACKJACK, PLAYER_WIN, DEALER_BUST -> GOOD;
                case PUSH -> FLAME;
                default -> BLOOD;
            };
            double y = 100;
            for (String line : wrap(game.message().toUpperCase(), pixelFont(16), w * 0.62)) {
                shadow(g, line, w / 2, y, c);
                y += 24;
            }
            String quip = dealerLine();
            if (quip != null) {
                double shake = Math.random() < 0.15 ? s : 0;   // his voice trembles
                shadow(g, quip, w / 2 + shake, (dealerY() + 64) * s, Color.web("#d8b48a"));
            }
            if (!gameOverStaticDone && game.isGameFinished()) {
                gameOverStaticDone = true;
                if (game.state() == State.GAME_OVER) {
                    tv.staticBurst(300, 500, 900, null, null);   // broke: the TV fuzzes out
                }
            }
        } else {
            String prompt = !landed ? "" : game.state() == State.PLAYER_TURN ? "TAKE YOUR TURN." : "PLACE YOUR BET.";
            g.setFont(pixelFont(24));
            shadow(g, prompt, w / 2, 104, FLAME);
            g.setFont(pixelFont(16));
        }

        // hand values, once the cards have landed
        if (landed && !dealerShown.isEmpty()) {
            String dv = game.isDealerHoleCardHidden()
                    ? "DEALER " + game.dealerHand().cards().get(0).rank().value() + " + ?"
                    : "DEALER " + game.dealerHand().value();
            double[] at = toScreen(FLAT_W / 2.0, MAT_Y);
            shadow(g, dv, w / 2, at[1] * s - 8, DIM);
        }
        if (landed && !playerShown.isEmpty()) {
            var hand = game.playerHand();
            String pv = "YOU " + (hand.isSoft() && !hand.isBlackjack() ? "SOFT " : "") + hand.value();
            g.setTextAlign(TextAlignment.LEFT);
            shadow(g, pv, 24, h - 110, CREAM);
        }

        List<String[]> keys = new ArrayList<>();
        if (!landed) {
            keys.add(new String[] {"", "..."});
        } else {
            switch (game.state()) {
                case BETTING, ROUND_OVER -> {
                    keys.add(new String[] {"deal", game.state() == State.ROUND_OVER ? "ENTER: NEXT HAND" : "ENTER: DEAL"});
                    keys.add(new String[] {"", "A/D: BET"});
                }
                case PLAYER_TURN -> {
                    keys.add(new String[] {"hit", "H: HIT"});
                    keys.add(new String[] {"stand", "S: STAND"});
                    if (game.canDoubleDown()) {
                        keys.add(new String[] {"double", "D: DOUBLE"});
                    }
                }
                case GAME_OVER, WON -> keys.add(new String[] {"new", "ENTER: NEW GAME"});
            }
        }
        keys.add(new String[] {"menu", "ESC: MENU"});
        drawKeys(g, keys, h - 22);
    }

    /** A row of key hints, spread out and centered; each one is also a button. */
    private void drawKeys(GraphicsContext g, List<String[]> keys, double y) {
        Font font = pixelFont(16);
        g.setFont(font);
        g.setTextAlign(TextAlignment.LEFT);
        double gap = 40;
        double total = -gap;
        for (String[] k : keys) {
            total += textWidth(k[1], font) + gap;
        }
        double x = canvas.getWidth() / 2 - total / 2;
        for (String[] k : keys) {
            double tw = textWidth(k[1], font);
            shadow(g, k[1], x, y, k[0].isEmpty() ? DIM : CREAM);
            if (!k[0].isEmpty()) {
                buttons.put(k[0], new double[] {x - 6, y - 20, tw + 12, 28});
            }
            x += tw + gap;
        }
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

        g.setTextAlign(TextAlignment.CENTER);
        g.setFont(pixelFont(40));
        shadow(g, menuTitle, w / 2, h * 0.22, FLAME);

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
        shadow(g, "W/S or arrows: choose   Enter: select", w / 2, h - 28, DIM);
    }

    // ------------------------------------------------------------------ helpers

    private Image cardFace(Card card) {
        String suit = card.suit().name().toLowerCase();   // clubs, diamonds, hearts, spades
        return image("cards/" + suit + "/" + card.rank().label() + ".png");
    }

    private Image cardBack() {
        return image("cards/backs/red.png");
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
