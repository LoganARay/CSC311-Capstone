package edu.farmingdale.csc311capstone.SpaceInvaders.graphics;

import edu.farmingdale.csc311capstone.SpaceInvaders.classic.Alien;
import edu.farmingdale.csc311capstone.SpaceInvaders.extermination.BulletColor;
import edu.farmingdale.csc311capstone.SpaceInvaders.extermination.BulletPicture;
import edu.farmingdale.csc311capstone.SpaceInvaders.extermination.BulletShape;
import edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Enemy;
import edu.farmingdale.csc311capstone.SpaceInvaders.extermination.EnemyBullet;
import edu.farmingdale.csc311capstone.SpaceInvaders.extermination.EnemyDesign;
import edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Extermination;
import edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Item;
import edu.farmingdale.csc311capstone.SpaceInvaders.extermination.ItemType;
import edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Laser;
import edu.farmingdale.csc311capstone.SpaceInvaders.extermination.ShotPhase;
import edu.farmingdale.csc311capstone.SpaceInvaders.extermination.GameSettings;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import static edu.farmingdale.csc311capstone.SpaceInvaders.graphics.Sprites.*;

/**
 * Draws what's flying in an Extermination level: enemies, their bullets and lasers, the player's shots, items,
 * bombs, explosions, health bars, the boss bar and the HUD.
 */
public final class ExterminationDraw {
    private ExterminationDraw() {
    }

    /** What each bullet color looks like. */
    public static final Map<BulletColor, Color> BULLET_COLORS = Map.of(
            BulletColor.PINK, Color.web("#ff4fa3"),
            BulletColor.RED, Color.web("#ff3b3b"),
            BulletColor.ORANGE, Color.web("#ff9a2e"),
            BulletColor.YELLOW, Color.web("#ffe14a"),
            BulletColor.GREEN, Color.web("#4cff6a"),
            BulletColor.BLUE, Color.web("#4aa8ff"),
            BulletColor.PURPLE, Color.web("#b46bff"),
            BulletColor.WHITE, Color.web("#f2f2f2"));
    public static final Color SHIP_SHOT = Color.web("#9fe8ff");
    /** Each bullet color's soft glow and its body: a white-hot middle fading out to the color at the rim. */
    public static final Map<BulletColor, javafx.scene.paint.RadialGradient> BULLET_GLOWS = new java.util.EnumMap<>(BulletColor.class);
    public static final Map<BulletColor, javafx.scene.paint.RadialGradient> BULLET_BODIES = new java.util.EnumMap<>(BulletColor.class);

    static {
        for (Map.Entry<BulletColor, Color> entry : BULLET_COLORS.entrySet()) {
            Color color = entry.getValue();
            BULLET_GLOWS.put(entry.getKey(), new javafx.scene.paint.RadialGradient(0, 0, 0.5, 0.5, 0.5, true,
                    javafx.scene.paint.CycleMethod.NO_CYCLE,
                    new javafx.scene.paint.Stop(0, color.deriveColor(0, 1, 1, 0.55)),
                    new javafx.scene.paint.Stop(1, color.deriveColor(0, 1, 1, 0))));
            BULLET_BODIES.put(entry.getKey(), new javafx.scene.paint.RadialGradient(0, 0, 0.5, 0.5, 0.5, true,
                    javafx.scene.paint.CycleMethod.NO_CYCLE,
                    new javafx.scene.paint.Stop(0, Color.WHITE),
                    new javafx.scene.paint.Stop(0.45, Color.WHITE),
                    new javafx.scene.paint.Stop(0.7, color.interpolate(Color.WHITE, 0.25)),
                    new javafx.scene.paint.Stop(1, color)));
        }
    }

    /**
     * Enemy bullets, drawn like a bullet hell's: a soft glow of their color first (added on, so crowded
     * bullets light up together), then each bullet's body with a white-hot middle and a colored rim, in
     * its shape. Only the small middle can hit the ship, so the glow is free to be big.
     */
    public static void drawEnemyBullets(GraphicsContext g, Extermination level) {
        List<EnemyBullet> bullets = level.getEnemyBullets();
        g.setGlobalBlendMode(javafx.scene.effect.BlendMode.ADD);
        for (EnemyBullet bullet : bullets) {
            if (bullet.getPicture() != null && BULLET_SHEET != null) continue; // pictures bring their own glow
            double r = bullet.getRadius() * 2.3;
            g.setFill(BULLET_GLOWS.get(bullet.getColor()));
            g.fillOval(bullet.getX() - r, bullet.getY() - r, r * 2, r * 2);
        }
        g.setGlobalBlendMode(javafx.scene.effect.BlendMode.SRC_OVER);
        for (EnemyBullet bullet : bullets) {
            drawBullet(g, bullet);
        }
        // Lasers: a thin line while warning, then a glowing beam with a white core
        g.setLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        for (Laser laser : level.getLasers()) {
            Color color = BULLET_COLORS.get(laser.getColor());
            if (laser.isWarning()) {
                g.setStroke(color.deriveColor(0, 1, 1, 0.6));
                g.setLineWidth(1);
                g.strokeLine(laser.getStartX(), laser.getStartY(), laser.getEndX(), laser.getEndY());
            } else {
                g.setStroke(color);
                g.setLineWidth(laser.getWidth());
                g.strokeLine(laser.getStartX(), laser.getStartY(), laser.getEndX(), laser.getEndY());
                g.setStroke(Color.WHITE);
                g.setLineWidth(laser.getWidth() / 3);
                g.strokeLine(laser.getStartX(), laser.getStartY(), laser.getEndX(), laser.getEndY());
            }
        }
        g.setLineWidth(1);
    }

    /** One bullet's body: its picture, or else its drawn shape, pointing the way it flies. */
    public static void drawBullet(GraphicsContext g, EnemyBullet bullet) {
        BulletPicture picture = bullet.getPicture();
        if (picture != null && BULLET_SHEET != null) {
            // The picture grows or shrinks with the Size setting, times its Picture size (which leaves the hitbox alone)
            double size = picture.scaleFor(bullet.getRadius()) * bullet.getPictureSize();
            double pw = picture.width * size;
            double ph = picture.height * size;
            g.save();
            g.translate(bullet.getX(), bullet.getY());
            g.rotate(Math.toDegrees(bullet.getAngle()) + 90); // pictures point up
            g.setImageSmoothing(false);
            g.drawImage(BULLET_SHEET, picture.x, picture.y, picture.width, picture.height, -pw / 2, -ph / 2, pw, ph);
            g.restore();
            return;
        }
        double r = bullet.getRadius();
        double x = bullet.getX();
        double y = bullet.getY();
        Color color = BULLET_COLORS.get(bullet.getColor());
        switch (bullet.getShape()) {
            case ORB -> {
                g.setFill(BULLET_BODIES.get(bullet.getColor()));
                g.fillOval(x - r * 1.15, y - r * 1.15, r * 2.3, r * 2.3);
            }
            case RICE, KNIFE, STAR -> {
                g.save();
                g.translate(x, y);
                if (bullet.getShape() == BulletShape.STAR) {
                    g.rotate(bullet.getAge() * 240); // a star spins as it flies
                    double[] xs = new double[10];
                    double[] ys = new double[10];
                    for (int i = 0; i < 10; i++) {
                        double a = -Math.PI / 2 + i * Math.PI / 5;
                        double len = i % 2 == 0 ? r * 1.6 : r * 0.7;
                        xs[i] = Math.cos(a) * len;
                        ys[i] = Math.sin(a) * len;
                    }
                    g.setFill(color);
                    g.fillPolygon(xs, ys, 10);
                    g.setFill(Color.WHITE);
                    g.fillOval(-r * 0.45, -r * 0.45, r * 0.9, r * 0.9);
                } else {
                    g.rotate(Math.toDegrees(bullet.getAngle()));
                    if (bullet.getShape() == BulletShape.RICE) {
                        // A long grain along the way it flies
                        g.setFill(color);
                        g.fillOval(-r * 1.7, -r * 0.8, r * 3.4, r * 1.6);
                        g.setFill(Color.WHITE);
                        g.fillOval(-r * 1.2, -r * 0.4, r * 2.4, r * 0.8);
                    } else {
                        // A knife: a sharp point in front, a short handle behind
                        g.setFill(color);
                        g.fillPolygon(new double[]{r * 2, -r * 0.6, -r * 1.4, -r * 0.6},
                                new double[]{0, -r * 0.8, 0, r * 0.8}, 4);
                        g.setFill(Color.WHITE);
                        g.fillPolygon(new double[]{r * 1.5, -r * 0.4, -r * 0.4},
                                new double[]{0, -r * 0.35, r * 0.35}, 3);
                    }
                }
                g.restore();
            }
        }
    }

    /**
     * The falling boxes: red P for power (bigger for a big one), blue for score, green B for a bomb. A
     * faint dashed line marks the collect line: above it, every item flies to the ship.
     */
    public static void drawItems(GraphicsContext g, Extermination level, boolean inSandbox) {
        if (inSandbox) {
            g.setStroke(Color.web("#4aa8ff", 0.25));
            g.setLineWidth(1);
            g.setLineDashes(4, 8);
            g.strokeLine(0, GameSettings.COLLECT_LINE, g.getCanvas().getWidth(), GameSettings.COLLECT_LINE);
            g.setLineDashes((double[]) null);
        }
        g.setTextAlign(TextAlignment.CENTER);
        for (Item item : level.getItems()) {
            javafx.scene.image.Image picture = switch (item.getType()) {
                case SMALL_POWER -> SMALL_POWER_ITEM;
                case BIG_POWER -> BIG_POWER_ITEM;
                case POINT -> POINT_ITEM;
                case BOMB -> BOMB_ITEM;
            };
            if (picture != null) {
                double pw = picture.getWidth() * ITEM_PIXEL_SCALE;
                double ph = picture.getHeight() * ITEM_PIXEL_SCALE;
                g.save();
                g.setImageSmoothing(false); // keeps pixel art sharp
                g.translate(item.getX(), item.getY());
                if (item.getType() == ItemType.SMALL_POWER) {
                    // Each small item leans up-left or up-right, picked at random once (it stays the same as it falls)
                    g.rotate((System.identityHashCode(item) & 1) == 0 ? -SMALL_POWER_TILT : SMALL_POWER_TILT);
                }
                g.drawImage(picture, -pw / 2, -ph / 2, pw, ph);
                g.restore();
                continue;
            }
            boolean big = item.getType() == ItemType.BIG_POWER || item.getType() == ItemType.BOMB;
            double size = GameSettings.ITEM_SIZE * (big ? 1.6 : 1);
            Color fill = switch (item.getType()) {
                case SMALL_POWER, BIG_POWER -> Color.web("#e8323c");
                case POINT -> Color.web("#3c78e8");
                case BOMB -> Color.web("#2fbf4f");
            };
            double x = item.getX() - size / 2;
            double y = item.getY() - size / 2;
            g.setFill(fill);
            g.fillRect(x, y, size, size);
            g.setStroke(Color.WHITE);
            g.setLineWidth(1);
            g.strokeRect(x + 0.5, y + 0.5, size - 1, size - 1);
            g.setFill(Color.WHITE);
            g.setFont(Font.font("Monospaced", FontWeight.BOLD, size * 0.8));
            String letter = switch (item.getType()) {
                case SMALL_POWER, BIG_POWER -> "P";
                case POINT -> "\u70b9"; // the score kanji, like the real thing
                case BOMB -> "B";
            };
            g.fillText(letter, item.getX(), item.getY() + size * 0.3);
        }
        g.setTextAlign(TextAlignment.LEFT);
    }

    /** A bomb going off: the wide beam straight up from the ship, or the barrier ring around it. */
    /** How many screen pixels each pixel of the laser picture takes. */
    public static final double LASER_SCALE = 6;
    /** Seconds each charge-up frame shows (at the start, and backwards as the beam ends). */
    public static final double LASER_CHARGE_FRAME_TIME = 0.05;
    /** Seconds each frame of the looping beam shows. */
    public static final double LASER_LOOP_FRAME_TIME = 0.1;
    /** Where the beam is in each 64x64 frame: rows 21 to 43, and the ship end is the first 16 columns. */
    private static final int LASER_TOP_ROW = 21;
    private static final int LASER_ROWS = 23;
    private static final int LASER_END_COLUMNS = 16;

    /**
     * Draws the laser picture pointing up from (x, y) to the top of the screen. It charges up for its first
     * three frames, loops the other four, and plays the charge-up backwards as it ends.
     */
    private static void drawLaserBeam(GraphicsContext g, double x, double y, double age, double timeLeft) {
        double chargeTime = 3 * LASER_CHARGE_FRAME_TIME;
        int frame;
        if (age < chargeTime) {
            frame = (int) (age / LASER_CHARGE_FRAME_TIME);
        } else if (timeLeft < chargeTime) {
            frame = (int) (timeLeft / LASER_CHARGE_FRAME_TIME);
        } else {
            frame = 3 + (int) ((age - chargeTime) / LASER_LOOP_FRAME_TIME) % 4;
        }
        frame = Math.max(0, Math.min(6, frame));
        double sx = frame * 64;
        double h = LASER_ROWS * LASER_SCALE;
        g.save();
        g.translate(x, y);
        g.rotate(-90); // the picture points right; this turns it to point up
        if (frame < 3) {
            g.drawImage(LASER_BEAM, sx, LASER_TOP_ROW, 64, LASER_ROWS, 0, -h / 2, 64 * LASER_SCALE, h);
        } else {
            // The ship end once, then the rest of the frame repeated up to the top of the screen
            double end = LASER_END_COLUMNS * LASER_SCALE;
            g.drawImage(LASER_BEAM, sx, LASER_TOP_ROW, LASER_END_COLUMNS, LASER_ROWS, 0, -h / 2, end, h);
            double piece = (64 - LASER_END_COLUMNS) * LASER_SCALE;
            for (double along = end; along < y; along += piece) {
                g.drawImage(LASER_BEAM, sx + LASER_END_COLUMNS, LASER_TOP_ROW, 64 - LASER_END_COLUMNS, LASER_ROWS,
                        along, -h / 2, piece, h);
            }
        }
        g.restore();
    }

    public static void drawBombs(GraphicsContext g, Extermination level) {
        double x = level.getPlayerX();
        double y = level.getPlayerY();
        double beam = level.getBeamTimeLeft();
        if (beam > 0) {
            // Fades in quickly and out at the end, and flickers a little in width
            double fade = Math.min(1, Math.min((GameSettings.BEAM_TIME - beam) / 0.15, beam / 0.4));
            double wobble = 0.96 + 0.04 * Math.sin(System.nanoTime() / 4e7);
            double w = GameSettings.BEAM_WIDTH * wobble;
            // The outline: thin at the ship, flaring out like a bell, then straight up to the top
            int steps = 24;
            double[] xs = new double[steps * 2 + 2];
            double[] ys = new double[steps * 2 + 2];
            for (int i = 0; i <= steps; i++) {
                double py = y - GameSettings.BEAM_FLARE * i / steps;
                double half = level.beamHalfWidth(py) * wobble;
                xs[i] = x - half;
                ys[i] = py;
                xs[steps * 2 + 1 - i] = x + half;
                ys[steps * 2 + 1 - i] = py;
            }
            xs[steps] = x - w / 2;
            ys[steps] = 0;
            xs[steps + 1] = x + w / 2;
            ys[steps + 1] = 0;
            g.setGlobalBlendMode(javafx.scene.effect.BlendMode.ADD);
            g.setGlobalAlpha(fade);
            // A blue glow over the whole width the beam hits, brightest in the middle
            g.setFill(new javafx.scene.paint.LinearGradient(x - w / 2, 0, x + w / 2, 0, false,
                    javafx.scene.paint.CycleMethod.NO_CYCLE,
                    new javafx.scene.paint.Stop(0, Color.TRANSPARENT),
                    new javafx.scene.paint.Stop(0.15, Color.web("#01579b", 0.3)),
                    new javafx.scene.paint.Stop(0.32, Color.web("#0288d1", 0.55)),
                    new javafx.scene.paint.Stop(0.5, Color.web("#4fc3f7", 0.8)),
                    new javafx.scene.paint.Stop(0.68, Color.web("#0288d1", 0.55)),
                    new javafx.scene.paint.Stop(0.85, Color.web("#01579b", 0.3)),
                    new javafx.scene.paint.Stop(1, Color.TRANSPARENT)));
            g.fillPolygon(xs, ys, xs.length);
            g.setGlobalBlendMode(javafx.scene.effect.BlendMode.SRC_OVER);
            // The laser picture down the middle
            if (LASER_BEAM != null) {
                drawLaserBeam(g, x, y - GameSettings.PLAYER_HEIGHT / 2, GameSettings.BEAM_TIME - beam, beam); // from the ship's nose
            }
            g.setGlobalAlpha(1);
        }
        double r = level.getBarrierRadius();
        if (r > 0 && BARRIER_SHIELD != null && BARRIER_BURST != null) {
            drawBarrier(g, x, y, r, level.getBarrierTime());
        } else if (r > 0) {
            g.setGlobalBlendMode(javafx.scene.effect.BlendMode.ADD);
            g.setFill(new javafx.scene.paint.RadialGradient(0, 0, x, y, r, false,
                    javafx.scene.paint.CycleMethod.NO_CYCLE,
                    new javafx.scene.paint.Stop(0, Color.TRANSPARENT),
                    new javafx.scene.paint.Stop(0.75, Color.web("#40c8ff", 0.15)),
                    new javafx.scene.paint.Stop(0.95, Color.web("#a0e8ff", 0.6)),
                    new javafx.scene.paint.Stop(1, Color.TRANSPARENT)));
            g.fillOval(x - r, y - r, r * 2, r * 2);
            g.setGlobalBlendMode(javafx.scene.effect.BlendMode.SRC_OVER);
            g.setStroke(Color.web("#c8f4ff", 0.9));
            g.setLineWidth(2);
            g.strokeOval(x - r, y - r, r * 2, r * 2);
            g.setLineWidth(1);
        }
    }

    /** Barrier picture timing (s): each forming frame, each holding frame (looped), and how see-through it is. */
    private static final double BARRIER_FORM_FRAME = 0.03;
    private static final double BARRIER_HOLD_FRAME = 0.06;
    private static final double BARRIER_ALPHA = 0.85;
    /** How strong the burst is as it starts growing; it fades to nothing as it covers the screen. */
    private static final double BURST_ALPHA = 0.8;
    /** Where the shield sits in its frames: the sphere's center and radius, in the 192 and 480 px frames. */
    private static final double SHIELD_CENTER_X = 96, SHIELD_CENTER_Y = 102, SHIELD_RADIUS = 78;
    private static final double BURST_CENTER_X = 240, BURST_CENTER_Y = 255, BURST_RADIUS = 195;

    /**
     * The barrier bomb, from Pipoya's hex shield: it forms around the ship, shimmers while it holds, then
     * flashes, turns into a bare hex frame and fades away as it grows over the screen (its size follows the
     * barrier's real radius, so it covers what it wipes).
     */
    private static void drawBarrier(GraphicsContext g, double x, double y, double r, double time) {
        g.setImageSmoothing(true);
        if (time < GameSettings.BARRIER_HOLD_TIME) {
            int formFrames = 12;
            int frame = (int) (time / BARRIER_FORM_FRAME);
            if (frame >= formFrames) {
                frame = formFrames + (int) ((time - formFrames * BARRIER_FORM_FRAME) / BARRIER_HOLD_FRAME) % 15;
            }
            double scale = r / SHIELD_RADIUS;
            g.setGlobalAlpha(BARRIER_ALPHA);
            g.drawImage(BARRIER_SHIELD, (frame % 9) * 192, (frame / 9) * 192, 192, 192,
                    x - SHIELD_CENTER_X * scale, y - SHIELD_CENTER_Y * scale, 192 * scale, 192 * scale);
        } else {
            double grow = (time - GameSettings.BARRIER_HOLD_TIME) / GameSettings.BARRIER_EXPAND_TIME;
            int frame = Math.max(0, Math.min(7, (int) (grow * 8)));
            double scale = r / BURST_RADIUS;
            // Added on as light, fading out, so the screen behind it stays visible as it grows
            g.setGlobalBlendMode(javafx.scene.effect.BlendMode.ADD);
            g.setGlobalAlpha(BURST_ALPHA * (1 - Math.min(1, grow)));
            g.drawImage(BARRIER_BURST, (frame % 4) * 480, (frame / 4) * 480, 480, 480,
                    x - BURST_CENTER_X * scale, y - BURST_CENTER_Y * scale, 480 * scale, 480 * scale);
            g.setGlobalBlendMode(javafx.scene.effect.BlendMode.SRC_OVER);
        }
        g.setGlobalAlpha(1);
    }

    /** How see-through the HUD gets when the ship is on it (0 = invisible, 1 = solid). */
    private static final double HUD_FADED_ALPHA = 0.2;
    /** The HUD starts fading when the ship is this close to it (px), and is fully faded at HUD_FADE_NEAR. */
    private static final double HUD_FADE_FAR = 70;
    private static final double HUD_FADE_NEAR = 10;

    /**
     * Score, lives, bombs and power, bottom left of the playfield (until the side panel is made). It turns
     * see-through as the ship gets near it, so it doesn't hide the ship or the bullets around it.
     */
    public static void drawRunHud(GraphicsContext g, Extermination level, boolean inSandbox) {
        double w = g.getCanvas().getWidth();
        double left = 12;
        double top = g.getCanvas().getHeight() - 98;
        // How far the ship's edge is from the HUD box
        double boxLeft = left - 6;
        double boxRight = boxLeft + 170;
        double boxTop = top;
        double boxBottom = top + 92;
        double px = level.getPlayerX();
        double py = level.getPlayerY();
        double dx = Math.max(0, Math.max(boxLeft - px, px - boxRight));
        double dy = Math.max(0, Math.max(boxTop - py, py - boxBottom));
        double gap = Math.hypot(dx, dy) - GameSettings.PLAYER_HEIGHT / 2;
        double near = Math.max(0, Math.min(1, (gap - HUD_FADE_NEAR) / (HUD_FADE_FAR - HUD_FADE_NEAR)));
        g.setGlobalAlpha(HUD_FADED_ALPHA + (1 - HUD_FADED_ALPHA) * near);
        g.setFill(Color.color(0, 0, 0, 0.6));
        g.fillRoundRect(left - 6, top, 170, 92, 8, 8);
        g.setFont(Font.font("Monospaced", FontWeight.BOLD, 12));
        g.setFill(Color.WHITE);
        g.fillText(String.format("Score  %09d", level.getScore()), left, top + 14);
        g.setFill(Color.web("#ff6fa8"));
        if (LIFE_ICON != null) {
            // One heart picture per life
            g.fillText("Lives", left, top + 30);
            g.setImageSmoothing(false);
            for (int i = 0; i < level.getLives(); i++) {
                g.drawImage(LIFE_ICON, left + 49 + i * (LIFE_ICON.getWidth() + 1), top + 31 - LIFE_ICON.getHeight());
            }
        } else {
            g.fillText("Lives  " + "\u2665".repeat(level.getLives()), left, top + 30);
        }
        g.setFill(Color.web("#4cff6a"));
        if (BOMB_ITEM != null) {
            // One bomb picture per bomb in stock
            g.fillText("Bombs", left, top + 46);
            g.setImageSmoothing(false);
            for (int i = 0; i < level.getBombs(); i++) {
                g.drawImage(BOMB_ITEM, left + 49 + i * (BOMB_ITEM.getWidth() + 1), top + 47 - BOMB_ITEM.getHeight());
            }
        } else {
            g.fillText("Bombs  " + "\u2605".repeat(level.getBombs()), left, top + 46);
        }
        // Power: a bar that fills to MAX_POWER, with ticks where each power level starts
        g.setFill(Color.web("#ff9a2e"));
        g.fillText(String.format("Power  %3.0f/%.0f", level.getPower(), GameSettings.MAX_POWER), left, top + 62);
        double barW = 156;
        g.setFill(Color.web("#333333"));
        g.fillRect(left, top + 66, barW, 5);
        g.setFill(Color.web("#e8323c"));
        g.fillRect(left, top + 66, barW * level.getPower() / GameSettings.MAX_POWER, 5);
        g.setFill(Color.WHITE);
        for (double[] powerLevel : GameSettings.POWER_LEVELS) {
            if (powerLevel[0] > 0 && powerLevel[0] < GameSettings.MAX_POWER) {
                g.fillRect(left + barW * powerLevel[0] / GameSettings.MAX_POWER, top + 65, 1, 7);
            }
        }
        g.setFill(Color.web("#b0b0b0"));
        g.fillText("Graze  " + level.getGrazes(), left, top + 86);
        g.setGlobalAlpha(1);
        if (level.isOutOfLives() && inSandbox) {
            g.setTextAlign(TextAlignment.CENTER);
            g.setFill(Color.RED);
            g.setFont(Font.font("Monospaced", FontWeight.BOLD, 16));
            g.fillText("OUT OF LIVES (the sandbox keeps going, R restarts)", w / 2, g.getCanvas().getHeight() / 2);
            g.setTextAlign(TextAlignment.LEFT);
        }
    }

    /**
     * A tank (more than 1 health) gets a small health bar above it, and any enemy that's just been hit
     * flashes white so each hit can be seen.
     */
    public static void drawEnemyHealth(GraphicsContext g, Enemy enemy) {
        double scale = enemy.getDesign().getScale();
        double left = enemy.getX() - Alien.WIDTH * scale / 2;
        double top = enemy.getY() - Alien.HEIGHT * scale / 2;
        if (enemy.isFlashing()) {
            g.setGlobalAlpha(0.7);
            g.setFill(Color.WHITE);
            g.fillRect(left, top, Alien.WIDTH * scale, Alien.HEIGHT * scale);
            g.setGlobalAlpha(1);
        }
        int full = enemy.getDesign().getHealth();
        if (full > 1 && !enemy.getDesign().isBoss()) {
            double fraction = Math.max(0, (double) enemy.getHealthLeft() / full);
            g.setFill(Color.web("#550000"));
            g.fillRect(left, top - 7, Alien.WIDTH, 4);
            g.setFill(fraction > 0.5 ? Color.LIMEGREEN : fraction > 0.25 ? Color.ORANGE : Color.RED);
            g.fillRect(left, top - 7, Alien.WIDTH * fraction, 4);
        }
    }

    /**
     * The boss's bar along the top: the current attack's health, how many attacks are left (stars), the
     * time left, and the spell card's name under it when the attack has one.
     */
    public static void drawBossBar(GraphicsContext g, Extermination level) {
        Enemy boss = level.getBoss();
        if (boss == null || !boss.isFighting() || boss.isLeaving()) {
            return;
        }
        ShotPhase attack = boss.getPhase();
        EnemyDesign design = boss.getDesign();
        int left = design.attackCount() - design.attackNumber(boss.getPhaseIndex()); // attacks after this one
        double width = g.getCanvas().getWidth();
        double barLeft = 8 + left * 12 + (left > 0 ? 4 : 0);
        double barRight = width - 52;
        double fraction = boss.isBetweenAttacks() ? 1 : Math.max(0, (double) boss.getAttackHealthLeft() / attack.getCardHealth());
        g.setFill(Color.web("#330000"));
        g.fillRect(barLeft, 26, barRight - barLeft, 6);
        g.setFill(boss.isBetweenAttacks() ? Color.GRAY : Color.web("#ff5a5a"));
        g.fillRect(barLeft, 26, (barRight - barLeft) * fraction, 6);
        // A star for each attack still to come
        g.setFill(Color.GOLD);
        for (int i = 0; i < left; i++) {
            double cx = 13 + i * 12;
            g.fillPolygon(new double[]{cx, cx + 2, cx + 6, cx + 3, cx + 4, cx, cx - 4, cx - 3, cx - 6, cx - 2},
                    new double[]{23, 27, 27, 30, 35, 32, 35, 30, 27, 27}, 10);
        }
        double timeLeft = boss.getAttackTimeLeft();
        if (timeLeft >= 0) {
            g.setTextAlign(TextAlignment.RIGHT);
            g.setFont(Font.font("Monospaced", FontWeight.BOLD, 14));
            g.setFill(timeLeft < 5 ? Color.SALMON : Color.WHITE);
            g.fillText(String.format(Locale.ROOT, "%.1f", timeLeft), width - 6, 34);
            g.setTextAlign(TextAlignment.LEFT);
        }
        String name = attack.getCardName();
        if (!name.isEmpty() && !boss.isBetweenAttacks()) {
            g.setTextAlign(TextAlignment.RIGHT);
            g.setFont(Font.font("Serif", FontWeight.BOLD, 15));
            g.setFill(Color.web("#000000", 0.6));
            g.fillText(name, width - 7, 53);
            g.setFill(Color.web("#ffe08a"));
            g.fillText(name, width - 8, 52);
            g.setStroke(Color.web("#ffe08a", 0.6));
            g.setLineWidth(1);
            g.strokeLine(width - 8 - Math.min(width - 16, name.length() * 8.5), 56, width - 8, 56);
            g.setTextAlign(TextAlignment.LEFT);
        }
    }

    /** An enemy appearing out of nowhere: it fades in inside a shrinking white ring. */
    public static void drawAppearing(GraphicsContext g, Enemy enemy) {
        double progress = enemy.getAppearProgress();
        double scale = enemy.getDesign().getScale();
        g.setGlobalAlpha(progress);
        drawEnemy(g, enemy);
        g.setGlobalAlpha(1 - progress);
        g.setStroke(Color.WHITE);
        g.setLineWidth(2);
        double r = (10 + 25 * (1 - progress)) * scale;
        g.strokeOval(enemy.getX() - r, enemy.getY() - r, r * 2, r * 2);
        g.setGlobalAlpha(1);
    }

    /** Placeholder ship (a simple arrowhead) until there's a sprite. Focus shows the tiny hitbox. */
    /** Enemy deaths: the death animation's frames, one after another, centered where the enemy died. */
    public static void drawDeaths(GraphicsContext g, Extermination level) {
        g.save();
        g.setImageSmoothing(false);
        for (double[] death : level.getDeaths()) {
            int frame = (int) Math.min(death[2] * ENEMY_DEATH_FRAMES.length, ENEMY_DEATH_FRAMES.length - 1);
            javafx.scene.image.Image img = ENEMY_DEATH_FRAMES[frame];
            if (img == null) continue;
            double w = img.getWidth() * ENEMY_DEATH_PIXEL_SCALE * death[3];
            double h = img.getHeight() * ENEMY_DEATH_PIXEL_SCALE * death[3];
            g.drawImage(img, death[0] - w / 2, death[1] - h / 2, w, h);
        }
        g.restore();
    }

    /** Flak explosions: the explosion's frames, one after another, centered where the rocket's kill was. */
    public static void drawFlaks(GraphicsContext g, Extermination level) {
        g.save();
        g.setImageSmoothing(false);
        for (double[] flak : level.getFlaks()) {
            int frame = (int) Math.min(flak[2] * FLAK_FRAMES.length, FLAK_FRAMES.length - 1);
            javafx.scene.image.Image img = FLAK_FRAMES[frame];
            if (img == null) continue;
            double w = img.getWidth() * FLAK_PIXEL_SCALE;
            double h = img.getHeight() * FLAK_PIXEL_SCALE;
            g.drawImage(img, flak[0] - w / 2, flak[1] - h / 2, w, h);
        }
        g.restore();
    }

    /** The ship's shots: bullet pictures, rockets at full power, or plain bars if a picture is missing. */
    public static void drawPlayerShots(GraphicsContext g, Extermination level) {
        g.save();
        g.setImageSmoothing(false); // keeps pixel art sharp
        g.setFill(SHIP_SHOT);
        for (double[] shot : level.getShots()) {
            boolean rocket = shot.length > 4 && shot[4] == 1;
            int stage = shot.length > 5 ? (int) Math.min(shot[5], PLAYER_BULLETS.length - 1) : 0;
            javafx.scene.image.Image img = rocket ? PLAYER_ROCKET : PLAYER_BULLETS[stage];
            double[] size = rocket ? PLAYER_ROCKET_SIZE : PLAYER_BULLET_SIZE;
            if (img == null) {
                g.fillRect(shot[0] - GameSettings.SHOT_WIDTH / 2, shot[1] - GameSettings.SHOT_HEIGHT / 2,
                        GameSettings.SHOT_WIDTH, GameSettings.SHOT_HEIGHT);
                continue;
            }
            g.save();
            g.translate(shot[0], shot[1]);
            g.rotate(Math.toDegrees(Math.atan2(shot[2], -shot[3]))); // points the way it flies
            g.drawImage(img, -size[0] / 2, -size[1] / 2, size[0], size[1]);
            g.restore();
        }
        g.restore();
    }

    /** A flying enemy: its alien picture at its size, turned to point along its path if it's set to. */
    public static void drawEnemy(GraphicsContext g, Enemy enemy) {
        double angle = enemy.getPictureAngle();
        if (angle == 0) {
            ClassicDraw.drawAlien(g, enemy.getType(), enemy.getX(), enemy.getY(), enemy.getDesign().getScale());
            return;
        }
        g.save();
        g.translate(enemy.getX(), enemy.getY());
        g.rotate(angle);
        ClassicDraw.drawAlien(g, enemy.getType(), 0, 0, enemy.getDesign().getScale());
        g.restore();
    }
}
