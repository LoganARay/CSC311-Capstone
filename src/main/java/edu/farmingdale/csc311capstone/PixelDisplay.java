package edu.farmingdale.csc311capstone;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.ImagePattern;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;

import java.io.IOException;

/** Shared raster and cabinet-screen drawing primitives for Pong and Pac-Man. */
public final class PixelDisplay {
    private static final String FONT_FAMILY = loadFont();
    private static final ImagePattern SCANLINES = scanlines();
    private static final RadialGradient VIGNETTE = new RadialGradient(
            0, 0, .5, .48, .67, true, CycleMethod.NO_CYCLE,
            new Stop(0, Color.TRANSPARENT), new Stop(.63, Color.TRANSPARENT),
            new Stop(1, Color.rgb(0, 0, 0, .29)));

    private PixelDisplay() {}

    public static Font font(double size) {
        return Font.font(FONT_FAMILY, size);
    }

    private static String loadFont() {
        try (var source = PixelDisplay.class.getResourceAsStream("SnakeFonts/PressStart2P-Regular.ttf")) {
            Font font = source == null ? null : Font.loadFont(source, 16);
            return font == null ? "Monospaced" : font.getFamily();
        } catch (IOException e) {
            return "Monospaced";
        }
    }

    public static Image sprite(String resource) {
        return new Image(PixelDisplay.class.getResource(resource).toExternalForm(), false);
    }

    public static void steppedBox(GraphicsContext g, double x, double y, double w, double h,
                                  double step, Color color) {
        g.setFill(color);
        g.fillRect(x + step, y, w - 2 * step, step);
        g.fillRect(x, y + step, w, h - 2 * step);
        g.fillRect(x + step, y + h - step, w - 2 * step, step);
    }

    public static void glass(GraphicsContext g, double w, double h) {
        g.setFill(VIGNETTE);
        g.fillRect(0, 0, w, h);
        g.setFill(SCANLINES);
        g.fillRect(0, 0, w, h);
    }

    private static ImagePattern scanlines() {
        WritableImage rows = new WritableImage(1, 4);
        rows.getPixelWriter().setColor(0, 3, Color.rgb(0, 0, 0, .13));
        return new ImagePattern(rows, 0, 0, 1, 4, false);
    }
}
