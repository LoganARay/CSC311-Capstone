package edu.farmingdale.csc311capstone.MoleMiner;

import edu.farmingdale.csc311capstone.MoleMiner.MoleMinerGame.Critter;
import edu.farmingdale.csc311capstone.MoleMiner.MoleMinerGame.CritterState;
import edu.farmingdale.csc311capstone.MoleMiner.MoleMinerGame.CritterType;
import edu.farmingdale.csc311capstone.MoleMiner.MoleMinerGame.Dir;
import edu.farmingdale.csc311capstone.MoleMiner.MoleMinerGame.Rock;
import edu.farmingdale.csc311capstone.MoleMiner.MoleMinerGame.RockState;
import edu.farmingdale.csc311capstone.SpaceInvaders.graphics.PixelFont;
import javafx.animation.AnimationTimer;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.List;

import static edu.farmingdale.csc311capstone.MoleMiner.MoleMinerArt.*;
import static edu.farmingdale.csc311capstone.MoleMiner.MoleMinerGame.*;

/**
 * Mole Miner on screen: the title, the game and game over, drawn on one canvas. Arrows (or WASD) move,
 * Space pumps, Enter plays again after game over, Esc goes back to the title (or leaves from the title).
 */
public class MoleMinerView extends StackPane {

    /** Screen pixels per field pixel. */
    public static final double SCALE = 2;
    public static final double HUD_HEIGHT = 32;
    public static final double CANVAS_WIDTH = WIDTH * SCALE;                       // 448
    public static final double CANVAS_HEIGHT = HUD_HEIGHT + HEIGHT * SCALE + HUD_HEIGHT; // 544

    /** The dirt layers, top to bottom: sandy, orange, rusty red, dark red. */
    private static final Color[] LAYER_COLORS = {
            Color.rgb(246, 184, 40), Color.rgb(234, 128, 34), Color.rgb(206, 78, 26), Color.rgb(158, 38, 18)};
    /** The dots in each layer (and the line under it): orange in the yellow, lighter in the deeper layers. */
    private static final Color[] LAYER_SPECKS = {
            Color.rgb(232, 140, 36), Color.rgb(250, 176, 52), Color.rgb(232, 120, 40), Color.rgb(200, 72, 30)};
    private static final Color TUNNEL = Color.BLACK;
    private static final Color PUMP_LINE = Color.rgb(230, 230, 230);
    private static final Color TEXT = Color.WHITE;
    private static final Color TITLE_COLOR = Color.rgb(255, 214, 92);
    private static final Color LABEL = Color.rgb(255, 90, 90);

    private enum Screen { TITLE, PLAYING }

    private final Canvas canvas = new Canvas(CANVAS_WIDTH, CANVAS_HEIGHT);
    private Screen screen = Screen.TITLE;
    private MoleMinerGame game;
    private static int highScore = 10000;
    private final List<KeyCode> heldArrows = new ArrayList<>(); // latest pressed last
    private boolean spaceHeld;
    private boolean waitForSpaceRelease;
    private long lastFrame;
    private double timeOwed;
    private int titleTicks;
    private Runnable onExit;
    private final MoleMinerAudio audio = new MoleMinerAudio();

    private final AnimationTimer loop = new AnimationTimer() {
        @Override
        public void handle(long now) {
            double delta = lastFrame == 0 ? 0 : (now - lastFrame) / 1e9;
            lastFrame = now;
            timeOwed = Math.min(timeOwed + delta, 0.1);
            while (timeOwed >= 1 / 60.0) {
                timeOwed -= 1 / 60.0;
                step();
            }
            draw();
        }
    };

    public MoleMinerView() {
        getChildren().add(canvas);
        setStyle("-fx-background-color: black;");
        setFocusTraversable(true);
        sceneProperty().addListener((obs, old, scene) -> {
            if (scene != null) {
                scene.addEventFilter(KeyEvent.KEY_PRESSED, this::onKeyPressed);
                scene.addEventFilter(KeyEvent.KEY_RELEASED, this::onKeyReleased);
                lastFrame = 0;
                loop.start();
                requestFocus();
                // The arcade menu swaps in a new scene when you leave, so this one loses its window
                scene.windowProperty().addListener((o, oldWindow, window) -> {
                    if (window == null) {
                        loop.stop();
                        audio.stopAll();
                    }
                });
            } else {
                loop.stop();
                audio.stopAll(); // the game was taken off the screen
            }
        });
    }

    /** What Esc on the title screen does (for example, going back to the arcade menu). */
    public void setOnExit(Runnable onExit) {
        this.onExit = onExit;
    }

    // ---------------------------------------------------------------- input

    private void onKeyPressed(KeyEvent e) {
        KeyCode code = e.getCode();
        if (toDir(code) != null) {
            heldArrows.remove(code);
            heldArrows.add(code);
        }
        if (code == KeyCode.SPACE) {
            spaceHeld = true;
        }
        switch (screen) {
            case TITLE -> {
                if (code == KeyCode.SPACE || code == KeyCode.ENTER) {
                    startGame();
                } else if (code == KeyCode.ESCAPE && onExit != null) {
                    onExit.run();
                }
            }
            case PLAYING -> {
                if (code == KeyCode.ESCAPE) {
                    screen = Screen.TITLE;
                } else if (code == KeyCode.ENTER && game.gameOver) {
                    startGame();
                }
            }
        }
        e.consume();
    }

    private void onKeyReleased(KeyEvent e) {
        heldArrows.remove(e.getCode());
        if (e.getCode() == KeyCode.SPACE) {
            spaceHeld = false;
            waitForSpaceRelease = false;
        }
        e.consume();
    }

    private static Dir toDir(KeyCode code) {
        return switch (code) {
            case UP, W -> Dir.UP;
            case DOWN, S -> Dir.DOWN;
            case LEFT, A -> Dir.LEFT;
            case RIGHT, D -> Dir.RIGHT;
            default -> null;
        };
    }

    private void startGame() {
        game = new MoleMinerGame();
        screen = Screen.PLAYING;
        audio.restartMusic();
        waitForSpaceRelease = spaceHeld; // the Space that started the game doesn't pump
    }

    private void step() {
        titleTicks++;
        if (screen == Screen.PLAYING) {
            Dir dir = heldArrows.isEmpty() ? null : toDir(heldArrows.get(heldArrows.size() - 1));
            game.tick(dir, spaceHeld && !waitForSpaceRelease);
            highScore = Math.max(highScore, game.score);
        }
        audio.update(screen == Screen.PLAYING ? game : null);
    }

    // ---------------------------------------------------------------- drawing

    private void draw() {
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.setImageSmoothing(false);
        g.setFill(Color.BLACK);
        g.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);
        if (screen == Screen.TITLE) {
            drawTitle(g);
        } else {
            drawGame(g);
        }
    }

    /** Draws a picture at a field position (field pixels), scaled up to the screen. Negative w flips it. */
    private static void drawField(GraphicsContext g, Image img, double fx, double fy, double fw, double fh) {
        if (img == null) {
            return;
        }
        double x = fx * SCALE, y = HUD_HEIGHT + fy * SCALE;
        if (fw < 0) {
            g.drawImage(img, x - fw * SCALE, y, fw * SCALE, fh * SCALE);
        } else {
            g.drawImage(img, x, y, fw * SCALE, fh * SCALE);
        }
    }

    private void drawSkyAndDirt(GraphicsContext g, MoleMinerGame map) {
        // The sky: a band of the Bunji pack's sky picture
        if (SKY != null) {
            g.drawImage(SKY, 0, 74, WIDTH, DIRT_TOP, 0, HUD_HEIGHT, WIDTH * SCALE, DIRT_TOP * SCALE);
        }
        drawField(g, HOUSE, 6, 0, 32, 32);
        // The dirt and the tunnels, made pixel by pixel into one picture and drawn in one go (no seams)
        int[] pixels = dirtPixels.clone();
        if (map != null) {
            for (int y = DIRT_TOP; y < HEIGHT; y++) {
                for (int x = 0; x < WIDTH; x++) {
                    if (map.isDug(x, y)) {
                        pixels[y * WIDTH + x] = TUNNEL_ARGB;
                    } else if (edgeBump(map, x, y)) {
                        // Little rounded bumps along the tunnel's edge, a few per cell
                        pixels[y * WIDTH + x] = TUNNEL_ARGB;
                    }
                }
            }
        }
        dirtImage.getPixelWriter().setPixels(0, 0, WIDTH, HEIGHT,
                javafx.scene.image.PixelFormat.getIntArgbInstance(), pixels, 0, WIDTH);
        g.drawImage(dirtImage, 0, DIRT_TOP, WIDTH, HEIGHT - DIRT_TOP,
                0, HUD_HEIGHT + DIRT_TOP * SCALE, WIDTH * SCALE, (HEIGHT - DIRT_TOP) * SCALE);
    }

    private static final int TUNNEL_ARGB = 0xFF000000;
    /** One bump every this many pixels along a tunnel's edge (4 = four bumps per cell). */
    private static final int EDGE_BUMP_SPACING = 4;

    /**
     * True if this dirt pixel is part of a bump along a tunnel's edge: a dirt pixel touching the tunnel, in the
     * middle two pixels of every EDGE_BUMP_SPACING along the edge. Each bump is 2 pixels wide and 1 deep (4x2 on
     * screen), so the edge looks softly scalloped.
     */
    private static boolean edgeBump(MoleMinerGame map, int x, int y) {
        boolean above = map.isDug(x, y - 1), below = map.isDug(x, y + 1);
        boolean left = map.isDug(x - 1, y), right = map.isDug(x + 1, y);
        if (!above && !below && !left && !right) {
            return false;
        }
        int along = (above || below) && !(left || right) ? x : (left || right) && !(above || below) ? y : x + y;
        int phase = Math.floorMod(along, EDGE_BUMP_SPACING);
        return phase == 1 || phase == 2;
    }
    private final javafx.scene.image.WritableImage dirtImage = new javafx.scene.image.WritableImage(WIDTH, HEIGHT);
    /** The dirt without tunnels: each layer's color with a regular pattern of dots, in staggered rows. */
    private final int[] dirtPixels = makeDirt();

    private static int[] makeDirt() {
        int[] px = new int[WIDTH * HEIGHT];
        for (int y = DIRT_TOP; y < HEIGHT; y++) {
            int layer = layerAtRow(y / CELL);
            int next = layer + 1 < LAYER_START_ROWS.length ? LAYER_START_ROWS[layer + 1] * CELL : HEIGHT;
            for (int x = 0; x < WIDTH; x++) {
                Color c = LAYER_COLORS[layer];
                boolean dot = y % 4 == 1 && (x + (y / 4 % 2) * 2) % 4 == 0;
                if (dot) {
                    c = LAYER_SPECKS[layer];
                }
                // A darker line where one layer meets the next
                if (y == next - 1 && layer + 1 < LAYER_START_ROWS.length) {
                    c = LAYER_SPECKS[layer];
                }
                px[y * WIDTH + x] = 0xFF000000 | ((int) (c.getRed() * 255) << 16)
                        | ((int) (c.getGreen() * 255) << 8) | (int) (c.getBlue() * 255);
            }
        }
        return px;
    }

    private static int layerAtRow(int row) {
        int layer = 0;
        for (int i = 0; i < LAYER_START_ROWS.length; i++) {
            if (row >= LAYER_START_ROWS[i]) {
                layer = i;
            }
        }
        return layer;
    }

    private void drawGame(GraphicsContext g) {
        drawSkyAndDirt(g, game);
        for (Rock r : game.rocks) {
            drawRock(g, r);
        }
        if (game.bonusShowing && (game.bonusTicks > 120 || game.bonusTicks / 6 % 2 == 0)) {
            drawField(g, RADISH, game.bonusX + 2, game.bonusY + 1, 12, 15);
        }
        for (Critter c : game.critters) {
            drawCritter(g, c);
        }
        drawPumpLine(g);
        drawMiner(g);
        // Rocks in the air go over the critters they land on
        for (Rock r : game.rocks) {
            if (r.state == RockState.FALL) {
                drawRock(g, r);
            }
        }
        for (double[] p : game.popups) {
            g.setFill(TEXT);
            String text = String.valueOf((int) p[2]);
            double w = PixelFont.pixelTextWidth(text, 2);
            PixelFont.drawPixelText(g, text, (p[0] + CELL / 2.0) * SCALE - w / 2, HUD_HEIGHT + p[1] * SCALE + 8, 2);
        }
        drawHud(g);
        if ((game.walkingIn || game.readyTicks < READY_TICKS) && !game.gameOver) {
            g.setFill(TEXT);
            PixelFont.drawPixelTextCentered(g, "ROUND " + game.round, HUD_HEIGHT + 4 * CELL * SCALE, 4);
            g.setFill(TITLE_COLOR);
            PixelFont.drawPixelTextCentered(g, "READY!", HUD_HEIGHT + 4 * CELL * SCALE + 40, 3);
        }
        if (game.roundClear) {
            g.setFill(TITLE_COLOR);
            PixelFont.drawPixelTextCentered(g, "ROUND CLEAR!", HUD_HEIGHT + 4 * CELL * SCALE, 4);
        }
        if (game.gameOver) {
            g.setFill(Color.rgb(0, 0, 0, 0.6));
            g.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);
            g.setFill(LABEL);
            PixelFont.drawPixelTextCentered(g, "GAME OVER", CANVAS_HEIGHT / 2 - 50, 6);
            g.setFill(TEXT);
            PixelFont.drawPixelTextCentered(g, "ENTER: PLAY AGAIN", CANVAS_HEIGHT / 2 + 20, 2);
            PixelFont.drawPixelTextCentered(g, "ESC: TITLE", CANVAS_HEIGHT / 2 + 44, 2);
        }
    }

    /**
     * How far the screen is between the last tick and the next (0 to 1). Things are drawn that far between
     * where they were and where they are, so movement looks smooth on any screen refresh rate.
     */
    private double between() {
        return Math.max(0, Math.min(1, timeOwed * 60));
    }

    private double lerp(double from, double to) {
        return Math.abs(to - from) > CELL ? to : from + (to - from) * between(); // no smoothing across jumps
    }

    private void drawRock(GraphicsContext g, Rock r) {
        switch (r.state) {
            case SOLID -> drawField(g, ROCK, r.x, r.y, CELL, CELL);
            case FALL -> drawField(g, ROCK, r.x, lerp(r.prevY, r.y), CELL, CELL);
            case WOBBLE -> drawField(g, ROCK, r.x + (r.timer / 4 % 2 == 0 ? -1 : 1), r.y, CELL, CELL);
            case BREAK -> {
                int frame = Math.min(ROCK_BREAK.length - 1,
                        (ROCK_BREAK_TICKS - r.timer) * ROCK_BREAK.length / ROCK_BREAK_TICKS);
                if (frame < 2) {
                    drawField(g, ROCK, r.x, r.y, CELL, CELL);
                }
                drawField(g, ROCK_BREAK[frame], r.x - 4, r.y - 4, 24, 24);
            }
            default -> { }
        }
    }

    private void drawCritter(GraphicsContext g, Critter c) {
        double x = lerp(c.prevX, c.x), y = lerp(c.prevY, c.y);
        double cx = x + CELL / 2.0, bottom = y + CELL;
        boolean mole = c.type == CritterType.MOLE;
        Image img = mole ? MOLE_WALK[c.animTicks / 8 % MOLE_WALK.length] : GHOST[0];
        double w = mole ? 21 : 20, h = mole ? 14 : 20;
        if (!mole) {
            w = 18;
            h = 18;
        }
        // The mole faces right in its picture, the ghost faces left
        boolean flip = mole ? c.dir == Dir.LEFT : c.dir == Dir.RIGHT;
        switch (c.state) {
            case WALK -> drawFacing(g, img, cx - w / 2, bottom - h, w, h, flip);
            case DRIFT -> {
                g.setGlobalAlpha(0.45 + 0.15 * Math.sin(c.animTicks * 0.2));
                drawFacing(g, mole ? img : GHOST[1], cx - w / 2, bottom - h, w, h, flip);
                g.setGlobalAlpha(1);
            }
            case INFLATED -> {
                double grow = 1 + 0.28 * c.inflate;
                double gw = w * grow, gh = h * grow;
                drawFacing(g, mole ? MOLE_WALK[0] : GHOST[1], cx - gw / 2, y + CELL / 2.0 - gh / 2, gw, gh, flip);
            }
            case POPPED -> {
                if (c.stateTicks < POP_TICKS) {
                    int frame = Math.min(POOF.length - 1, c.stateTicks * POOF.length / POP_TICKS);
                    drawField(g, POOF[frame], cx - 14, y + CELL / 2.0 - 15, 28, 30);
                }
            }
            case CRUSHED -> {
                boolean rockGone = c.crushedBy == null || c.crushedBy.state == RockState.GONE;
                if (!rockGone) {
                    if (mole) {
                        drawField(g, MOLE_FLAT, cx - 12, bottom - 9 + 4, 24, 9);
                    } else {
                        drawField(g, GHOST[1], cx - 10, bottom - 6 + 4, 20, 6);
                    }
                }
            }
        }
    }

    private static void drawFacing(GraphicsContext g, Image img, double fx, double fy, double fw, double fh, boolean flip) {
        drawField(g, img, fx, fy, flip ? -fw : fw, fh);
    }

    private void drawPumpLine(GraphicsContext g) {
        double[] tip = game.pumpTip();
        if (tip == null) {
            return;
        }
        double sx = (lerp(game.prevMinerX, game.minerX) + CELL / 2.0 + game.facing.dx * 6) * SCALE;
        double sy = HUD_HEIGHT + (lerp(game.prevMinerY, game.minerY) + CELL / 2.0 + game.facing.dy * 6) * SCALE;
        double tx = tip[0] * SCALE, ty = HUD_HEIGHT + tip[1] * SCALE;
        g.setStroke(PUMP_LINE);
        g.setLineWidth(2);
        g.strokeLine(sx, sy, tx, ty);
        // A small arrow-shaped tip
        double px = -game.facing.dy, py = game.facing.dx; // across the line
        g.setFill(PUMP_LINE);
        g.fillPolygon(new double[]{tx + game.facing.dx * 6, tx + px * 5, tx - px * 5},
                new double[]{ty + game.facing.dy * 6, ty + py * 5, ty - py * 5}, 3);
    }

    private void drawMiner(GraphicsContext g) {
        Dir side = game.facing.horizontal() ? game.facing : game.lastHorizontal();
        boolean flip = side == Dir.LEFT;
        Image frame;
        if (game.dying) {
            if (game.deathTicks > 75 && game.deathTicks / 4 % 2 == 0) {
                return; // blinks out at the end
            }
            frame = MINER_DEATH[Math.min(MINER_DEATH.length - 1, game.deathTicks / 12)];
        } else if (game.pumpOut) {
            int swing = game.pumpAnimTicks > 0 ? Math.min(5, (10 - game.pumpAnimTicks) * 6 / 10) : 0;
            frame = switch (game.facing) {
                case UP -> MINER_UP[0];
                case DOWN -> MINER_DOWN[swing];
                default -> MINER_SWING[swing];
            };
        } else if (game.minerMoving) {
            int t = game.minerAnimTicks;
            frame = switch (game.facing) {
                case UP -> MINER_UP[t / 6 % MINER_UP.length];
                case DOWN -> MINER_DOWN[t / 5 % MINER_DOWN.length];
                default -> game.minerDigging ? MINER_SWING[t / 5 % MINER_SWING.length] : MINER_WALK[t / 6 % MINER_WALK.length];
            };
        } else {
            frame = game.readyTicks < READY_TICKS ? MINER_IDLE[0] : MINER_IDLE[game.ticks / 8 % MINER_IDLE.length];
        }
        drawFacing(g, frame, lerp(game.prevMinerX, game.minerX), lerp(game.prevMinerY, game.minerY), CELL, CELL, flip);
    }

    private void drawHud(GraphicsContext g) {
        g.setFill(Color.BLACK);
        g.fillRect(0, 0, CANVAS_WIDTH, HUD_HEIGHT);
        g.fillRect(0, CANVAS_HEIGHT - HUD_HEIGHT, CANVAS_WIDTH, HUD_HEIGHT);
        g.setFill(LABEL);
        PixelFont.drawPixelText(g, "SCORE", 12, 2, 2);
        double hiX = CANVAS_WIDTH / 2 - PixelFont.pixelTextWidth("HI-SCORE", 2) / 2;
        PixelFont.drawPixelText(g, "HI-SCORE", hiX, 2, 2);
        g.setFill(TEXT);
        PixelFont.drawPixelText(g, String.valueOf(game.score), 12, 17, 2);
        PixelFont.drawPixelText(g, String.valueOf(highScore), hiX, 17, 2);
        // Spare lives along the bottom, the round on the right
        int spare = Math.max(0, game.lives - (game.dying ? 1 : 0) - 1);
        for (int i = 0; i < spare; i++) {
            g.drawImage(MINER_IDLE[0], 10 + i * 30, CANVAS_HEIGHT - HUD_HEIGHT + 2, 28, 28);
        }
        g.setFill(TITLE_COLOR);
        String round = "ROUND " + game.round;
        PixelFont.drawPixelText(g, round, CANVAS_WIDTH - 12 - PixelFont.pixelTextWidth(round, 2), CANVAS_HEIGHT - 23, 2);
    }

    private void drawTitle(GraphicsContext g) {
        drawSkyAndDirt(g, null);
        g.setFill(Color.rgb(0, 0, 0, 0.55));
        g.fillRect(0, HUD_HEIGHT + DIRT_TOP * SCALE, CANVAS_WIDTH, (HEIGHT - DIRT_TOP) * SCALE);
        g.setFill(TITLE_COLOR);
        PixelFont.drawPixelTextCentered(g, "MOLE MINER", 120, 6);

        // The cast
        double y = 220;
        drawCast(g, MINER_IDLE[titleTicks / 8 % MINER_IDLE.length], 40, 40, y, "THE MINER");
        drawCast(g, MOLE_WALK[titleTicks / 8 % MOLE_WALK.length], 42, 28, y + 50, "MOLE");
        drawCast(g, GHOST[titleTicks / 30 % 2], 36, 36, y + 100, "GHOST");
        drawCast(g, ROCK, 32, 32, y + 150, "ROCK");

        g.setFill(TEXT);
        PixelFont.drawPixelTextCentered(g, "ARROWS: MOVE   SPACE: PUMP", 430, 2);
        if (titleTicks / 30 % 2 == 0) {
            g.setFill(TITLE_COLOR);
            PixelFont.drawPixelTextCentered(g, "PRESS SPACE TO START", 470, 2);
        }
        g.setFill(LABEL);
        PixelFont.drawPixelText(g, "HI-SCORE", 12, 2, 2);
        g.setFill(TEXT);
        PixelFont.drawPixelText(g, String.valueOf(highScore), 12, 17, 2);
    }

    private void drawCast(GraphicsContext g, Image img, double w, double h, double y, String name) {
        double x = CANVAS_WIDTH / 2 - 110;
        if (img != null) {
            g.drawImage(img, x - w / 2, y - h / 2 + 7, w, h);
        }
        g.setFill(TEXT);
        PixelFont.drawPixelText(g, name, x + 40, y, 3);
    }

    // ---------------------------------------------------------------- for testing

    MoleMinerGame game() {
        return game;
    }

    void startForTest() {
        startGame();
    }

    void drawNow() {
        draw();
    }
}
