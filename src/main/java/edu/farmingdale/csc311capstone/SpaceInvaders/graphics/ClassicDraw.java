package edu.farmingdale.csc311capstone.SpaceInvaders.graphics;

import edu.farmingdale.csc311capstone.SpaceInvaders.SpaceInvadersMechanics;
import edu.farmingdale.csc311capstone.SpaceInvaders.classic.Alien;
import edu.farmingdale.csc311capstone.SpaceInvaders.classic.Bullet;
import edu.farmingdale.csc311capstone.SpaceInvaders.classic.Shield;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import static edu.farmingdale.csc311capstone.SpaceInvaders.graphics.Sprites.*;

/**
 * Draws the classic Space Invaders mode (Planet Defense): the cannon, the aliens, the mystery ship, the shots,
 * the shields and the game over screen. The aliens are also drawn by Extermination and the intro screen.
 */
public final class ClassicDraw {
    private ClassicDraw() {
    }

    public static final Color CANNON = Color.LIMEGREEN;
    public static final Color SHIELD = Color.LIMEGREEN;
    public static final Color ALIEN_SHOT = Color.ORANGERED;
    public static final Color MYSTERY = Color.RED;

    public static void drawPlayer(GraphicsContext g, SpaceInvadersMechanics game) {
        double x = game.getPlayerX();
        double y = SpaceInvadersMechanics.PLAYER_Y;
        if (game.isRespawning()) {
            // A simple burst of debris where the cannon was hit, until the respawn pause ends
            g.setFill(Color.WHITE);
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4;
                g.fillRect(x + Math.cos(angle) * 12 - 2, y + Math.sin(angle) * 6 - 2, 4, 4);
            }
            return;
        }
        g.setFill(CANNON);
        drawCannon(g, x, y);
    }

    /** A simple laser cannon: a wide base with a small turret on top. */
    public static void drawCannon(GraphicsContext g, double x, double y) {
        double w = SpaceInvadersMechanics.PLAYER_WIDTH;
        double h = SpaceInvadersMechanics.PLAYER_HEIGHT;
        g.fillRect(x - w / 2, y - h / 2 + 6, w, h - 6);
        g.fillRect(x - w / 2 + 6, y - h / 2 + 3, w - 12, 3);
        g.fillRect(x - 2, y - h / 2 - 2, 4, 5);
    }

    public static void drawAliens(GraphicsContext g, SpaceInvadersMechanics game) {
        for (Alien alien : game.getAliens()) {
            drawAlien(g, alien.getType(), alien.getX(), alien.getY());
        }
    }

    /** An alien drawn the given number of times bigger (a boss is twice the size). */
    public static void drawAlien(GraphicsContext g, Alien.Type type, double x, double y, double scale) {
        if (scale == 1) {
            drawAlien(g, type, x, y);
            return;
        }
        g.save();
        g.translate(x, y);
        g.scale(scale, scale);
        drawAlien(g, type, 0, 0);
        g.restore();
    }

    /** An alien's picture, swapping between its two frames; plain shapes if a picture is missing. */
    public static void drawAlien(GraphicsContext g, Alien.Type type, double x, double y) {
        javafx.scene.image.Image[] frames = switch (type) {
            case SQUID -> SQUID_FRAMES;
            case CRAB -> CRAB_FRAMES;
            case OCTOPUS -> OCTOPUS_FRAMES;
        };
        javafx.scene.image.Image frame = frames[(int) (System.nanoTime() / 1_000_000 / ALIEN_FRAME_MS % frames.length)];
        if (frame != null) {
            double iw = frame.getWidth() * ALIEN_PIXEL_SCALE;
            double ih = frame.getHeight() * ALIEN_PIXEL_SCALE;
            boolean smooth = g.isImageSmoothing();
            g.setImageSmoothing(false); // keeps pixel art sharp
            g.drawImage(frame, x - iw / 2, y - ih / 2, iw, ih);
            g.setImageSmoothing(smooth);
            return;
        }
        double left = x - Alien.WIDTH / 2;
        double top = y - Alien.HEIGHT / 2;
        switch (type) {
            case SQUID -> {
                g.setFill(SQUID);
                g.fillRect(left + 9, top, 10, 4);
                g.fillRect(left + 5, top + 4, 18, 8);
                g.fillRect(left + 7, top + 12, 4, 6);
                g.fillRect(left + 17, top + 12, 4, 6);
                g.fillRect(left + 12, top + 12, 4, 4);
                g.setFill(Color.BLACK);
                g.fillRect(left + 9, top + 6, 3, 3);
                g.fillRect(left + 16, top + 6, 3, 3);
            }
            case CRAB -> {
                g.setFill(CRAB);
                g.fillRect(left + 4, top + 4, 20, 10);
                g.fillRect(left + 7, top, 3, 4);
                g.fillRect(left + 18, top, 3, 4);
                g.fillRect(left + 2, top + 10, 4, 6);
                g.fillRect(left + 22, top + 10, 4, 6);
                g.fillRect(left + 6, top + 14, 4, 4);
                g.fillRect(left + 18, top + 14, 4, 4);
                g.setFill(Color.BLACK);
                g.fillRect(left + 9, top + 7, 3, 3);
                g.fillRect(left + 16, top + 7, 3, 3);
            }
            case OCTOPUS -> {
                g.setFill(OCTOPUS);
                g.fillRect(left + 2, top + 2, 24, 10);
                g.fillRect(left + 8, top, 12, 2);
                g.fillRect(left + 4, top + 12, 5, 6);
                g.fillRect(left + 19, top + 12, 5, 6);
                g.fillRect(left + 11, top + 14, 6, 4);
                g.setFill(Color.BLACK);
                g.fillRect(left + 8, top + 5, 4, 3);
                g.fillRect(left + 16, top + 5, 4, 3);
            }
        }
    }

    public static void drawMystery(GraphicsContext g, SpaceInvadersMechanics game) {
        if (game.isMysteryActive()) {
            drawMysteryShape(g, game.getMysteryX(), SpaceInvadersMechanics.MYSTERY_Y);
        }
    }

    public static void drawMysteryShape(GraphicsContext g, double x, double y) {
        double w = SpaceInvadersMechanics.MYSTERY_WIDTH;
        double h = SpaceInvadersMechanics.MYSTERY_HEIGHT;
        // A saucer: a wide body, a dome on top and a row of lights
        g.setFill(MYSTERY);
        g.fillOval(x - w / 2, y - h / 4, w, h * 0.6);
        g.fillOval(x - w / 4, y - h / 2, w / 2, h * 0.6);
        g.setFill(Color.BLACK);
        for (int i = -1; i <= 1; i++) {
            g.fillRect(x + i * 10 - 2, y, 4, 3);
        }
    }

    public static void drawShot(GraphicsContext g, SpaceInvadersMechanics game) {
        Bullet shot = game.getPlayerShot();
        if (shot != null) {
            g.setFill(Color.WHITE);
            g.fillRect(shot.getLeft(), shot.getTop(), Bullet.WIDTH, Bullet.HEIGHT);
        }
        // Alien shots zigzag so they read differently from the player's
        g.setStroke(ALIEN_SHOT);
        g.setLineWidth(2);
        for (Bullet alienShot : game.getAlienShots()) {
            double x = alienShot.getX();
            double top = alienShot.getTop();
            double third = Bullet.HEIGHT / 3;
            g.strokePolyline(new double[]{x - 2, x + 2, x - 2, x + 2},
                    new double[]{top, top + third, top + 2 * third, top + Bullet.HEIGHT}, 4);
        }
    }

    public static void drawGameOver(GraphicsContext g, SpaceInvadersMechanics game) {
        double w = g.getCanvas().getWidth();
        double h = g.getCanvas().getHeight();
        g.setFill(Color.web("#000000", 0.55));
        g.fillRect(0, 0, w, h);
        g.setTextAlign(TextAlignment.CENTER);
        g.setFill(Color.RED);
        g.setFont(Font.font("Monospaced", FontWeight.BOLD, 40));
        g.fillText("GAME OVER", w / 2, h / 2 - 20);
        g.setFill(Color.WHITE);
        g.setFont(Font.font("Monospaced", 18));
        g.fillText("Score: " + game.getScore() + "\nPress Enter to play again", w / 2, h / 2 + 20);
        g.setTextAlign(TextAlignment.LEFT);
    }

    public static void drawShields(GraphicsContext g, SpaceInvadersMechanics game) {
        g.setFill(SHIELD);
        double b = Shield.BLOCK_SIZE;
        for (Shield shield : game.getShields()) {
            for (int row = 0; row < Shield.ROWS; row++) {
                for (int col = 0; col < Shield.COLUMNS; col++) {
                    if (shield.isBlock(row, col)) {
                        g.fillRect(shield.getLeft() + col * b, shield.getTop() + row * b, b, b);
                    }
                }
            }
        }
    }
}
