package edu.farmingdale.csc311capstone;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.BoundingBox;
import javafx.geometry.Bounds;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Pane;
import javafx.scene.media.AudioClip;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.net.URL;

/**
 * The TV switching off when the player quits a TV game: the off click, the picture squashes
 * into a bright line, the line shrinks to a dot and fades, then the screen stays black for a
 * moment before the game goes back to the menu.
 *
 * <pre>
 *   TvPowerOff.play(screenPane, insertAt, x, y, w, h, () -> SceneSwitcher.showMenu(root));
 * </pre>
 */
public final class TvPowerOff {

    private static final String OFF_SOUND = "/edu/farmingdale/csc311capstone/TvIntro/tv-off.mp3";

    // timings (ms)
    private static final double SQUASH_MS = 160;     // the picture squashes into a line
    private static final double SHRINK_MS = 130;     // the line shrinks to a dot
    private static final double FADE_MS = 300;       // the dot fades out
    private static final double DARK_MS = 2000;      // then black, before going back to the menu

    private static AudioClip offSound;   // held here so the click isn't cut off while it plays

    private TvPowerOff() { }

    /**
     * Turns the TV off over its screen.
     *
     * @param parent    the pane holding the TV's screen; its look right now is what gets switched off
     * @param insertAt  where in parent's children the effect goes (under the TV frame and CRT glass,
     *                  over the game), or -1 for on top
     * @param x,y,w,h   the screen's area inside parent
     * @param onDone    runs once the screen has been black for a moment
     * @param hideWhileCapturing nodes over the screen (a TV frame, CRT glass) left out of the picture
     */
    public static void play(Pane parent, int insertAt, double x, double y, double w, double h,
                            Runnable onDone, Node... hideWhileCapturing) {
        URL click = TvPowerOff.class.getResource(OFF_SOUND);
        if (click != null) {
            try {
                offSound = new AudioClip(click.toExternalForm());
                offSound.play();
            } catch (RuntimeException e) {
                System.err.println("TV off sound is off: " + e.getMessage());
            }
        }

        Pane overlay = new Pane();
        overlay.setLayoutX(x);
        overlay.setLayoutY(y);
        overlay.setPrefSize(w, h);
        overlay.setMinSize(w, h);
        overlay.setMaxSize(w, h);
        overlay.setClip(new Rectangle(w, h));
        overlay.setOnMouseClicked(e -> e.consume());      // nothing to click while it switches off
        overlay.setOnMousePressed(e -> e.consume());

        Rectangle black = new Rectangle(w, h, Color.BLACK);
        ImageView picture = capture(parent, x, y, w, h, hideWhileCapturing);
        ColorAdjust glow = new ColorAdjust();
        picture.setEffect(glow);

        Rectangle line = new Rectangle(w, Math.max(3, Math.round(h * 0.008)), Color.WHITE);
        line.setY(Math.round(h / 2 - line.getHeight() / 2));
        line.setOpacity(0);

        overlay.getChildren().addAll(black, picture, line);
        if (insertAt < 0 || insertAt > parent.getChildren().size()) {
            parent.getChildren().add(overlay);
        } else {
            parent.getChildren().add(insertAt, overlay);
        }

        double lineAt = SQUASH_MS;
        double dotAt = lineAt + SHRINK_MS;
        double goneAt = dotAt + FADE_MS;
        new Timeline(
                // the picture squashes toward the middle and goes bright
                new KeyFrame(Duration.millis(lineAt),
                        new KeyValue(picture.scaleYProperty(), 0.006, Interpolator.EASE_IN),
                        new KeyValue(glow.brightnessProperty(), 0.9, Interpolator.EASE_IN),
                        new KeyValue(picture.opacityProperty(), 1),
                        new KeyValue(line.opacityProperty(), 0),
                        new KeyValue(line.scaleXProperty(), 1)),
                // ...into a white line, which shrinks to a dot
                new KeyFrame(Duration.millis(lineAt + 1),
                        new KeyValue(picture.opacityProperty(), 0, Interpolator.DISCRETE),
                        new KeyValue(line.opacityProperty(), 1, Interpolator.DISCRETE)),
                new KeyFrame(Duration.millis(dotAt),
                        new KeyValue(line.scaleXProperty(), 0.015, Interpolator.EASE_IN),
                        new KeyValue(line.opacityProperty(), 1)),
                // the dot fades, and the screen stays black
                new KeyFrame(Duration.millis(goneAt),
                        new KeyValue(line.opacityProperty(), 0, Interpolator.EASE_OUT)),
                new KeyFrame(Duration.millis(goneAt + DARK_MS), e -> {
                    parent.getChildren().remove(overlay);
                    if (onDone != null) {
                        onDone.run();
                    }
                })).play();
    }

    /** A picture of the screen area as it looks now (without the nodes given), sized to fill it. */
    private static ImageView capture(Pane parent, double x, double y, double w, double h, Node... hide) {
        ImageView view = new ImageView();
        view.setFitWidth(w);
        view.setFitHeight(h);
        view.setPreserveRatio(false);
        view.setSmooth(false);                          // keep the pixel art crisp
        boolean[] wasVisible = new boolean[hide.length];
        try {
            for (int i = 0; i < hide.length; i++) {
                wasVisible[i] = hide[i].isVisible();
                hide[i].setVisible(false);
            }
            SnapshotParameters params = new SnapshotParameters();
            params.setFill(Color.BLACK);
            WritableImage shot = parent.snapshot(params, null);
            // The picture covers the pane's bounds in its parent; crop it to the screen area.
            Bounds all = parent.getBoundsInParent();
            Bounds screen = parent.localToParent(new BoundingBox(x, y, w, h));
            view.setImage(shot);
            view.setViewport(new Rectangle2D(screen.getMinX() - all.getMinX(), screen.getMinY() - all.getMinY(),
                    screen.getWidth(), screen.getHeight()));
        } catch (RuntimeException e) {
            System.err.println("Couldn't capture the screen for the TV switching off: " + e.getMessage());
        } finally {
            for (int i = 0; i < hide.length; i++) {
                hide[i].setVisible(wasVisible[i]);
            }
        }
        return view;
    }
}
