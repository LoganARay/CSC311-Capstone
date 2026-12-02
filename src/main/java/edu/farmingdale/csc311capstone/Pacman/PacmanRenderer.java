package edu.farmingdale.csc311capstone.Pacman;

import static edu.farmingdale.csc311capstone.Pacman.PacmanMechanics.*;
import static edu.farmingdale.csc311capstone.PixelDisplay.steppedBox;

import edu.farmingdale.csc311capstone.PixelDisplay;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.TextAlignment;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class PacmanRenderer {
    private static final Color MATTE = Color.web("#0b0b1b");
    private static final Color FLOOR = Color.web("#080813");
    private static final Color GOLD = Color.web("#ffdf46");
    private static final Color PELLET_COLOR = Color.web("#ffdcb6");
    private static final Color WALL_BODY = Color.web("#111c54");
    private static final Color WALL_EDGE = Color.web("#4774ff");
    private static final Color WALL_CAP = Color.web("#6aa2ff");
    private static final Color FRAME = Color.web("#242b59");
    private static final Color INSTRUCTIONS = Color.web("#c7d4f8");

    private static class Bonus {
        final double col, row;
        final String text;
        double life = 1;

        Bonus(double col, double row, String text) {
            this.col = col;
            this.row = row;
            this.text = text;
        }
    }

    private final Canvas canvas;
    private final List<Bonus> bonuses = new ArrayList<>();
    private double flash;
    private double animation;

    PacmanRenderer(Canvas canvas) {
        this.canvas = canvas;
    }

    void clear() {
        bonuses.clear();
        flash = 0;
        animation = 0;
    }

    void effect(Event event, PacmanMechanics m) {
        if (event == Event.POWER || event == Event.LEVEL) flash = .40;
        if ((event == Event.CAPTURE || event == Event.FRUIT) && bonuses.size() < 10)
            bonuses.add(new Bonus(m.getPlayerVisualCol(), m.getPlayerVisualRow(),
                    event == Event.CAPTURE ? "GHOST +" : "FRUIT +"));
    }

    void draw(PacmanMechanics m, double dt) {
        GraphicsContext g = canvas.getGraphicsContext2D();
        double width = canvas.getWidth(), height = canvas.getHeight();
        fillBackground(g, width, height);
        int cols = m.getColumns(), rows = m.getRows();
        // Floor the tile size before centering so every tile edge lands on an integer pixel.
        int tile = (int) Math.floor(Math.min((width - 24) / cols, (height - 16) / rows));
        if (tile < 1) return;
        int unit = Math.max(1, tile / 16);
        int spriteScale = Math.max(1, (int) Math.round(tile / 16.0));
        int w = cols * tile, h = rows * tile;
        if (m.getState() == State.PAUSED) dt = 0;
        animation += dt;

        g.save();
        g.translate(Math.floor((width - w) / 2), Math.floor((height - h) / 2));
        steppedBox(g, -8, -8, w + 16, h + 16, 5, FRAME);
        steppedBox(g, -6, -6, w + 12, h + 12, 4, FLOOR);
        g.beginPath();
        g.rect(0, 0, w, h);
        g.clip();
        drawMaze(g, m, tile, unit);
        if (m.getFruitSeconds() > 0)
            PacmanSprites.fruit(g, (m.getFruitCell().col() + .5) * tile,
                    (m.getFruitCell().row() + .5) * tile, spriteScale, animation);
        drawActors(g, m, w, tile, spriteScale);
        if (m.getState() == State.LIFE_LOST) deathSparks(g, m, tile, unit);

        bonuses.removeIf(b -> b.life <= 0);
        g.setFont(PixelDisplay.font(8));
        g.setTextAlign(TextAlignment.CENTER);
        for (Bonus b : bonuses) {
            b.life = Math.max(0, b.life - dt);
            g.setFill(GOLD.deriveColor(0, 1, 1, b.life));
            g.fillText(b.text, Math.round((b.col + .5) * tile),
                    Math.round((b.row + .14) * tile - (1 - b.life) * 22));
        }
        if (flash > 0) {
            g.setFill(Color.rgb(255, 230, 107, flash * .20));
            g.fillRect(0, 0, w, h);
            flash = Math.max(0, flash - dt);
        }
        g.restore();
        PixelDisplay.glass(g, width, height);
        switch (m.getState()) {
            case READY -> status(g, width, height, "READY!", "START IN " + (int) Math.ceil(m.getTransitionSeconds()));
            case LIFE_LOST -> status(g, width, height, "LIFE LOST", "READY IN " + (int) Math.ceil(m.getTransitionSeconds()));
            case LEVEL_COMPLETE -> status(g, width, height, "LEVEL CLEAR",
                    String.format(Locale.ROOT, "LEVEL %02d / %s",
                            m.getLevel() + 1, m.getNextMazeName().toUpperCase(Locale.ROOT)));
            default -> {}
        }
    }

    private void drawMaze(GraphicsContext g, PacmanMechanics m, int tile, int unit) {
        for (int row = 0; row < m.getRows(); row++) {
            for (int col = 0; col < m.getColumns(); col++) {
                int x = col * tile, y = row * tile;
                switch (m.getTile(row, col)) {
                    case WALL -> wall(g, m, row, col, x, y, tile, unit);
                    case PELLET -> {
                        g.setFill(PELLET_COLOR);
                        g.fillRect(x + tile / 2 - unit, y + tile / 2 - unit, 2 * unit, 2 * unit);
                    }
                    case POWER -> {
                        int radius = (int) (animation * 6) % 2 == 0 ? 3 * unit : 2 * unit;
                        steppedBox(g, x + tile / 2 - radius, y + tile / 2 - radius,
                                2 * radius, 2 * radius, unit, GOLD);
                    }
                    default -> {}
                }
            }
        }
    }

    private void wall(GraphicsContext g, PacmanMechanics m, int r, int c, int x, int y, int tile, int unit) {
        boolean top = r == 0 || !m.isWall(r - 1, c);
        boolean bottom = r + 1 == m.getRows() || !m.isWall(r + 1, c);
        boolean left = c == 0 || !m.isWall(r, c - 1);
        boolean right = c + 1 == m.getColumns() || !m.isWall(r, c + 1);
        int inset = 2 * unit;
        int x0 = x + (left ? inset : 0), x1 = x + tile - (right ? inset : 0);
        int y0 = y + (top ? inset : 0), y1 = y + tile - (bottom ? inset : 0);
        g.setFill(WALL_BODY);
        g.fillRect(x0, y0, x1 - x0, y1 - y0);
        g.setFill(WALL_EDGE);
        if (top) g.fillRect(x0, y0, x1 - x0, unit);
        if (bottom) g.fillRect(x0, y1 - unit, x1 - x0, unit);
        if (left) g.fillRect(x0, y0, unit, y1 - y0);
        if (right) g.fillRect(x1 - unit, y0, unit, y1 - y0);
        // Bridge the inset edges of adjacent tiles at re-entrant corners.
        if (!top && !left && !m.isWall(r - 1, c - 1)) innerCorner(g, x, y, inset, unit, true, true);
        if (!top && !right && !m.isWall(r - 1, c + 1)) innerCorner(g, x + tile, y, inset, unit, false, true);
        if (!bottom && !left && !m.isWall(r + 1, c - 1)) innerCorner(g, x, y + tile, inset, unit, true, false);
        if (!bottom && !right && !m.isWall(r + 1, c + 1)) innerCorner(g, x + tile, y + tile, inset, unit, false, false);
        if (top) {
            g.setFill(WALL_CAP);
            g.fillRect(x0 + unit, y0, Math.max(0, x1 - x0 - 2 * unit), 1);
        }
    }

    private void innerCorner(GraphicsContext g, int x, int y, int inset, int unit, boolean left, boolean top) {
        int cutX = left ? x : x - inset, cutY = top ? y : y - inset;
        g.setFill(FLOOR);
        g.fillRect(cutX, cutY, inset, inset);
        g.setFill(WALL_EDGE);
        g.fillRect(left ? x + inset : x - inset - unit, cutY, unit, inset + (top ? unit : 0));
        g.fillRect(cutX, top ? y + inset : y - inset - unit, inset + (left ? unit : 0), unit);
    }

    private void drawActors(GraphicsContext g, PacmanMechanics m, int width, int tile, int scale) {
        // Render tunnel copies in the opposing edge's clip without changing the model's positions.
        for (int i = 0; i < m.getGhostCount(); i++) {
            double x = (m.getGhostVisualCol(i) + .5) * tile;
            double y = (m.getGhostVisualRow(i) + .5) * tile;
            var state = m.getGhostState(i);
            var direction = m.getGhostDirection(i);
            PacmanSprites.ghost(g, x, y, scale, i, state, direction, m.getFrightenedSeconds(), animation);
            int offset = tunnelSpriteOffset(m, m.getGhostVisualRow(i), x, width, tile);
            if (offset != 0)
                PacmanSprites.ghost(g, x + offset, y, scale, i, state, direction, m.getFrightenedSeconds(), animation);
        }
        double x = (m.getPlayerVisualCol() + .5) * tile, y = (m.getPlayerVisualRow() + .5) * tile;
        PacmanSprites.player(g, x, y, scale, m.getDirection(), animation);
        int offset = tunnelSpriteOffset(m, m.getPlayerVisualRow(), x, width, tile);
        if (offset != 0)
            PacmanSprites.player(g, x + offset, y, scale, m.getDirection(), animation);
    }

    private int tunnelSpriteOffset(PacmanMechanics m, double row, double x, int width, int tile) {
        if (row != (int) row || !m.isTunnelRow((int) row)) return 0;
        if (x < tile / 2.0) return width;
        if (x > width - tile / 2.0) return -width;
        return 0;
    }

    private void deathSparks(GraphicsContext g, PacmanMechanics m, int tile, int unit) {
        double age = Math.max(0, 2 - m.getTransitionSeconds());
        double x = (m.getDeathCol() + .5) * tile, y = (m.getDeathRow() + .5) * tile;
        g.setFill(GOLD.deriveColor(0, 1, 1, Math.max(0, 1 - age / 2)));
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            g.fillRect(Math.round(x + Math.cos(angle) * age * tile),
                    Math.round(y + Math.sin(angle) * age * tile), 2 * unit, 2 * unit);
        }
    }

    private void status(GraphicsContext g, double w, double h, String title, String detail) {
        int x = (int) (w / 2), y = (int) (h / 2);
        steppedBox(g, x - 130, y - 38, 260, 76, 6, WALL_EDGE);
        steppedBox(g, x - 128, y - 36, 256, 72, 5, FLOOR);
        g.setTextAlign(TextAlignment.CENTER);
        g.setFill(GOLD);
        g.setFont(PixelDisplay.font(20));
        g.fillText(title, x, y - 1);
        g.setFill(INSTRUCTIONS);
        g.setFont(PixelDisplay.font(9));
        g.fillText(detail, x, y + 22);
    }

    void drawAttract(double time) {
        GraphicsContext g = canvas.getGraphicsContext2D();
        double w = canvas.getWidth(), h = canvas.getHeight();
        fillBackground(g, w, h);
        g.setFill(FRAME);
        for (int y = 20; y < h; y += 32) {
            g.fillRect(10, y, 26, 2);
            g.fillRect(w - 36, y, 26, 2);
        }
        drawChase(g, w, Math.round(h * .12), time, false);
        drawChase(g, w, Math.round(h * .88), time + 1.8, true);
        PixelDisplay.glass(g, w, h);
    }

    private void drawChase(GraphicsContext g, double w, double y, double time, boolean left) {
        g.setFill(FRAME);
        g.fillRect(14, y - 23, w - 28, 2);
        g.fillRect(14, y + 21, w - 28, 2);
        g.setFill(PELLET_COLOR.deriveColor(0, 1, 1, .42));
        for (int x = 24; x < w - 16; x += 20) g.fillRect(x, y - 1, 3, 3);
        double x = (time * 88) % (w + 270) - 24;
        for (int i = 0; i < 4; i++) {
            double ghostX = x - 48 - i * 47;
            PacmanSprites.ghost(g, left ? w - ghostX : ghostX, y, 2, i, GhostState.CHASE,
                    left ? Direction.LEFT : Direction.RIGHT, 0, time);
        }
        PacmanSprites.player(g, left ? w - x : x, y, 2, left ? Direction.LEFT : Direction.RIGHT, time);
    }

    private void fillBackground(GraphicsContext g, double w, double h) {
        g.setImageSmoothing(false);
        g.setFill(MATTE);
        g.fillRect(0, 0, w, h);
    }
}
