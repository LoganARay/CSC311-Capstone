package edu.farmingdale.csc311capstone;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.net.URL;
import java.util.function.Consumer;

/**
 * The loading screen a TV game shows when it opens:
 * <ol>
 *   <li>the TV powers on (click sound, a bright line that opens up into the picture),</li>
 *   <li>a broadcast test card plays for about 5 seconds with a glitchy error sound,</li>
 *   <li>static, and the game's menu is there when the static clears.</li>
 * </ol>
 * The static is the game's own (each TV already has static with sound), so the game passes
 * a function that starts it. Any key or click skips straight to the static.
 *
 * <pre>
 *   intro = TvBootIntro.play(screenPane, insertAt, x, y, w, h,
 *           atPeak -> tv.staticBurst(300, 500, 700, atPeak, null),
 *           () -> startMusic());
 *   // in the game's key handler:  if (intro.isRunning()) { intro.skip(); return; }
 *   // when leaving the game:      intro.stop();
 * </pre>
 */
public final class TvBootIntro {

    private static final String FOLDER = "/edu/farmingdale/csc311capstone/TvIntro/";
    private static final String POWER_ON_SOUND = FOLDER + "tv-on.mp3";
    private static final String TEST_CARD_VIDEO = FOLDER + "test-card.mp4";
    private static final String TEST_CARD_STILL = FOLDER + "test-card.jpg";   // shown until the video is moving
    private static final String ERROR_SOUND = FOLDER + "glitch.mp3";

    // timings (ms). The power-on click in tv-on.mp3 starts right away.
    private static final double LINE_AT_MS = 20;        // a thin bright line appears
    private static final double LINE_MS = 40;           // ...and stretches across the screen
    private static final double OPEN_MS = 110;          // then opens up into the picture
    private static final double SETTLE_MS = 250;        // the washed-out picture settles to normal
    private static final double TEST_CARD_MS = 5000;    // how long the test card stays on
    private static final double ERROR_VOLUME = 0.7;
    private static final double SOUND_FADE_MS = 300;    // the error sound fades under the static

    private final Pane overlay = new Pane();
    private final Pane picture = new Pane();
    private final Rectangle line = new Rectangle();
    private final ColorAdjust glow = new ColorAdjust();
    private final Consumer<Runnable> startStatic;
    private final Runnable onDone;

    private Timeline timeline;
    private MediaPlayer video;
    private MediaPlayer errorSound;
    private AudioClip powerOnSound;
    private boolean staticStarted;
    private boolean running = true;

    private TvBootIntro(Consumer<Runnable> startStatic, Runnable onDone) {
        this.startStatic = startStatic;
        this.onDone = onDone;
    }

    /**
     * Starts the intro over the TV's screen.
     *
     * @param parent      the pane holding the TV's screen
     * @param insertAt    where in parent's children the intro goes (under the TV frame and CRT glass,
     *                    over the game), or -1 for on top
     * @param x,y,w,h     the screen's area inside parent
     * @param startStatic starts the game's static; must run the given Runnable when the static is at full strength
     * @param onDone      runs when the intro is gone (the menu is showing under the static)
     */
    public static TvBootIntro play(Pane parent, int insertAt, double x, double y, double w, double h,
                                   Consumer<Runnable> startStatic, Runnable onDone) {
        TvBootIntro intro = new TvBootIntro(startStatic, onDone);
        intro.build(w, h);
        intro.overlay.setLayoutX(x);
        intro.overlay.setLayoutY(y);
        if (insertAt < 0 || insertAt > parent.getChildren().size()) {
            parent.getChildren().add(intro.overlay);
        } else {
            parent.getChildren().add(insertAt, intro.overlay);
        }
        intro.start();
        return intro;
    }

    /** True until the intro has handed the screen back to the game. */
    public boolean isRunning() {
        return running;
    }

    /** Jumps to the static (a key or click during the intro). */
    public void skip() {
        if (running && !staticStarted) {
            if (timeline != null) {
                timeline.stop();
            }
            picture.setScaleY(1);
            line.setOpacity(0);
            beginStatic();
        }
    }

    /** Stops everything at once, e.g. when the player leaves the game during the intro. */
    public void stop() {
        if (timeline != null) {
            timeline.stop();
        }
        if (powerOnSound != null) {
            powerOnSound.stop();
        }
        dispose(video);
        dispose(errorSound);
        video = null;
        errorSound = null;
        if (overlay.getParent() instanceof Pane parent) {
            parent.getChildren().remove(overlay);
        }
        running = false;
    }

    // ------------------------------------------------------------------ building

    private void build(double w, double h) {
        overlay.setPrefSize(w, h);
        overlay.setMinSize(w, h);
        overlay.setMaxSize(w, h);
        overlay.setClip(new Rectangle(w, h));
        overlay.setOnMouseClicked(e -> skip());   // also keeps clicks away from the game underneath

        Rectangle black = new Rectangle(w, h, Color.BLACK);

        picture.setPrefSize(w, h);
        picture.setScaleY(0.005);                 // starts as a sliver; opens up when the TV comes on
        picture.setOpacity(0);
        picture.setEffect(glow);
        // A still of the test card sits behind the video, so the test card always shows,
        // even while the video is still loading or if it can't play on this computer.
        picture.getChildren().add(new Rectangle(w, h, Color.web("#8a96a3")));
        URL still = TvBootIntro.class.getResource(TEST_CARD_STILL);
        if (still != null) {
            ImageView stillView = new ImageView(new Image(still.toExternalForm()));
            stillView.setFitWidth(w);
            stillView.setFitHeight(h);
            stillView.setPreserveRatio(false);
            stillView.setSmooth(true);
            picture.getChildren().add(stillView);
        } else {
            System.err.println("Missing intro file: " + TEST_CARD_STILL);
        }

        Media testCard = media(TEST_CARD_VIDEO);
        if (testCard != null) {
            try {
                MediaPlayer player = new MediaPlayer(testCard);
                video = player;
                player.setMute(true);
                player.setCycleCount(MediaPlayer.INDEFINITE);
                MediaView view = new MediaView(player);
                view.setFitWidth(w);
                view.setFitHeight(h);
                view.setPreserveRatio(false);
                view.setSmooth(true);
                view.setVisible(false);   // the still shows until the first video frame is up
                // Play once the video has loaded (play() before that is sometimes dropped).
                player.setOnReady(() -> {
                    if (running && video == player) {
                        player.play();
                    }
                });
                player.currentTimeProperty().addListener((obs, was, now) -> {
                    if (!view.isVisible() && now.toMillis() > 0) {
                        view.setVisible(true);
                    }
                });
                player.setOnError(() -> System.err.println("Test card video can't play, showing the still: "
                        + player.getError()));
                player.setOnStalled(() -> System.err.println("Test card video stalled, showing the still."));
                view.setOnError(e -> System.err.println("Test card video can't be shown: " + e.getMediaError()));
                picture.getChildren().add(view);
            } catch (RuntimeException e) {
                System.err.println("Test card video is off, showing the still: " + e.getMessage());
                video = null;
            }
        }

        line.setWidth(w);
        line.setHeight(Math.max(2, h * 0.006));
        line.setY(h / 2 - line.getHeight() / 2);
        line.setFill(Color.WHITE);
        line.setScaleX(0);
        line.setOpacity(0);

        overlay.getChildren().addAll(black, picture, line);

        URL click = TvBootIntro.class.getResource(POWER_ON_SOUND);
        if (click != null) {
            try {
                powerOnSound = new AudioClip(click.toExternalForm());
            } catch (RuntimeException e) {
                System.err.println("TV power-on sound is off: " + e.getMessage());
            }
        }
        Media error = media(ERROR_SOUND);
        if (error != null) {
            try {
                errorSound = new MediaPlayer(error);
                errorSound.setVolume(ERROR_VOLUME);
            } catch (RuntimeException e) {
                System.err.println("Test card sound is off: " + e.getMessage());
                errorSound = null;
            }
        }
    }

    // ------------------------------------------------------------------ playing

    private void start() {
        if (powerOnSound != null) {
            powerOnSound.play();
        }
        double open = LINE_AT_MS + LINE_MS;
        double end = open + TEST_CARD_MS;
        timeline = new Timeline(
                // black screen, then a thin bright line stretches out from the middle
                new KeyFrame(Duration.millis(LINE_AT_MS),
                        new KeyValue(line.opacityProperty(), 1, Interpolator.DISCRETE),
                        new KeyValue(line.scaleXProperty(), 0)),
                new KeyFrame(Duration.millis(open),
                        e -> {
                            picture.setOpacity(1);
                            if (errorSound != null) {
                                errorSound.play();
                            }
                        },
                        new KeyValue(line.scaleXProperty(), 1), new KeyValue(line.opacityProperty(), 1),
                        new KeyValue(picture.scaleYProperty(), 0.005), new KeyValue(glow.brightnessProperty(), 0.9)),
                // the line opens up into the test card, which starts out washed out and settles
                new KeyFrame(Duration.millis(open + OPEN_MS),
                        new KeyValue(picture.scaleYProperty(), 1), new KeyValue(line.opacityProperty(), 0)),
                new KeyFrame(Duration.millis(open + OPEN_MS + SETTLE_MS),
                        new KeyValue(glow.brightnessProperty(), 0)),
                // after the test card: static into the game
                new KeyFrame(Duration.millis(end), e -> beginStatic()));
        timeline.play();
    }

    private void beginStatic() {
        if (staticStarted) {
            return;
        }
        staticStarted = true;
        if (errorSound != null) {
            MediaPlayer fading = errorSound;
            new Timeline(new KeyFrame(Duration.millis(SOUND_FADE_MS),
                    new KeyValue(fading.volumeProperty(), 0.15))).play();
        }
        startStatic.accept(this::finish);
    }

    /** The static is at full strength: take the test card away and hand the screen to the game. */
    private void finish() {
        if (!running) {
            return;
        }
        stop();
        if (onDone != null) {
            onDone.run();
        }
    }

    // ------------------------------------------------------------------ helpers

    private static Media media(String path) {
        URL url = TvBootIntro.class.getResource(path);
        if (url == null) {
            System.err.println("Missing intro file: " + path);
            return null;
        }
        try {
            return new Media(url.toExternalForm());
        } catch (RuntimeException e) {
            System.err.println("Can't play " + path + ": " + e.getMessage());
            return null;
        }
    }

    private static void dispose(MediaPlayer player) {
        if (player != null) {
            player.stop();
            player.dispose();
        }
    }
}
