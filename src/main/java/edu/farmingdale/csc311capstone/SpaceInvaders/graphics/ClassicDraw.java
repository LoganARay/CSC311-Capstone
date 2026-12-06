package edu.farmingdale.csc311capstone.SpaceInvaders.graphics;

import edu.farmingdale.csc311capstone.SpaceInvaders.SpaceInvadersMechanics;
import edu.farmingdale.csc311capstone.SpaceInvaders.classic.Alien;
import edu.farmingdale.csc311capstone.SpaceInvaders.classic.Bullet;
import edu.farmingdale.csc311capstone.SpaceInvaders.classic.Shield;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import static edu.farmingdale.csc311capstone.SpaceInvaders.graphics.Sprites.*;

/**
 * Draws the classic Space Invaders mode (Planet Defense): the cannon, the aliens, the mystery ship, the shots,
 * the shields, the score bar and the game over screen. The pictures come from Comp-3 Interactive's "Invaders
 * From Outerspace" sheet, the same pack as the aliens (see CLASSIC_ in Sprites). Shapes are only drawn when a
 * picture is missing. The aliens are also drawn by Extermination and the intro screen.
 */
public final class ClassicDraw {
    private ClassicDraw() {
    }

    public static final Color CANNON = CLASSIC_GREEN;
    public static final Color SHIELD = CLASSIC_GREEN;
    public static final Color ALIEN_SHOT = Color.ORANGERED;
    public static final Color MYSTERY = Color.RED;
    /** Score bar colors: the labels, and the numbers under them. */
    public static final Color HUD_LABEL = CLASSIC_GREEN;
    public static final Color HUD_NUMBER = Color.WHITE;

    /** How many screen pixels each sheet pixel takes: the cannon (and its explosion), the UFO, and the shots and alien explosions. */
    public static final double CANNON_PIXEL_SCALE = 3;
    public static final double UFO_PIXEL_SCALE = 2.5;
    public static final double SHOT_PIXEL_SCALE = 2;
    /** Frames per second for the zigzag alien shots and the cannon's explosion. */
    public static final double CLASSIC_FLICKER_RATE = 10;

    /** The y of the ground line under the cannon. */
    public static final double GROUND_Y = SpaceInvadersMechanics.PLAYER_Y + SpaceInvadersMechanics.PLAYER_HEIGHT / 2 + 8;

    public static void drawPlayer(GraphicsContext g, SpaceInvadersMechanics game) {
        double x = game.getPlayerX();
        double y = SpaceInvadersMechanics.PLAYER_Y;
        if (game.isRespawning()) {
            x = game.getDeathX(); // the cannon is already back in the middle, but it blew up where it was hit
            // The explosion flickers between its two frames where the cannon was hit, then nothing until it's back
            if (game.getRespawnProgress() < 0.6 && CLASSIC_EXPLOSION[0] != null) {
                int frame = (int) (System.nanoTime() / 1e9 * CLASSIC_FLICKER_RATE) % 2;
                javafx.scene.image.Image img = CLASSIC_EXPLOSION[frame];
                double w = img.getWidth() * CANNON_PIXEL_SCALE;
                double h = img.getHeight() * CANNON_PIXEL_SCALE;
                g.setImageSmoothing(false);
                g.drawImage(img, x - w / 2, y - h / 2, w, h);
            } else if (CLASSIC_EXPLOSION[0] == null) {
                g.setFill(Color.WHITE);
                for (int i = 0; i < 8; i++) {
                    double angle = i * Math.PI / 4;
                    g.fillRect(x + Math.cos(angle) * 12 - 2, y + Math.sin(angle) * 6 - 2, 4, 4);
                }
            }
            return;
        }
        drawCannon(g, x, y);
    }

    /** The cannon: the sheet's ship standing on the ground line, or simple shapes if it's missing. */
    public static void drawCannon(GraphicsContext g, double x, double y) {
        if (CLASSIC_CANNON != null) {
            double w = CLASSIC_CANNON.getWidth() * CANNON_PIXEL_SCALE;
            double h = CLASSIC_CANNON.getHeight() * CANNON_PIXEL_SCALE;
            double bottom = y + SpaceInvadersMechanics.PLAYER_HEIGHT / 2 + 2;
            g.setImageSmoothing(false);
            g.drawImage(CLASSIC_CANNON, x - w / 2, bottom - h, w, h);
            return;
        }
        double w = SpaceInvadersMechanics.PLAYER_WIDTH;
        double h = SpaceInvadersMechanics.PLAYER_HEIGHT;
        g.setFill(CANNON);
        g.fillRect(x - w / 2, y - h / 2 + 6, w, h - 6);
        g.fillRect(x - w / 2 + 6, y - h / 2 + 3, w - 12, 3);
        g.fillRect(x - 2, y - h / 2 - 2, 4, 5);
    }

    public static void drawAliens(GraphicsContext g, SpaceInvadersMechanics game) {
        for (Alien alien : game.getAliens()) {
            drawAlien(g, alien.getType(), alien.getX(), alien.getY());
        }
        // The alien just shot: the sheet's explosion, its two frames played while the formation waits
        Alien exploding = game.getExplodingAlien();
        if (exploding != null && CLASSIC_EXPLOSION[0] != null) {
            int frame = (int) Math.min(game.getExplosionProgress() * CLASSIC_EXPLOSION.length, CLASSIC_EXPLOSION.length - 1);
            javafx.scene.image.Image img = CLASSIC_EXPLOSION[frame];
            double w = img.getWidth() * SHOT_PIXEL_SCALE;
            double h = img.getHeight() * SHOT_PIXEL_SCALE;
            g.setImageSmoothing(false);
            g.drawImage(img, exploding.getX() - w / 2, exploding.getY() - h / 2, w, h);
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
        // Its points show where it was hit, for a second
        if (game.isMysteryScoreShowing() && game.getLastMysteryPoints() > 0) {
            String points = String.valueOf(game.getLastMysteryPoints());
            double scale = 2;
            g.setFill(MYSTERY);
            PixelFont.drawPixelText(g, points, game.getMysteryHitX() - PixelFont.pixelTextWidth(points, scale) / 2,
                    SpaceInvadersMechanics.MYSTERY_Y - 7 * scale / 2, scale);
        }
    }

    public static void drawMysteryShape(GraphicsContext g, double x, double y) {
        if (CLASSIC_UFO != null) {
            double uw = CLASSIC_UFO.getWidth() * UFO_PIXEL_SCALE;
            double uh = CLASSIC_UFO.getHeight() * UFO_PIXEL_SCALE;
            g.setImageSmoothing(false);
            g.drawImage(CLASSIC_UFO, x - uw / 2, y - uh / 2, uw, uh);
            return;
        }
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
        g.setImageSmoothing(false);
        Bullet shot = game.getPlayerShot();
        if (shot != null) {
            if (CLASSIC_SHOT != null) {
                double w = CLASSIC_SHOT.getWidth() * SHOT_PIXEL_SCALE;
                double h = CLASSIC_SHOT.getHeight() * SHOT_PIXEL_SCALE;
                g.drawImage(CLASSIC_SHOT, shot.getX() - w / 2, shot.getY() - h / 2, w, h);
            } else {
                g.setFill(Color.WHITE);
                g.fillRect(shot.getLeft(), shot.getTop(), Bullet.WIDTH, Bullet.HEIGHT);
            }
        }
        for (Bullet alienShot : game.getAlienShots()) {
            // The sheet's zigzag, flickering between its two frames, in the color of the alien that fired it
            javafx.scene.image.Image[] frames = CLASSIC_ALIEN_SHOTS[game.getShooterType(alienShot).ordinal()];
            if (frames[0] != null) {
                javafx.scene.image.Image img = frames[(int) (game.getTicks() * CLASSIC_FLICKER_RATE / SpaceInvadersMechanics.TICKS_PER_SECOND) % 2];
                double w = img.getWidth() * SHOT_PIXEL_SCALE;
                double h = img.getHeight() * SHOT_PIXEL_SCALE;
                g.drawImage(img, alienShot.getX() - w / 2, alienShot.getY() - h / 2, w, h);
                continue;
            }
            // Plain zigzags if the sheet is missing
            g.setStroke(ALIEN_SHOT);
            g.setLineWidth(2);
            double x = alienShot.getX();
            double top = alienShot.getTop();
            double third = Bullet.HEIGHT / 3;
            g.strokePolyline(new double[]{x - 2, x + 2, x - 2, x + 2},
                    new double[]{top, top + third, top + 2 * third, top + Bullet.HEIGHT}, 4);
        }
    }

    /** The ground line under the cannon. */
    /** How many screen pixels each pixel of the city picture takes up. */
    private static final double CITY_PIXEL_SCALE = 3;
    /** Where the city's streets are: a little above the shields, so the shields and cannon stand in front of it. */
    public static final double CITY_BASE_Y = SpaceInvadersMechanics.SHIELD_TOP - 16;

    /**
     * The city skyline against the sky, its streets a little above the shields, with the floor picture filling
     * everything below down to the bottom of the screen (the shields and the cannon stand on it). Every other
     * copy of the skyline is drawn mirrored so the repeat is less obvious.
     */
    public static void drawCity(GraphicsContext g) {
        if (CLASSIC_CITY == null || CLASSIC_FLOOR == null) {
            return;
        }
        double w = g.getCanvas().getWidth();
        double h = g.getCanvas().getHeight();
        g.save();
        g.setImageSmoothing(false); // keeps pixel art sharp
        double fw = CLASSIC_FLOOR.getWidth() * CITY_PIXEL_SCALE;
        double fh = CLASSIC_FLOOR.getHeight() * CITY_PIXEL_SCALE;
        for (double y = CITY_BASE_Y; y < h; y += fh) {
            for (double x = 0; x < w; x += fw) {
                g.drawImage(CLASSIC_FLOOR, x, y, fw, fh);
            }
        }
        double cw = CLASSIC_CITY.getWidth() * CITY_PIXEL_SCALE;
        double ch = CLASSIC_CITY.getHeight() * CITY_PIXEL_SCALE;
        int copy = 0;
        for (double x = 0; x < w; x += cw, copy++) {
            if (copy % 2 == 0) {
                g.drawImage(CLASSIC_CITY, x, CITY_BASE_Y - ch, cw, ch);
            } else {
                g.drawImage(CLASSIC_CITY, x + cw, CITY_BASE_Y - ch, -cw, ch); // mirrored
            }
        }
        g.restore();
    }

    public static void drawGround(GraphicsContext g) {
        g.setStroke(CANNON);
        g.setLineWidth(2);
        g.strokeLine(0, GROUND_Y, g.getCanvas().getWidth(), GROUND_Y);
    }

    /**
     * The score bar along the top, arcade style in the pixel font: the score on the left, the best score in
     * the middle, the wave and a small ship for each life on the right.
     */
    public static void drawHud(GraphicsContext g, SpaceInvadersMechanics game, int highScore) {
        double w = g.getCanvas().getWidth();
        double scale = 2;
        double labelY = 6;
        double numberY = 22;
        g.setFill(HUD_LABEL);
        PixelFont.drawPixelText(g, "SCORE", 12, labelY, scale);
        String hi = "HI-SCORE";
        PixelFont.drawPixelText(g, hi, w / 2 - PixelFont.pixelTextWidth(hi, scale) / 2, labelY, scale);
        String wave = "WAVE " + game.getWave();
        PixelFont.drawPixelText(g, wave, w - 12 - PixelFont.pixelTextWidth(wave, scale), labelY, scale);
        g.setFill(HUD_NUMBER);
        PixelFont.drawPixelText(g, String.format("%05d", game.getScore()), 12, numberY, scale);
        String best = String.format("%05d", highScore);
        PixelFont.drawPixelText(g, best, w / 2 - PixelFont.pixelTextWidth(best, scale) / 2, numberY, scale);
        // Lives: a small ship each (the one in play doesn't count, like the arcade's spare cannons)
        int spare = Math.max(0, game.getLives() - 1);
        double iconW = 13.5;
        double iconH = 15;
        for (int i = 0; i < spare; i++) {
            double x = w - 12 - (i + 1) * (iconW + 4) + 4;
            if (CLASSIC_CANNON != null) {
                g.setImageSmoothing(false);
                g.drawImage(CLASSIC_CANNON, x, numberY - 2, iconW, iconH);
            } else {
                g.setFill(CANNON);
                g.fillRect(x, numberY + 4, iconW, 6);
            }
        }
    }

    public static void drawGameOver(GraphicsContext g, SpaceInvadersMechanics game) {
        double w = g.getCanvas().getWidth();
        double h = g.getCanvas().getHeight();
        g.setFill(Color.web("#000000", 0.65));
        g.fillRect(0, 0, w, h);
        g.setFill(MYSTERY);
        PixelFont.drawPixelTextCentered(g, "GAME OVER", h / 2 - 60, 6);
        g.setFill(Color.WHITE);
        PixelFont.drawPixelTextCentered(g, String.format("SCORE %05d", game.getScore()), h / 2 + 10, 3);
        g.setFill(HUD_LABEL);
        PixelFont.drawPixelTextCentered(g, "PRESS ENTER TO PLAY AGAIN", h / 2 + 60, 2);
        PixelFont.drawPixelTextCentered(g, "ESC FOR THE MENU", h / 2 + 84, 2);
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
