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
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.Image;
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
 * moment before the game goes back to the menu. In the black screen, like a reflection, you
 * can make out who was really playing: the snake was at the Blackjack table, and the masked
 * dealer was playing Snake.
 *
 * <pre>
 *   TvPowerOff.play(screenPane, insertAt, x, y, w, h, TvPowerOff.snakeReflection(w, h),
 *           () -> SceneSwitcher.showMenu(root));
 * </pre>
 */
public final class TvPowerOff {

    private static final String OFF_SOUND = "/edu/farmingdale/csc311capstone/TvIntro/tv-off.mp3";

    // timings (ms)
    private static final double SQUASH_MS = 160;     // the picture squashes into a line
    private static final double SHRINK_MS = 130;     // the line shrinks to a dot
    private static final double FADE_MS = 300;       // the dot fades out
    private static final double DARK_MS = 2000;      // then black, before going back to the menu
    private static final double REFLECT_IN_MS = 600;     // the reflection slowly shows in the dark glass
    private static final double REFLECT_OUT_MS = 350;    // ...and fades before the menu
    private static final double REFLECT_OPACITY = 0.15;
    private static final double REFLECT_RISE = 0.12;     // rises this much of the screen's height as it shows

    private static final String SNAKE_FACE = "/edu/farmingdale/csc311capstone/TvIntro/snake-face.png";
    private static final String DEALER_MASK = "/edu/farmingdale/csc311capstone/BlackJackGraphics/props/mask.png";

    private static AudioClip offSound;   // held here so the click isn't cut off while it plays

    private TvPowerOff() { }

    /**
     * Turns the TV off over its screen.
     *
     * @param parent    the pane holding the TV's screen; its look right now is what gets switched off
     * @param insertAt  where in parent's children the effect goes (under the TV frame and CRT glass,
     *                  over the game), or -1 for on top
     * @param x,y,w,h   the screen's area inside parent
     * @param reflection what shows faintly in the black screen (w x h), or null for nothing
     * @param onDone    runs once the screen has been black for a moment
     * @param hideWhileCapturing nodes over the screen (a TV frame, CRT glass) left out of the picture
     */
    public static void play(Pane parent, int insertAt, double x, double y, double w, double h,
                            Node reflection, Runnable onDone, Node... hideWhileCapturing) {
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
        if (reflection != null) {
            reflection.setOpacity(0);
            reflection.setTranslateY(Math.round(h * REFLECT_RISE));   // starts low, comes up into view
            reflection.setMouseTransparent(true);
            overlay.getChildren().add(1, reflection);     // in the black glass, under the picture
        }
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
                // the dot fades, and the screen stays black...
                new KeyFrame(Duration.millis(goneAt),
                        new KeyValue(line.opacityProperty(), 0, Interpolator.EASE_OUT)),
                // ...except for who was really playing, faint in the glass
                new KeyFrame(Duration.millis(goneAt + 150), reflectionAt(reflection, 0, h * REFLECT_RISE)),
                new KeyFrame(Duration.millis(goneAt + 150 + REFLECT_IN_MS), reflectionAt(reflection, REFLECT_OPACITY, 0)),
                new KeyFrame(Duration.millis(goneAt + DARK_MS - REFLECT_OUT_MS), reflectionAt(reflection, REFLECT_OPACITY)),
                new KeyFrame(Duration.millis(goneAt + DARK_MS - 50), reflectionAt(reflection, 0)),
                new KeyFrame(Duration.millis(goneAt + DARK_MS), e -> {
                    parent.getChildren().remove(overlay);
                    if (onDone != null) {
                        onDone.run();
                    }
                })).play();
    }

    private static KeyValue[] reflectionAt(Node reflection, double opacity) {
        return reflection == null ? new KeyValue[0]
                : new KeyValue[] {new KeyValue(reflection.opacityProperty(), opacity, Interpolator.EASE_BOTH)};
    }

    private static KeyValue[] reflectionAt(Node reflection, double opacity, double rise) {
        return reflection == null ? new KeyValue[0] : new KeyValue[] {
                new KeyValue(reflection.opacityProperty(), opacity, Interpolator.EASE_BOTH),
                new KeyValue(reflection.translateYProperty(), Math.round(rise), Interpolator.EASE_OUT)};
    }

    // ------------------------------------------------------------------ reflections

    /**
     * For Blackjack: the snake, its head filling most of the screen and its neck coming up from
     * the bottom, looking right at the screen, as if it was the one at the table.
     */
    public static Node snakeReflection(double w, double h) {
        Pane pane = new Pane();
        pane.setPrefSize(w, h);
        ImageView face = art(SNAKE_FACE, Math.round(h * 1.02));
        if (face != null) {
            double fw = face.getFitHeight() * face.getImage().getWidth() / face.getImage().getHeight();
            face.relocate(Math.round(w / 2 - fw / 2), Math.round(h * 0.06));   // neck runs off the bottom
            pane.getChildren().add(face);
        }
        return asReflection(pane);
    }

    /** For Snake: the masked dealer, looking out of the screen, as if he was the one playing. */
    public static Node dealerReflection(double w, double h) {
        Pane pane = new Pane();
        pane.setPrefSize(w, h);
        ImageView mask = art(DEALER_MASK, Math.round(h * 0.96));
        if (mask != null) {
            double mw = mask.getFitHeight() * mask.getImage().getWidth() / mask.getImage().getHeight();
            mask.relocate(Math.round(w / 2 - mw / 2), Math.round(h * 0.03));
            pane.getChildren().add(mask);
        }
        return asReflection(pane);
    }

    /** Pixel art at this height (crisp, not smoothed), or null if the file is missing. */
    private static ImageView art(String path, double height) {
        URL url = TvPowerOff.class.getResource(path);
        if (url == null) {
            System.err.println("Missing reflection art: " + path);
            return null;
        }
        ImageView view = new ImageView(new Image(url.toExternalForm()));
        view.setPreserveRatio(true);
        view.setFitHeight(height);
        view.setSmooth(false);
        return view;
    }

    /** Dim, cold and colorless, like something seen in dark glass. */
    private static Node asReflection(Pane pane) {
        ColorAdjust glass = new ColorAdjust(0, -0.75, -0.05, 0);
        glass.setInput(new GaussianBlur(1.5));
        pane.setEffect(glass);
        return pane;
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
