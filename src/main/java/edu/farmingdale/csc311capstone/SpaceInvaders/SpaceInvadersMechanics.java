package edu.farmingdale.csc311capstone.SpaceInvaders;

import java.util.ArrayList;
import java.util.List;

import edu.farmingdale.csc311capstone.SpaceInvaders.classic.Alien;
import edu.farmingdale.csc311capstone.SpaceInvaders.classic.Bullet;
import edu.farmingdale.csc311capstone.SpaceInvaders.classic.Shield;

/**
 * Game rules for Planet Defense, following the 1978 arcade game. The arcade runs at 60 frames a second and
 * does a little every frame, so this does the same: update() runs fixed 1/60 s ticks.
 *
 * The arcade's screen is 224 x 256 pixels and ours is 560 x 560, so arcade distances are multiplied by
 * ARCADE_X (2.5) sideways and ARCADE_Y (about 2.19) up and down.
 *
 * The arcade rules this follows:
 * - Aliens move one at a time, one per frame, so the formation's speed comes from how many are left: with
 *   55 a full step takes 55 frames (almost a second), with one left it moves every frame. Each step is 2 px
 *   sideways (the last alien moves 3 px going right), and at an edge the whole formation drops 8 px instead
 *   and turns around.
 * - While a shot alien explodes (16 frames) the formation stands still and the cannon can't fire.
 * - Each new wave starts lower: the table below, then it goes back to the second entry from wave 10 on.
 * - There are three kinds of alien shot, at most one of each on screen. One aims at the cannon's column, the
 *   other two take columns from fixed lists. A new shot waits until the others have flown a while (less
 *   time the higher the score), and shots move faster once 8 or fewer aliens are left.
 * - The mystery ship comes every 25.6 s while 8 or more aliens are left, from the left after an odd number of
 *   cannon shots and from the right after an even number. Its points depend on how many shots were fired.
 */
public final class SpaceInvadersMechanics {
    public static final double PLAYFIELD_WIDTH = 560;
    public static final double PLAYFIELD_HEIGHT = 560;

    /** The game runs in fixed 1/60 s steps, like the arcade's 60 frames a second. */
    public static final int TICKS_PER_SECOND = 60;
    public static final double TICK = 1.0 / TICKS_PER_SECOND;
    /** Arcade pixels to ours. */
    public static final double ARCADE_X = PLAYFIELD_WIDTH / 224;
    public static final double ARCADE_Y = PLAYFIELD_HEIGHT / 256;

    // Player cannon: moves left and right along the bottom
    public static final double PLAYER_WIDTH = 36;
    public static final double PLAYER_HEIGHT = 16;
    public static final double PLAYER_Y = PLAYFIELD_HEIGHT - 30;   // center of the cannon
    public static final double PLAYER_STEP = 1 * ARCADE_X;          // per frame (arcade: 1 px)
    public static final double PLAYER_SHOT_STEP = 4 * ARCADE_Y;     // per frame (arcade: 4 px), one shot at a time
    public static final int STARTING_LIVES = 3;
    public static final int EXTRA_LIFE_SCORE = 1500;               // one bonus life, like the arcade
    public static final double RESPAWN_TIME = 1.5;                 // the game pauses while the cannon explodes

    // Alien formation
    public static final int ALIEN_ROWS = 5;
    public static final int ALIEN_COLUMNS = 11;
    public static final double ALIEN_SPACING_X = 40;
    public static final double ALIEN_SPACING_Y = 16 * ARCADE_Y;
    public static final double FORMATION_START_X = 80;             // center of the top-left alien
    /**
     * How high the bottom row starts, in arcade pixels up from the bottom of the screen. Wave 1 starts at 120,
     * waves 2 to 9 use the rest of the arcade's table, and wave 10 starts over at 96.
     */
    public static final int[] WAVE_START_HEIGHTS = {120, 96, 80, 72, 72, 72, 64, 64, 64};
    /** The aliens have landed once the bottom of one is lower than this many arcade pixels up from the bottom. */
    public static final int LANDED_HEIGHT = 40;
    public static final double ALIEN_STEP_X = 2 * ARCADE_X;         // one alien's sideways step (arcade: 2 px)
    public static final double LAST_ALIEN_STEP_RIGHT = 3 * ARCADE_X; // the very last alien is quicker going right
    public static final double ALIEN_STEP_DOWN = 8 * ARCADE_Y;      // the drop at an edge (arcade: 8 px)
    public static final int ALIEN_EXPLODE_TICKS = 16;               // the formation waits while an alien explodes

    // Alien shots
    public static final int SHOT_FRAMES = 3;                        // each alien shot moves every 3rd frame
    public static final double ALIEN_SHOT_STEP = 4 * ARCADE_Y;      // per move (arcade: 4 px)
    public static final double FAST_ALIEN_SHOT_STEP = 5 * ARCADE_Y; // with 8 or fewer aliens left
    public static final int FAST_SHOTS_AT = 8;
    public static final int FIRST_SHOT_DELAY = 48;                  // frames into a wave before the aliens shoot
    /** Score thresholds and how many moves the other shots must have made before a new shot can fire. */
    public static final int[] RELOAD_SCORES = {200, 1000, 2000, 3000};
    public static final int[] RELOAD_MOVES = {48, 16, 11, 8, 7};
    /** Columns (1 to 11, left to right) the plunger and squiggly shots fire from, in turn. */
    public static final int[] PLUNGER_COLUMNS = {1, 7, 1, 1, 1, 4, 11, 1, 6, 3, 1, 1, 11, 9, 2, 8};
    public static final int[] SQUIGGLY_COLUMNS = {11, 1, 6, 3, 1, 1, 11, 9, 2, 8, 2, 11, 4, 7, 10};

    /** The three kinds of alien shot. Only one of each can be on screen. */
    public enum ShotType { ROLLING, PLUNGER, SQUIGGLY }

    // Mystery ship that sometimes crosses the top
    public static final double MYSTERY_Y = 50;
    public static final double MYSTERY_WIDTH = 40;
    public static final double MYSTERY_HEIGHT = 16;
    public static final double MYSTERY_STEP = 2 * ARCADE_X;         // per move, one move every SHOT_FRAMES frames
    public static final int MYSTERY_TICKS = 1536;                   // 25.6 s between mystery ships
    public static final int MYSTERY_MIN_ALIENS = 8;
    /** Mystery ship points, picked by how many shots the cannon has fired (the 8th, 23rd, 38th... give 300). */
    public static final int[] MYSTERY_POINTS = {50, 50, 100, 150, 100, 100, 50, 300, 100, 100, 100, 50, 150, 100, 100};

    // Shields
    public static final int SHIELD_COUNT = 4;
    public static final double SHIELD_TOP = PLAYER_Y - 80;

    private double tickTime = 0;
    private long ticks = 0;

    private double playerX = PLAYFIELD_WIDTH / 2;
    private Bullet playerShot = null;
    private int shotsFired = 0;
    private int lives = STARTING_LIVES;
    private boolean extraLifeGiven = false;
    private double respawnTimeLeft = 0;
    private int score = 0;
    private int wave = 1;

    private final List<Alien> aliens = new ArrayList<>();
    /** The aliens in the order they move: bottom row first, left to right; null once shot. */
    private final Alien[] marchOrder = new Alien[ALIEN_ROWS * ALIEN_COLUMNS];
    private int marchCursor = 0;
    private int marchDirection = 1;                                 // 1 = right, -1 = left
    private boolean droppingThisRound = false;
    /** How low the formation is, counting every drop: it decides when the mystery ship's timer runs. */
    private double rackY = 0;
    private int explodeTicksLeft = 0;
    private boolean aliensLanded = false;

    private final List<Bullet> alienShots = new ArrayList<>();
    private final Bullet[] shotOfType = new Bullet[ShotType.values().length];
    private final int[] shotMoves = new int[ShotType.values().length];
    /** Which kind of alien fired each kind of shot (so each alien type's shot can look different). */
    private final Alien.Type[] shooterOfType = new Alien.Type[ShotType.values().length];
    private int plungerIndex = 0;
    private int squigglyIndex = 0;
    private int fireDelayLeft = FIRST_SHOT_DELAY;
    private boolean alienFireOff = false;
    private final List<Shield> shields = new ArrayList<>();

    private boolean mysteryActive = false;
    private double mysteryX;
    private int mysteryDirection;
    private int mysteryTimer = MYSTERY_TICKS;
    private int lastMysteryPoints = 0;

    // Counts and spots for the sounds and pictures (they don't change the rules)
    private int marchRounds = 0;            // full formation steps, one beat of the march each
    private int aliensDestroyed = 0;
    private int alienShotsFired = 0;
    private int mysteriesDestroyed = 0;
    private double mysteryHitX;
    private long mysteryHitTick = -1000;
    private Alien explodingAlien;           // the last alien shot, shown exploding while the formation waits
    private double deathX;                  // where the cannon was when it was last hit

    /** The arcade rules don't use chance: the same moves always play out the same way. */
    public SpaceInvadersMechanics() {
        startWave();
    }

    /**
     * Advances the game by deltaSeconds, in fixed 1/60 s ticks. dx is -1 (left), 0 or 1 (right) from the
     * arrow keys, and fireHeld is true while the fire key is down.
     */
    public void update(double deltaSeconds, int dx, boolean fireHeld) {
        tickTime += Math.min(deltaSeconds, 0.25);
        while (tickTime >= TICK) {
            tickTime -= TICK;
            tick(dx, fireHeld);
        }
    }

    /** One arcade frame. */
    private void tick(int dx, boolean fireHeld) {
        if (isGameOver()) {
            return;
        }
        // While the cannon is exploding everything waits, like the arcade
        if (respawnTimeLeft > 0) {
            respawnTimeLeft = Math.max(0, respawnTimeLeft - TICK);
            return;
        }
        ticks++;
        movePlayer(dx);
        if (explodeTicksLeft > 0) {
            explodeTicksLeft--;
        } else {
            if (fireHeld && playerShot == null) {
                playerShot = new Bullet(playerX, PLAYER_Y - PLAYER_HEIGHT / 2, -PLAYER_SHOT_STEP);
                shotsFired++;
            }
            marchOneAlien();
        }
        if (ticks % SHOT_FRAMES == 0) {
            updateAlienShots();
            updateMystery();
        }
        updateShot();
        if (aliens.isEmpty() && explodeTicksLeft == 0) {
            wave++;
            startWave();
        }
    }

    // ---------------------------------------------------------------- the march

    /** Moves the next alien in line. When the line starts over, decides whether this round drops and turns. */
    private void marchOneAlien() {
        if (aliens.isEmpty()) {
            return;
        }
        Alien alien = null;
        for (int tries = 0; tries < marchOrder.length && alien == null; tries++) {
            if (marchCursor == 0) {
                startMarchRound();
            }
            alien = marchOrder[marchCursor];
            marchCursor = (marchCursor + 1) % marchOrder.length;
        }
        if (alien == null) {
            return;
        }
        if (droppingThisRound) {
            alien.move(0, ALIEN_STEP_DOWN);
        } else {
            double step = aliens.size() == 1 && marchDirection > 0 ? LAST_ALIEN_STEP_RIGHT : ALIEN_STEP_X;
            alien.move(marchDirection * step, 0);
        }
        // Aliens chew through shields they march into
        for (Shield shield : shields) {
            shield.erase(alien.getLeft(), alien.getTop(), Alien.WIDTH, Alien.HEIGHT);
        }
        // Getting down to the cannon ends the game
        if (alien.getBottom() > PLAYFIELD_HEIGHT - LANDED_HEIGHT * ARCADE_Y) {
            aliensLanded = true;
        }
    }

    /** At the start of each round of moves: if an alien is at the edge, this round drops and turns around. */
    private void startMarchRound() {
        marchRounds++;
        if (droppingThisRound) {
            droppingThisRound = false;   // a drop is always followed by a sideways round
            return;
        }
        double step = aliens.size() == 1 && marchDirection > 0 ? LAST_ALIEN_STEP_RIGHT : ALIEN_STEP_X;
        for (Alien alien : aliens) {
            double nextLeft = alien.getLeft() + marchDirection * step;
            double nextRight = alien.getRight() + marchDirection * step;
            if (nextLeft < 0 || nextRight > PLAYFIELD_WIDTH) {
                droppingThisRound = true;
                marchDirection = -marchDirection;
                rackY += ALIEN_STEP_DOWN;
                return;
            }
        }
    }

    /** Seconds the whole formation takes to make one step: one frame per alien left. */
    public double getStepTime() {
        return aliens.size() * TICK;
    }

    private void movePlayer(int dx) {
        playerX += dx * PLAYER_STEP;
        playerX = clamp(playerX, PLAYER_WIDTH / 2, PLAYFIELD_WIDTH - PLAYER_WIDTH / 2);
    }

    // ---------------------------------------------------------------- alien shots

    /** Moves the alien shots, then lets one kind fire if it's free and the reload wait is over. */
    private void updateAlienShots() {
        double step = aliens.size() <= FAST_SHOTS_AT ? FAST_ALIEN_SHOT_STEP : ALIEN_SHOT_STEP;
        for (ShotType type : ShotType.values()) {
            Bullet shot = shotOfType[type.ordinal()];
            if (shot == null) {
                continue;
            }
            shot.update(step / ALIEN_SHOT_STEP);
            shotMoves[type.ordinal()]++;
            if (shot.isOffScreen() || hitsShield(shot)) {
                removeAlienShot(type);
                continue;
            }
            if (rectsOverlap(shot.getLeft(), shot.getTop(), Bullet.WIDTH, Bullet.HEIGHT,
                    playerX - PLAYER_WIDTH / 2, PLAYER_Y - PLAYER_HEIGHT / 2, PLAYER_WIDTH, PLAYER_HEIGHT)) {
                loseLife();
                return;
            }
        }
        if (fireDelayLeft > 0) {
            fireDelayLeft = Math.max(0, fireDelayLeft - SHOT_FRAMES);
            return;
        }
        if (alienFireOff || aliens.isEmpty()) {
            return;
        }
        // The kinds take turns, one each time the shots move
        ShotType type = ShotType.values()[(int) ((ticks / SHOT_FRAMES) % ShotType.values().length)];
        if (shotOfType[type.ordinal()] != null || !reloaded(type)) {
            return;
        }
        int column;
        switch (type) {
            case ROLLING -> column = columnOver(playerX);
            case PLUNGER -> {
                if (aliens.size() == 1) {
                    return;   // the plunger shot stops when one alien is left
                }
                column = PLUNGER_COLUMNS[plungerIndex] - 1;
                plungerIndex = (plungerIndex + 1) % PLUNGER_COLUMNS.length;
            }
            default -> {
                if (mysteryActive) {
                    return;   // the squiggly shot and the mystery ship take turns
                }
                column = SQUIGGLY_COLUMNS[squigglyIndex] - 1;
                squigglyIndex = (squigglyIndex + 1) % SQUIGGLY_COLUMNS.length;
            }
        }
        Alien shooter = lowestAlienIn(column);
        if (shooter == null) {
            return;   // nobody left in that column, so no shot this time
        }
        Bullet shot = new Bullet(shooter.getX(), shooter.getBottom(), ALIEN_SHOT_STEP);
        shotOfType[type.ordinal()] = shot;
        shotMoves[type.ordinal()] = 0;
        shooterOfType[type.ordinal()] = shooter.getType();
        alienShots.add(shot);
        alienShotsFired++;
    }

    /** True when every other shot on screen has moved more than the reload wait for this score. */
    private boolean reloaded(ShotType type) {
        int wait = RELOAD_MOVES[RELOAD_MOVES.length - 1];
        for (int i = 0; i < RELOAD_SCORES.length; i++) {
            if (score < RELOAD_SCORES[i]) {
                wait = RELOAD_MOVES[i];
                break;
            }
        }
        for (ShotType other : ShotType.values()) {
            if (other != type && shotOfType[other.ordinal()] != null && shotMoves[other.ordinal()] <= wait) {
                return false;
            }
        }
        return true;
    }

    private int columnOver(double x) {
        double firstLeft = Double.MAX_VALUE;
        for (Alien alien : aliens) {
            firstLeft = Math.min(firstLeft, alien.getX() - alien.getColumn() * ALIEN_SPACING_X);
        }
        int column = (int) Math.round((x - firstLeft) / ALIEN_SPACING_X);
        return Math.max(0, Math.min(ALIEN_COLUMNS - 1, column));
    }

    /** The lowest living alien in a column, which is the one that shoots, or null if the column is empty. */
    private Alien lowestAlienIn(int column) {
        Alien lowest = null;
        for (Alien alien : aliens) {
            if (alien.getColumn() == column && (lowest == null || alien.getY() > lowest.getY())) {
                lowest = alien;
            }
        }
        return lowest;
    }

    private void removeAlienShot(ShotType type) {
        alienShots.remove(shotOfType[type.ordinal()]);
        shotOfType[type.ordinal()] = null;
    }

    private void removeAlienShot(Bullet shot) {
        for (ShotType type : ShotType.values()) {
            if (shotOfType[type.ordinal()] == shot) {
                removeAlienShot(type);
                return;
            }
        }
        alienShots.remove(shot);
    }

    private boolean hitsShield(Bullet bullet) {
        for (Shield shield : shields) {
            if (shield.hit(bullet.getLeft(), bullet.getTop(), Bullet.WIDTH, Bullet.HEIGHT)) {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- mystery ship

    private void updateMystery() {
        if (mysteryActive) {
            mysteryX += mysteryDirection * MYSTERY_STEP;
            if (mysteryX < -MYSTERY_WIDTH || mysteryX > PLAYFIELD_WIDTH + MYSTERY_WIDTH) {
                mysteryActive = false;
            }
            return;
        }
        // The timer only runs once the formation has dropped below where wave 1 starts
        if (rackY <= bottomRowY(1)) {
            return;
        }
        mysteryTimer -= SHOT_FRAMES;
        if (mysteryTimer > 0) {
            return;
        }
        if (aliens.size() < MYSTERY_MIN_ALIENS || shotOfType[ShotType.SQUIGGLY.ordinal()] != null) {
            return;   // tries again next time
        }
        mysteryTimer = MYSTERY_TICKS;
        startMystery(shotsFired % 2 == 1 ? 1 : -1);
    }

    /** Sends the mystery ship across from the left (direction 1) or the right (direction -1). */
    private void startMystery(int direction) {
        mysteryActive = true;
        mysteryDirection = direction;
        mysteryX = direction > 0 ? -MYSTERY_WIDTH / 2 : PLAYFIELD_WIDTH + MYSTERY_WIDTH / 2;
    }

    // ---------------------------------------------------------------- the cannon's shot

    private void loseLife() {
        deathX = playerX;
        lives--;
        respawnTimeLeft = RESPAWN_TIME;
        for (ShotType type : ShotType.values()) {
            shotOfType[type.ordinal()] = null;
        }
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

    private void updateShot() {
        if (playerShot == null) {
            return;
        }
        playerShot.update(1);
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
                removeAlienShot(alienShot);
                playerShot = null;
                return;
            }
        }
        // The first alien touched is destroyed and the shot is used up
        for (Alien alien : aliens) {
            if (rectsOverlap(playerShot.getLeft(), playerShot.getTop(), Bullet.WIDTH, Bullet.HEIGHT,
                    alien.getLeft(), alien.getTop(), Alien.WIDTH, Alien.HEIGHT)) {
                aliens.remove(alien);
                for (int i = 0; i < marchOrder.length; i++) {
                    if (marchOrder[i] == alien) {
                        marchOrder[i] = null;
                    }
                }
                addScore(alien.getType().getPoints());
                explodeTicksLeft = ALIEN_EXPLODE_TICKS;
                explodingAlien = alien;
                aliensDestroyed++;
                playerShot = null;
                return;
            }
        }
        if (mysteryActive && rectsOverlap(playerShot.getLeft(), playerShot.getTop(), Bullet.WIDTH, Bullet.HEIGHT,
                mysteryX - MYSTERY_WIDTH / 2, MYSTERY_Y - MYSTERY_HEIGHT / 2, MYSTERY_WIDTH, MYSTERY_HEIGHT)) {
            lastMysteryPoints = MYSTERY_POINTS[(shotsFired - 1) % MYSTERY_POINTS.length];
            addScore(lastMysteryPoints);
            mysteryActive = false;
            mysteriesDestroyed++;
            mysteryHitX = mysteryX;
            mysteryHitTick = ticks;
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

    // ---------------------------------------------------------------- waves

    /** Where a wave's bottom row starts: the y of the aliens' centers, in our pixels. */
    static double bottomRowY(int wave) {
        int index = wave <= 1 ? 0 : 1 + (wave - 2) % (WAVE_START_HEIGHTS.length - 1);
        return PLAYFIELD_HEIGHT - WAVE_START_HEIGHTS[index] * ARCADE_Y - Alien.HEIGHT / 2;
    }

    /** Builds a fresh formation (lower on later waves, see WAVE_START_HEIGHTS) and fresh shields. */
    private void startWave() {
        aliens.clear();
        alienShots.clear();
        for (ShotType type : ShotType.values()) {
            shotOfType[type.ordinal()] = null;
        }
        playerShot = null;
        marchDirection = 1;
        marchCursor = 0;
        droppingThisRound = false;
        explodeTicksLeft = 0;
        fireDelayLeft = FIRST_SHOT_DELAY;
        mysteryActive = false;
        mysteryTimer = MYSTERY_TICKS;
        rackY = bottomRowY(wave);
        for (int row = 0; row < ALIEN_ROWS; row++) {
            Alien.Type type = row == 0 ? Alien.Type.SQUID : row <= 2 ? Alien.Type.CRAB : Alien.Type.OCTOPUS;
            for (int col = 0; col < ALIEN_COLUMNS; col++) {
                Alien alien = new Alien(FORMATION_START_X + col * ALIEN_SPACING_X,
                        rackY - (ALIEN_ROWS - 1 - row) * ALIEN_SPACING_Y, type, col);
                aliens.add(alien);
                // Bottom row moves first
                marchOrder[(ALIEN_ROWS - 1 - row) * ALIEN_COLUMNS + col] = alien;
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
        alienFireOff = true;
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

    /** How many shots the cannon has fired this game (it picks the mystery ship's points). */
    public int getShotsFired() {
        return shotsFired;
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

    /** How many times the whole formation has started a step (the march plays one beat each time). */
    public int getMarchRounds() {
        return marchRounds;
    }

    public int getAliensDestroyed() {
        return aliensDestroyed;
    }

    public int getAlienShotsFired() {
        return alienShotsFired;
    }

    public int getMysteriesDestroyed() {
        return mysteriesDestroyed;
    }

    /** The alien that was just shot, while it's exploding (the formation waits), or null. */
    public Alien getExplodingAlien() {
        return explodeTicksLeft > 0 ? explodingAlien : null;
    }

    /** How far the shot alien's explosion has played, from 0 (just hit) to 1 (gone). */
    public double getExplosionProgress() {
        return 1 - (double) explodeTicksLeft / ALIEN_EXPLODE_TICKS;
    }

    /** Where the cannon was when it was last hit (its explosion plays there; it comes back in the middle). */
    public double getDeathX() {
        return deathX;
    }

    /** How far the cannon's explosion has played, from 0 (just hit) to 1 (back in play). */
    public double getRespawnProgress() {
        return 1 - respawnTimeLeft / RESPAWN_TIME;
    }

    /** Where the last mystery ship was hit, and whether its points are still showing (for 1 s after). */
    public double getMysteryHitX() {
        return mysteryHitX;
    }

    public boolean isMysteryScoreShowing() {
        return ticks - mysteryHitTick < TICKS_PER_SECOND;
    }

    /** Which kind an alien shot is (to draw each kind differently). */
    public ShotType getShotType(Bullet shot) {
        for (ShotType type : ShotType.values()) {
            if (shotOfType[type.ordinal()] == shot) {
                return type;
            }
        }
        return ShotType.ROLLING;
    }

    /** Which kind of alien fired this shot (octopus if it isn't known). */
    public Alien.Type getShooterType(Bullet shot) {
        for (ShotType type : ShotType.values()) {
            if (shotOfType[type.ordinal()] == shot && shooterOfType[type.ordinal()] != null) {
                return shooterOfType[type.ordinal()];
            }
        }
        return Alien.Type.OCTOPUS;
    }

    /** Arcade frames played so far (to animate the shots and explosions in step with the game). */
    public long getTicks() {
        return ticks;
    }
}
