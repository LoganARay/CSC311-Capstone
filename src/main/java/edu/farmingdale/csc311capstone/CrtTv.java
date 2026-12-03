package edu.farmingdale.csc311capstone;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Paint;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;
import javafx.stage.Screen;

import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The old CRT TV a game plays inside: the TV picture, the screen area the game draws in,
 * and the CRT effect on top (scanlines, phosphor stripes, dark edges, glare, a slowly
 * rolling band and a little flicker), plus bursts of TV static with sound.
 *
 * How a game uses it:
 * <pre>
 *   CrtTv tv = new CrtTv(root);              // root = the game's StackPane from FXML
 *   tv.screen().getChildren().add(canvas);   // draw the game in tv.screenWidth() x tv.screenHeight()
 *   // every frame (in an AnimationTimer):  tv.animate(now);
 *   tv.staticBurst(400, 600, 800, () -> ..., null);   // static, with something happening at its peak
 * </pre>
 *
 * Same TV picture, effect and static as the Snake game (Snake still has its own copy).
 */
public final class CrtTv {

    // ------------------------------------------------------------------ the TV picture
    // Measured in pixels on tv.png. If you swap in a different TV picture, update these.
    private static final String TV_IMAGE = "/edu/farmingdale/csc311capstone/SnakeGraphics/tv.png";
    private static final double TV_W = 1404;
    private static final double TV_H = 954;
    private static final double SCREEN_X = 199;
    private static final double SCREEN_Y = 93;
    private static final double SCREEN_W = 1021;
    private static final double SCREEN_H = 769;
    /** The TV takes up at most this much of the monitor. */
    private static final double MAX_SCREEN_FRACTION = 0.85;

    // ------------------------------------------------------------------ CRT effect
    private static final int SCANLINE_GAP = 3;
    private static final double SCANLINE_DARKNESS = 0.22;
    private static final double PHOSPHOR_STRENGTH = 0.05;
    private static final double VIGNETTE_DARKNESS = 0.55;
    private static final double GLARE_STRENGTH = 0.10;
    private static final double ROLL_SECONDS = 7;
    private static final double ROLL_BRIGHTNESS = 0.05;
    private static final double FLICKER = 0.05;

    // ------------------------------------------------------------------ static
    private static final String STATIC_SOUND = "/edu/farmingdale/csc311capstone/SnakeSounds/static.mp3";
    private static final double STATIC_STRENGTH = 0.85;
    private static final int STATIC_FRAMES = 8;

    private final Pane tvPane = new Pane();
    private final Rectangle glass = new Rectangle();
    private final Pane screen = new Pane();
    private final Pane crtLayer = new Pane();
    private final Canvas crtStatic = new Canvas();
    private final Canvas crtGlass = new Canvas();
    private final Rectangle rollBar = new Rectangle();
    private final List<Image> staticFrames = new ArrayList<>();
    private final double screenW;
    private final double screenH;

    // the static burst that's running (null when none)
    private Burst burst;
    private MediaPlayer staticPlayer;
    private Media staticSound;

    private record Burst(long startedAt, long fadeInMs, long holdMs, long fadeOutMs,
                         Runnable atPeak, Runnable atEnd, boolean[] peakDone) { }

    /** Builds the TV inside root, sized to fit the monitor. */
    public CrtTv(StackPane root) {
        var monitor = Screen.getPrimary().getVisualBounds();
        double scale = Math.min(1.0, MAX_SCREEN_FRACTION * Math.min(
                monitor.getWidth() / TV_W, monitor.getHeight() / TV_H));
        double tvW = TV_W * scale;
        double tvH = TV_H * scale;
        screenW = Math.floor(SCREEN_W * scale);
        screenH = Math.floor(SCREEN_H * scale);
        double sx = Math.round(SCREEN_X * scale);
        double sy = Math.round(SCREEN_Y * scale);

        tvPane.setMinSize(tvW, tvH);
        tvPane.setPrefSize(tvW, tvH);
        tvPane.setMaxSize(tvW, tvH);

        glass.setX(sx);
        glass.setY(sy);
        glass.setWidth(screenW);
        glass.setHeight(screenH);
        glass.setFill(Color.BLACK);

        screen.setLayoutX(sx);
        screen.setLayoutY(sy);
        screen.setPrefSize(screenW, screenH);
        screen.setClip(new Rectangle(screenW, screenH));

        ImageView tvImage = new ImageView(loadImage(TV_IMAGE));
        tvImage.setFitWidth(tvW);
        tvImage.setPreserveRatio(true);
        tvImage.setSmooth(true);
        tvImage.setMouseTransparent(true);

        crtLayer.setMouseTransparent(true);       // clicks go through to the game
        crtLayer.setLayoutX(sx);
        crtLayer.setLayoutY(sy);
        crtLayer.setPrefSize(screenW, screenH);
        crtLayer.setClip(new Rectangle(screenW, screenH));
        crtStatic.setWidth(screenW);
        crtStatic.setHeight(screenH);
        crtStatic.setVisible(false);
        crtGlass.setWidth(screenW);
        crtGlass.setHeight(screenH);
        crtLayer.getChildren().addAll(crtStatic, crtGlass, rollBar);

        tvPane.getChildren().addAll(glass, screen, tvImage, crtLayer);
        root.getChildren().add(tvPane);

        drawCrtGlass();
        makeStaticFrames();
        URL sound = CrtTv.class.getResource(STATIC_SOUND);
        if (sound != null) {
            try {
                staticSound = new Media(sound.toExternalForm());
            } catch (RuntimeException e) {
                System.err.println("TV static sound is off: " + e.getMessage());
            }
        }
    }

    // ------------------------------------------------------------------ for the game

    /** The area inside the TV's screen. Add the game's canvas (and anything else) here. */
    public Pane screen() { return screen; }

    public double screenWidth() { return screenW; }
    public double screenHeight() { return screenH; }

    /** What fills the glass behind the game (black by default). */
    public void setGlassFill(Paint paint) {
        glass.setFill(paint);
    }

    /** Call every frame: moves the rolling band, flickers the glass, and runs any static burst. */
    public void animate(long now) {
        double band = rollBar.getHeight();
        double trip = (now / 1e9 % ROLL_SECONDS) / ROLL_SECONDS;
        rollBar.setTranslateY(-band + trip * (screenH + band));
        crtGlass.setOpacity(1 - FLICKER * Math.random());
        runBurst(now);
    }

    /**
     * A burst of static (with its sound) that fades in, holds and fades out.
     * atPeak runs when it's at full strength (a good moment to change what's on screen),
     * atEnd when it's gone. Either can be null.
     */
    public void staticBurst(long fadeInMs, long holdMs, long fadeOutMs, Runnable atPeak, Runnable atEnd) {
        stopStaticSound();
        burst = new Burst(System.nanoTime(), fadeInMs, holdMs, fadeOutMs, atPeak, atEnd, new boolean[1]);
        if (staticSound != null) {
            try {
                staticPlayer = new MediaPlayer(staticSound);
                staticPlayer.setVolume(0);
                staticPlayer.play();
            } catch (RuntimeException e) {
                staticPlayer = null;
            }
        }
    }

    /** True while static is on screen. */
    public boolean isStaticRunning() {
        return burst != null;
    }

    /** Stops the static (picture and sound), e.g. when leaving the game. */
    public void stop() {
        burst = null;
        crtStatic.setVisible(false);
        stopStaticSound();
    }

    // ------------------------------------------------------------------ static

    private void runBurst(long now) {
        Burst b = burst;
        if (b == null) {
            return;
        }
        double ms = (now - b.startedAt()) / 1e6;
        double fadeOutAt = b.fadeInMs() + b.holdMs();
        double strength;
        if (ms < b.fadeInMs()) {
            strength = ms / b.fadeInMs();
        } else if (ms < fadeOutAt) {
            strength = 1;
        } else if (ms < fadeOutAt + b.fadeOutMs()) {
            strength = 1 - (ms - fadeOutAt) / b.fadeOutMs();
        } else {
            burst = null;
            crtStatic.setVisible(false);
            stopStaticSound();
            if (b.atEnd() != null) {
                b.atEnd().run();
            }
            return;
        }
        if (!b.peakDone()[0] && ms >= b.fadeInMs()) {
            b.peakDone()[0] = true;
            if (b.atPeak() != null) {
                b.atPeak().run();
            }
        }
        if (staticPlayer != null) {
            staticPlayer.setVolume(Math.max(0, Math.min(1, strength)));
        }
        drawStatic(strength);
    }

    private void drawStatic(double strength) {
        GraphicsContext g = crtStatic.getGraphicsContext2D();
        g.clearRect(0, 0, screenW, screenH);
        g.setImageSmoothing(false);
        g.setGlobalAlpha(STATIC_STRENGTH * strength);
        Image frame = staticFrames.get((int) (Math.random() * staticFrames.size()));
        g.drawImage(frame, 0, Math.random() * 6 - 3, screenW, screenH);
        g.setFill(Color.rgb(255, 255, 255, 0.35));
        for (int i = 0; i < 3; i++) {
            g.fillRect(0, Math.random() * screenH, screenW, 1 + Math.random() * 4);
        }
        g.setGlobalAlpha(1);
        crtStatic.setVisible(true);
        crtGlass.setOpacity(1 - (FLICKER + 0.4 * strength) * Math.random());
    }

    private void stopStaticSound() {
        if (staticPlayer != null) {
            staticPlayer.stop();
            staticPlayer.dispose();
            staticPlayer = null;
        }
    }

    /** Random snow pictures at a third of the screen's size (chunky pixels), made once. */
    private void makeStaticFrames() {
        int sw = Math.max(1, (int) (screenW / 3));
        int sh = Math.max(1, (int) (screenH / 3));
        Random random = new Random();
        for (int f = 0; f < STATIC_FRAMES; f++) {
            WritableImage frame = new WritableImage(sw, sh);
            PixelWriter pixels = frame.getPixelWriter();
            for (int y = 0; y < sh; y++) {
                for (int x = 0; x < sw; x++) {
                    int gray = random.nextInt(256);
                    pixels.setArgb(x, y, 0xFF000000 | gray << 16 | gray << 8 | gray);
                }
            }
            staticFrames.add(frame);
        }
    }

    // ------------------------------------------------------------------ the CRT glass

    /** Draws the parts of the CRT effect that don't move, once. */
    private void drawCrtGlass() {
        double w = screenW;
        double h = screenH;
        GraphicsContext g = crtGlass.getGraphicsContext2D();

        Color[] phosphor = {Color.rgb(255, 0, 0, PHOSPHOR_STRENGTH),
                Color.rgb(0, 255, 0, PHOSPHOR_STRENGTH), Color.rgb(0, 0, 255, PHOSPHOR_STRENGTH)};
        for (int col = 0; col < w; col++) {
            g.setFill(phosphor[col % 3]);
            g.fillRect(col, 0, 1, h);
        }
        g.setFill(Color.rgb(0, 0, 0, SCANLINE_DARKNESS));
        for (int row = 0; row < h; row += SCANLINE_GAP) {
            g.fillRect(0, row, w, 1);
        }
        g.setFill(new RadialGradient(0, 0, 0.5, 0.5, 0.75, true, CycleMethod.NO_CYCLE,
                new Stop(0.55, Color.TRANSPARENT), new Stop(1, Color.rgb(0, 0, 0, VIGNETTE_DARKNESS))));
        g.fillRect(0, 0, w, h);
        g.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(255, 255, 255, GLARE_STRENGTH)), new Stop(0.35, Color.TRANSPARENT)));
        g.fillRect(0, 0, w, h);

        rollBar.setWidth(w);
        rollBar.setHeight(h * 0.15);
        rollBar.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.TRANSPARENT), new Stop(0.5, Color.rgb(255, 255, 255, ROLL_BRIGHTNESS)),
                new Stop(1, Color.TRANSPARENT)));
    }

    private static Image loadImage(String path) {
        InputStream in = CrtTv.class.getResourceAsStream(path);
        if (in == null) {
            throw new IllegalStateException("Missing TV picture: " + path);
        }
        return new Image(in);
    }
}
