package edu.farmingdale.csc311capstone.SpaceInvaders;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import edu.farmingdale.csc311capstone.SpaceInvaders.classic.Alien;
import edu.farmingdale.csc311capstone.SpaceInvaders.classic.Bullet;
import edu.farmingdale.csc311capstone.SpaceInvaders.classic.Shield;

public final class SpaceInvadersMechanics {
    public static final double PLAYFIELD_WIDTH = 560;
    public static final double PLAYFIELD_HEIGHT = 560;

    // Player cannon: moves left and right along the bottom
    public static final double PLAYER_WIDTH = 36;
    public static final double PLAYER_HEIGHT = 16;
    public static final double PLAYER_Y = PLAYFIELD_HEIGHT - 30;   // center of the cannon
    public static final double PLAYER_SPEED = 220;                 // pixels per second
    public static final double PLAYER_SHOT_SPEED = 500;            // only one shot on screen at a time
    public static final int STARTING_LIVES = 3;
    public static final int EXTRA_LIFE_SCORE = 1500;               // one bonus life, like the arcade
    public static final double RESPAWN_TIME = 1.5;                 // the game pauses while the cannon explodes

    // Alien formation
    public static final int ALIEN_ROWS = 5;
    public static final int ALIEN_COLUMNS = 11;
    public static final double ALIEN_SPACING_X = 40;
    public static final double ALIEN_SPACING_Y = 32;
    public static final double FORMATION_START_X = 80;             // center of the top-left alien
    public static final double FORMATION_START_Y = 90;
    public static final double WAVE_START_DROP = 16;               // each new wave starts this much lower
    public static final double MAX_WAVE_START_DROP = 96;
    public static final double ALIEN_STEP_X = 10;                  // the formation moves in little jumps
    public static final double ALIEN_STEP_DOWN = 16;               // and drops when it reaches an edge
    public static final double SLOWEST_STEP_TIME = 0.6;            // seconds between jumps with all 55 aliens
    public static final double FASTEST_STEP_TIME = 0.03;           // the last alien races
    public static final double ALIEN_SHOT_SPEED = 200;
    public static final double ALIEN_FIRE_INTERVAL = 0.9;          // average seconds between alien shots
    public static final int MAX_ALIEN_SHOTS = 3;

    // Mystery ship that sometimes crosses the top
    public static final double MYSTERY_Y = 50;
    public static final double MYSTERY_WIDTH = 40;
    public static final double MYSTERY_HEIGHT = 16;
    public static final double MYSTERY_SPEED = 120;
    public static final double MYSTERY_MIN_WAIT = 20;
    public static final double MYSTERY_MAX_WAIT = 30;
    public static final int[] MYSTERY_POINTS = {50, 100, 150, 300};

    // Shields
    public static final int SHIELD_COUNT = 4;
    public static final double SHIELD_TOP = PLAYER_Y - 80;

    private final Random random;

    private double playerX = PLAYFIELD_WIDTH / 2;
    private Bullet playerShot = null;
    private int lives = STARTING_LIVES;
    private boolean extraLifeGiven = false;
    private double respawnTimeLeft = 0;
    private int score = 0;
    private int wave = 1;

    private final List<Alien> aliens = new ArrayList<>();
    private int marchDirection = 1;                                 // 1 = right, -1 = left
    private double stepTimer = 0;
    private boolean aliensLanded = false;
    private final List<Bullet> alienShots = new ArrayList<>();
    private double alienFireTimer = ALIEN_FIRE_INTERVAL;
    private final List<Shield> shields = new ArrayList<>();

    private boolean mysteryActive = false;
    private double mysteryX;
    private int mysteryDirection;
    private double mysteryTimer;
    private int lastMysteryPoints = 0;

    public SpaceInvadersMechanics() {
        this(new Random());
    }

    /** Tests pass a seeded Random so alien fire is predictable. */
    SpaceInvadersMechanics(Random random) {
        this.random = random;
        mysteryTimer = nextMysteryWait();
        startWave();
    }

    /**
     * Advances the game by one frame. dx is -1 (left), 0 or 1 (right) from the arrow keys,
     * and fireHeld is true while the fire key is down.
     */
    public void update(double deltaSeconds, int dx, boolean fireHeld) {
        if (isGameOver()) {
            return;
        }
        // While the cannon is exploding everything waits, like the arcade
        if (respawnTimeLeft > 0) {
            respawnTimeLeft = Math.max(0, respawnTimeLeft - deltaSeconds);
            return;
        }
        movePlayer(deltaSeconds, dx);
        if (fireHeld && playerShot == null) {
            playerShot = new Bullet(playerX, PLAYER_Y - PLAYER_HEIGHT / 2, -PLAYER_SHOT_SPEED);
        }
        marchAliens(deltaSeconds);
        updateAlienFire(deltaSeconds);
        updateMystery(deltaSeconds);
        updateShot(deltaSeconds);
        updateAlienShots(deltaSeconds);
        if (aliens.isEmpty()) {
            wave++;
            startWave();
        }
    }

    private void updateMystery(double deltaSeconds) {
        if (mysteryActive) {
            mysteryX += mysteryDirection * MYSTERY_SPEED * deltaSeconds;
            if (mysteryX < -MYSTERY_WIDTH || mysteryX > PLAYFIELD_WIDTH + MYSTERY_WIDTH) {
                mysteryActive = false;
                mysteryTimer = nextMysteryWait();
            }
            return;
        }
        mysteryTimer -= deltaSeconds;
        if (mysteryTimer <= 0) {
            startMystery(random.nextBoolean() ? 1 : -1);
        }
    }

    /** Sends the mystery ship across from the left (direction 1) or the right (direction -1). */
    private void startMystery(int direction) {
        mysteryActive = true;
        mysteryDirection = direction;
        mysteryX = direction > 0 ? -MYSTERY_WIDTH / 2 : PLAYFIELD_WIDTH + MYSTERY_WIDTH / 2;
    }

    private double nextMysteryWait() {
        return MYSTERY_MIN_WAIT + random.nextDouble() * (MYSTERY_MAX_WAIT - MYSTERY_MIN_WAIT);
    }

    /** Time between formation jumps: slow with a full formation, faster as aliens die. */
    public double getStepTime() {
        double fraction = aliens.size() / (double) (ALIEN_ROWS * ALIEN_COLUMNS);
        return FASTEST_STEP_TIME + (SLOWEST_STEP_TIME - FASTEST_STEP_TIME) * fraction;
    }

    private void marchAliens(double deltaSeconds) {
        stepTimer += deltaSeconds;
        while (stepTimer >= getStepTime() && !aliens.isEmpty()) {
            stepTimer -= getStepTime();
            stepFormation();
        }
    }

    /** One jump sideways, or a drop and turn around if the next jump would leave the playfield. */
    private void stepFormation() {
        boolean hitsEdge = false;
        for (Alien alien : aliens) {
            double nextLeft = alien.getLeft() + marchDirection * ALIEN_STEP_X;
            double nextRight = alien.getRight() + marchDirection * ALIEN_STEP_X;
            if (nextLeft < 0 || nextRight > PLAYFIELD_WIDTH) {
                hitsEdge = true;
                break;
            }
        }
        for (Alien alien : aliens) {
            if (hitsEdge) {
                alien.move(0, ALIEN_STEP_DOWN);
            } else {
                alien.move(marchDirection * ALIEN_STEP_X, 0);
            }
            // Aliens chew through shields they march into
            for (Shield shield : shields) {
                shield.erase(alien.getLeft(), alien.getTop(), Alien.WIDTH, Alien.HEIGHT);
            }
            // Reaching the cannon's row ends the game
            if (alien.getBottom() >= PLAYER_Y - PLAYER_HEIGHT / 2) {
                aliensLanded = true;
            }
        }
        if (hitsEdge) {
            marchDirection = -marchDirection;
        }
    }

    private void movePlayer(double deltaSeconds, int dx) {
        playerX += dx * PLAYER_SPEED * deltaSeconds;
        playerX = clamp(playerX, PLAYER_WIDTH / 2, PLAYFIELD_WIDTH - PLAYER_WIDTH / 2);
    }

    private void updateAlienFire(double deltaSeconds) {
        alienFireTimer -= deltaSeconds;
        if (alienFireTimer > 0) {
            return;
        }
        alienFireTimer += ALIEN_FIRE_INTERVAL * (0.5 + random.nextDouble());
        if (alienShots.size() >= MAX_ALIEN_SHOTS || aliens.isEmpty()) {
            return;
        }
        // A random column fires, from its lowest alien so shots never pass through other aliens
        Alien shooter = aliens.get(random.nextInt(aliens.size()));
        for (Alien alien : aliens) {
            if (alien.getColumn() == shooter.getColumn() && alien.getY() > shooter.getY()) {
                shooter = alien;
            }
        }
        alienShots.add(new Bullet(shooter.getX(), shooter.getBottom(), ALIEN_SHOT_SPEED));
    }

    private void updateAlienShots(double deltaSeconds) {
        for (Bullet shot : alienShots) {
            shot.update(deltaSeconds);
        }
        alienShots.removeIf(Bullet::isOffScreen);
        alienShots.removeIf(this::hitsShield);
        for (Bullet shot : alienShots) {
            if (rectsOverlap(shot.getLeft(), shot.getTop(), Bullet.WIDTH, Bullet.HEIGHT,
                    playerX - PLAYER_WIDTH / 2, PLAYER_Y - PLAYER_HEIGHT / 2, PLAYER_WIDTH, PLAYER_HEIGHT)) {
                loseLife();
                return;
            }
        }
    }

    private boolean hitsShield(Bullet bullet) {
        for (Shield shield : shields) {
            if (shield.hit(bullet.getLeft(), bullet.getTop(), Bullet.WIDTH, Bullet.HEIGHT)) {
                return true;
            }
        }
        return false;
    }

    private void loseLife() {
        lives--;
        respawnTimeLeft = RESPAWN_TIME;
        alienShots.clear();
        playerShot = null;
        playerX = PLAYFIELD_WIDTH / 2;
    }

    private void addScore(int points) {
        score += points;
        if (!extraLifeGiven && score >= EXTRA_LIFE_SCORE) {
            extraLifeGiven = true;
            lives++;
        }
    }

    private void updateShot(double deltaSeconds) {
        if (playerShot == null) {
            return;
        }
        playerShot.update(deltaSeconds);
        if (playerShot.isOffScreen()) {
            playerShot = null;
            return;
        }
        // Shields stop the shot and lose a block
        if (hitsShield(playerShot)) {
            playerShot = null;
            return;
        }
        // Meeting an alien shot head on destroys both
        for (Bullet alienShot : alienShots) {
            if (rectsOverlap(playerShot.getLeft(), playerShot.getTop(), Bullet.WIDTH, Bullet.HEIGHT,
                    alienShot.getLeft(), alienShot.getTop(), Bullet.WIDTH, Bullet.HEIGHT)) {
                alienShots.remove(alienShot);
                playerShot = null;
                return;
            }
        }
        // The first alien touched is destroyed and the shot is used up
        for (Alien alien : aliens) {
            if (rectsOverlap(playerShot.getLeft(), playerShot.getTop(), Bullet.WIDTH, Bullet.HEIGHT,
                    alien.getLeft(), alien.getTop(), Alien.WIDTH, Alien.HEIGHT)) {
                aliens.remove(alien);
                addScore(alien.getType().getPoints());
                playerShot = null;
                return;
            }
        }
        if (mysteryActive && rectsOverlap(playerShot.getLeft(), playerShot.getTop(), Bullet.WIDTH, Bullet.HEIGHT,
                mysteryX - MYSTERY_WIDTH / 2, MYSTERY_Y - MYSTERY_HEIGHT / 2, MYSTERY_WIDTH, MYSTERY_HEIGHT)) {
            lastMysteryPoints = MYSTERY_POINTS[random.nextInt(MYSTERY_POINTS.length)];
            addScore(lastMysteryPoints);
            mysteryActive = false;
            mysteryTimer = nextMysteryWait();
            playerShot = null;
        }
    }

    static boolean rectsOverlap(double ax, double ay, double aw, double ah,
                                double bx, double by, double bw, double bh) {
        return ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by;
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    /** Builds a fresh formation (a little lower each wave) and fresh shields. */
    private void startWave() {
        aliens.clear();
        alienShots.clear();
        playerShot = null;
        marchDirection = 1;
        stepTimer = 0;
        double drop = Math.min(MAX_WAVE_START_DROP, (wave - 1) * WAVE_START_DROP);
        for (int row = 0; row < ALIEN_ROWS; row++) {
            Alien.Type type = row == 0 ? Alien.Type.SQUID : row <= 2 ? Alien.Type.CRAB : Alien.Type.OCTOPUS;
            for (int col = 0; col < ALIEN_COLUMNS; col++) {
                aliens.add(new Alien(FORMATION_START_X + col * ALIEN_SPACING_X,
                        FORMATION_START_Y + drop + row * ALIEN_SPACING_Y, type, col));
            }
        }
        shields.clear();
        double gap = (PLAYFIELD_WIDTH - SHIELD_COUNT * Shield.WIDTH) / (SHIELD_COUNT + 1);
        for (int i = 0; i < SHIELD_COUNT; i++) {
            shields.add(new Shield(gap + i * (Shield.WIDTH + gap), SHIELD_TOP));
        }
    }

    public double getPlayerX() {
        return playerX;
    }

    public Bullet getPlayerShot() {
        return playerShot;
    }

    /** Puts an alien shot on screen. Used by tests. */
    void addAlienShot(Bullet shot) {
        alienShots.add(shot);
    }

    /** Starts the mystery ship right away at x. Used by tests. */
    void startMysteryForTest(int direction, double x) {
        startMystery(direction);
        mysteryX = x;
    }

    /** Stops aliens from firing on their own. Used by tests. */
    void disableAlienFire() {
        alienFireTimer = Double.POSITIVE_INFINITY;
    }

    /** Adds points as if something was shot. Used by tests. */
    void addScoreForTest(int points) {
        addScore(points);
    }

    /** True once the aliens reach the cannon or the last life is lost. */
    public boolean isGameOver() {
        return lives <= 0 || aliensLanded;
    }

    public boolean isMysteryActive() {
        return mysteryActive;
    }

    public double getMysteryX() {
        return mysteryX;
    }

    /** Points from the last mystery ship hit, 0 if none has been hit yet. */
    public int getLastMysteryPoints() {
        return lastMysteryPoints;
    }

    public boolean isRespawning() {
        return respawnTimeLeft > 0;
    }

    public List<Bullet> getAlienShots() {
        return alienShots;
    }

    public int getLives() {
        return lives;
    }

    public int getScore() {
        return score;
    }

    public int getWave() {
        return wave;
    }

    public List<Alien> getAliens() {
        return aliens;
    }

    public List<Shield> getShields() {
        return shields;
    }
}
