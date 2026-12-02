package edu.farmingdale.csc311capstone.Pacman;

import static edu.farmingdale.csc311capstone.Pacman.PacmanMechanics.*;

import edu.farmingdale.csc311capstone.PixelDisplay;
import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.paint.Color;

/** Raster animation frames and the directional expressions layered onto them. */
final class PacmanSprites {
    private static final int SIZE = 12;
    private static final Image PAC = load("mouths");
    private static final Image FRUIT = load("fruit");
    private static final Image FRIGHTENED = load("frightened");
    private static final Image WARNING = load("warning");
    private static final Image[] GHOSTS = {load("blinky"), load("pinky"), load("inky"), load("clyde")};
    private static final Color PUPIL = Color.web("#13265c");
    private static final Color EYE = Color.web("#fff4e2");
    private static final int[] MOUTH = {0, 1, 2, 1};

    private PacmanSprites() {}

    private static Image load(String name) {
        return PixelDisplay.sprite("PacmanGraphics/" + name + ".png");
    }

    static ImageView icon(int ghost, int scale) {
        ImageView view = new ImageView(ghost < 0 ? PAC : GHOSTS[ghost]);
        view.setViewport(new Rectangle2D(2 * SIZE, 0, SIZE, SIZE));
        view.setFitWidth(SIZE * scale);
        view.setFitHeight(SIZE * scale);
        view.setSmooth(false);
        return view;
    }

    static void player(GraphicsContext g, double x, double y, int scale, Direction direction, double time) {
        int frame = MOUTH[(int) (time * 16) % MOUTH.length];
        int angle = switch (direction) {
            case UP -> -90;
            case DOWN -> 90;
            case LEFT -> 180;
            default -> 0;
        };
        int half = SIZE * scale / 2;
        g.save();
        g.translate(Math.round(x), Math.round(y));
        g.rotate(angle);
        sheetFrame(g, PAC, frame, -half, -half, scale);
        g.restore();
    }

    static void ghost(GraphicsContext g, double x, double y, int scale, int index, GhostState state,
                      Direction direction, double frightened, double time) {
        x = Math.round(x) - SIZE * scale / 2;
        y = Math.round(y) - SIZE * scale / 2;
        boolean scared = state == GhostState.FRIGHTENED;
        boolean warning = scared && frightened < 2 && (int) (time * 8) % 2 == 0;
        int frame = (int) (time * 9) % 2;
        if (state != GhostState.RETURNING)
            sheetFrame(g, warning ? WARNING : scared ? FRIGHTENED : GHOSTS[index], frame, x, y, scale);
        if (scared) {
            g.setFill(warning ? PUPIL : EYE);
            g.fillRect(x + 3 * scale, y + 4 * scale, scale, scale);
            g.fillRect(x + 8 * scale, y + 4 * scale, scale, scale);
            for (int i = 0; i < 7; i++)
                g.fillRect(x + (i + 2) * scale, y + (8 - i % 2) * scale, scale, scale);
        } else {
            for (int eye = 0; eye < 2; eye++) {
                double eyeX = x + (2 + eye * 5) * scale;
                g.setFill(EYE);
                g.fillRect(eyeX, y + 3 * scale, 3 * scale, 4 * scale);
                g.setFill(PUPIL);
                g.fillRect(eyeX + (1 + direction.col) * scale, y + (4 + direction.row) * scale,
                        scale, 2 * scale);
            }
        }
    }

    static void fruit(GraphicsContext g, double x, double y, int scale, double time) {
        int half = SIZE * scale / 2;
        int bob = (int) Math.round(Math.sin(time * 5) * scale);
        sheetFrame(g, FRUIT, 0, Math.round(x) - half, Math.round(y) - half + bob, scale);
    }

    private static void sheetFrame(GraphicsContext g, Image sheet, int frame, double x, double y, int scale) {
        g.drawImage(sheet, frame * SIZE, 0, SIZE, SIZE, x, y, SIZE * scale, SIZE * scale);
    }
}
