package edu.farmingdale.csc311capstone.SpaceInvaders.graphics;

import edu.farmingdale.csc311capstone.SpaceInvaders.extermination.EnemyDesign;
import edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Extermination;
import edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Wave;
import edu.farmingdale.csc311capstone.SpaceInvaders.extermination.GameSettings;
import javafx.scene.canvas.GraphicsContext;

import java.util.List;

import static edu.farmingdale.csc311capstone.SpaceInvaders.graphics.Sprites.loadImage;

/**
 * The colossal asteroid (Dolkyns' Asteroid Pack, the rock asteroid, pixelated to match the game). On a stage
 * with tanks before its boss, it creeps in from the top right when the first tank wave starts and comes closer
 * each time the tanks on screen are all killed (a round; tanks that come back count again), until during the
 * last round its edge is at the dead center.
 * As soon as every enemy before the boss is gone it speeds up and slides on over the whole screen and off the bottom left,
 * easing off a little while it covers the screen but never stopping, and only then does the boss come. It always speeds up
 * and slows down gradually, like something that heavy would. The level song dips while it passes. While it
 * creeps in it's behind everything (the ship, enemies, items and bullets are drawn over it); while it passes it
 * goes over the ship and all, so the ship is hidden until it's gone (the score and lives stay on top). Enemy
 * bullets left over vanish as it passes, so nothing hidden can hit the ship.
 */
public final class BossAsteroid {
    private static final javafx.scene.image.Image ASTEROID = loadImage("bg_rock_asteroid.png");
    private static final int ASTEROID_FRAMES = 32;
    private static final int ASTEROID_COLUMNS = 8;              // the frames are laid out 8 across, 4 down
    private static final double ASTEROID_FRAME_RATE = 2;        // frames per second of its slow tumble (16 s a turn)
    private static final double ASTEROID_PIXEL_SCALE = 11.5;    // screen pixels per asteroid pixel (enough to cover the screen)
    // How far its center is from the screen's center, along the line to the top right corner (px; less than 0 = past it)
    private static final double ASTEROID_OFF = 1320;            // out of sight
    private static final double ASTEROID_START = 900;           // where it starts creeping in from, just out of sight
    private static final double ASTEROID_PEEK = 740;            // just poking in at the corner
    private static final double ASTEROID_EDGE_AT_MIDDLE = 470;  // its edge at the dead center
    private static final double ASTEROID_CLOSEST = 400;         // it doesn't drift closer than this before it passes
    // Creeping in: it drifts toward its spot, slower the closer it gets, and keeps drifting a little once there
    private static final double ASTEROID_CREEP_MAX = 10;        // px/s, the fastest it creeps
    private static final double ASTEROID_CREEP_MIN = 1.5;       // px/s, it always keeps drifting in at least this much
    private static final double ASTEROID_CREEP_EASE = 0.06;     // creeping speed for each px it still has to go (px/s per px)
    private static final double ASTEROID_CREEP_ACCEL = 2;       // px/s each second: how gradually its creeping speed changes
    // Passing: a little slower while it's over the whole screen (a split second fully covered), faster farther away
    private static final double ASTEROID_PASS_SLOW = 70;        // px/s at the middle
    private static final double ASTEROID_PASS_FAST = 320;       // px/s this far or more from the middle:
    private static final double ASTEROID_PASS_SPAN = 350;       // px
    private static final double ASTEROID_PASS_ACCEL = 120;      // px/s each second: how quickly its passing speed changes
    private static final double ASTEROID_MUSIC_SPAN = 700;      // px past the middle it takes for the boss song to fade all the way in
    /** Where the asteroid is in the level it belongs to: its distance (as above), speed toward the bottom left, and how far along it is. */
    private Extermination asteroidLevel;
    private double asteroidLastTime;
    private double asteroidDistance = ASTEROID_START;
    private double asteroidSpeed;
    private boolean asteroidPassing, asteroidPassed;
    private double asteroidPassFrom; // where it was when it started passing
    private static final double RUMBLE_SWELL = 200;    // px the asteroid moves after it starts passing while the rumble swells up

    /**
     * The stage's asteroid plan: {the boss's first wave (the waves at the end with only bosses), the first wave with
     * tanks, how many rounds of tanks there are before the boss}; or null when the stage has no asteroid (no
     * tanks, or no boss at the end).
     */
    private static int[] plan(Extermination level) {
        List<Wave> waves = level.getWaves();
        int count = waves.size();
        boolean[] hasEnemies = new boolean[count];
        boolean[] onlyBosses = new boolean[count];
        int[] tankRounds = new int[count]; // how many times the wave's tanks come (they come back after they're killed)
        java.util.Arrays.fill(onlyBosses, true);
        for (EnemyDesign design : level.getLayout()) {
            int wave = design.getWave();
            if (wave < 0 || wave >= count) {
                continue;
            }
            hasEnemies[wave] = true;
            if (design.isBoss()) {
                continue;
            }
            onlyBosses[wave] = false;
            if (design.getHealth() >= GameSettings.TANK_HEALTH) {
                tankRounds[wave] = Math.max(tankRounds[wave], design.getRepeats() + 1);
            }
        }
        int bossWave = count;
        while (bossWave > 0 && hasEnemies[bossWave - 1] && onlyBosses[bossWave - 1]) {
            bossWave--;
        }
        int firstTankWave = -1;
        int rounds = 0;
        for (int k = 0; k < bossWave; k++) {
            if (tankRounds[k] > 0 && firstTankWave < 0) {
                firstTankWave = k;
            }
            rounds += tankRounds[k];
        }
        if (rounds == 0 && level.isDemo() && bossWave > 0) {
            firstTankWave = 0; // the demo has no tanks: the asteroid creeps in during the first wave and passes when it's cleared
            rounds = 1;
        }
        if (bossWave == count || bossWave == 0 || rounds == 0) {
            return null;
        }
        return new int[]{bossWave, firstTankWave, rounds};
    }

    /**
     * Moves the asteroid on by one game tick. It creeps in once the first tanks come, heading for a spot that gets
     * closer each time the tanks on screen are all killed (the edge at the dead center for the last round), and
     * starts passing as soon as every enemy before the boss is gone (the wave before the boss is cleared). Its speed only ever changes gradually.
     */
    public void step(Extermination level, double seconds) {
        if (asteroidLevel != level || level.getLevelTime() < asteroidLastTime) {
            asteroidDistance = ASTEROID_START; // a new level, or the level started over
            asteroidSpeed = 0;
            asteroidPassing = false;
            asteroidPassed = false;
        }
        asteroidLevel = level;
        asteroidLastTime = level.getLevelTime();
        int[] plan = plan(level);
        if (plan == null || asteroidPassed || level.getWaveStartTime(plan[1]) < 0) {
            return;
        }
        if (!asteroidPassing && level.getWaveClearTime(plan[0] - 1) >= 0) {
            asteroidPassing = true;
            asteroidPassFrom = asteroidDistance;
        }
        if (asteroidPassing) {
            double wanted = ASTEROID_PASS_SLOW + (ASTEROID_PASS_FAST - ASTEROID_PASS_SLOW)
                    * Math.min(1, Math.abs(asteroidDistance) / ASTEROID_PASS_SPAN);
            asteroidSpeed = approach(asteroidSpeed, wanted, ASTEROID_PASS_ACCEL * seconds);
        } else {
            int rounds = plan[2];
            int killed = level.getTanksGoneTimes().size();
            double spot = killed == 0 ? ASTEROID_PEEK
                    : killed >= rounds - 1 ? ASTEROID_EDGE_AT_MIDDLE
                    : ASTEROID_PEEK + (ASTEROID_EDGE_AT_MIDDLE - ASTEROID_PEEK) * killed / (rounds - 1);
            double wanted = Math.max(ASTEROID_CREEP_MIN, Math.min(ASTEROID_CREEP_MAX, (asteroidDistance - spot) * ASTEROID_CREEP_EASE));
            if (asteroidDistance <= ASTEROID_CLOSEST) {
                wanted = 0;
            }
            asteroidSpeed = approach(asteroidSpeed, wanted, ASTEROID_CREEP_ACCEL * seconds);
        }
        asteroidDistance -= asteroidSpeed * seconds;
        if (asteroidDistance <= -ASTEROID_OFF) {
            asteroidPassing = false;
            asteroidPassed = true;
        }
    }

    /**
     * Where the asteroid is now: {distance from the screen's center toward the top right corner, -1 while creeping
     * in / 0 while passing / 1 once it has passed, the boss's first wave}; or null when the stage has no asteroid.
     */
    public double[] state(Extermination level) {
        int[] plan = plan(level);
        if (plan == null || asteroidLevel != level) {
            return null;
        }
        return new double[]{asteroidDistance, asteroidPassed ? 1 : asteroidPassing ? 0 : -1, plan[0]};
    }

    /** from moved toward to by at most step. */
    private static double approach(double from, double to, double step) {
        return from > to ? Math.max(to, from - step) : Math.min(to, from + step);
    }

    /**
     * How loud the asteroid's rumble is (0 to 1): it swells as the asteroid starts passing, is loudest with the
     * screen covered, and dies away as it moves off. Silent the rest of the time.
     */
    public double rumbleLevel(Extermination level) {
        double[] asteroid = state(level);
        if (asteroid == null || asteroid[1] != 0) {
            return 0;
        }
        double distance = asteroid[0];
        double swell = Math.min(1, (asteroidPassFrom - distance) / RUMBLE_SWELL);
        double near = Math.pow(1 - Math.min(1, Math.abs(distance) / ASTEROID_OFF), 0.7); // fades to nothing as it leaves
        return Math.max(0, swell) * near;
    }

    /** True once the stage's asteroid has crossed the middle of the screen: from then on it's the boss's part of the stage. */
    public boolean isPast(Extermination level) {
        double[] asteroid = state(level);
        return asteroid != null && (asteroid[1] == 1 || asteroid[1] == 0 && asteroid[0] <= 0);
    }

    /** How loud the level song is because of the asteroid (times normal): it fades away as the asteroid covers the screen. */
    public double levelMusicLevel(Extermination level) {
        double[] asteroid = state(level);
        if (asteroid == null || asteroid[1] != 0) {
            return 1;
        }
        return Math.max(0, Math.min(1, asteroid[0] / ASTEROID_EDGE_AT_MIDDLE));
    }

    /** How loud the boss song is (times normal): it fades in as the asteroid moves off, then stays up. */
    public double bossMusicLevel(Extermination level) {
        double[] asteroid = state(level);
        if (asteroid == null || asteroid[1] != 0) {
            return 1;
        }
        return Math.max(0, Math.min(1, -asteroid[0] / ASTEROID_MUSIC_SPAN));
    }

    /** The colossal asteroid where it is now, tumbling slowly (nothing when it's out of sight or the stage has none). */
    public void draw(GraphicsContext g, Extermination level) {
        double[] asteroid = state(level);
        if (asteroid == null || Math.abs(asteroid[0]) >= ASTEROID_OFF) {
            return;
        }
        double frameWidth = ASTEROID.getWidth() / ASTEROID_COLUMNS;
        double frameHeight = ASTEROID.getHeight() / (ASTEROID_FRAMES / ASTEROID_COLUMNS);
        double width = frameWidth * ASTEROID_PIXEL_SCALE;
        double height = frameHeight * ASTEROID_PIXEL_SCALE;
        double along = asteroid[0] / Math.sqrt(2);
        double centerX = g.getCanvas().getWidth() / 2 + along;
        double centerY = g.getCanvas().getHeight() / 2 - along;
        int frame = Math.floorMod((int) (level.getLevelTime() * ASTEROID_FRAME_RATE), ASTEROID_FRAMES);
        // Only the part that's on screen is drawn (it's far bigger than the screen while it passes)
        double left = centerX - width / 2;
        double top = centerY - height / 2;
        double fromX = Math.max(0, left);
        double fromY = Math.max(0, top);
        double toX = Math.min(g.getCanvas().getWidth(), left + width);
        double toY = Math.min(g.getCanvas().getHeight(), top + height);
        if (toX <= fromX || toY <= fromY) {
            return;
        }
        g.save();
        g.setImageSmoothing(false); // big chunky pixels, like the rest of the art
        double frameX = frame % ASTEROID_COLUMNS * frameWidth;
        double frameY = frame / ASTEROID_COLUMNS * frameHeight;
        g.drawImage(ASTEROID, frameX + (fromX - left) / ASTEROID_PIXEL_SCALE, frameY + (fromY - top) / ASTEROID_PIXEL_SCALE,
                (toX - fromX) / ASTEROID_PIXEL_SCALE, (toY - fromY) / ASTEROID_PIXEL_SCALE, fromX, fromY, toX - fromX, toY - fromY);
        g.restore();
    }
}
