package edu.farmingdale.csc311capstone.SpaceInvaders.extermination;

import edu.farmingdale.csc311capstone.SpaceInvaders.classic.Alien;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

import static edu.farmingdale.csc311capstone.SpaceInvaders.SpaceInvadersMechanics.PLAYFIELD_HEIGHT;
import static edu.farmingdale.csc311capstone.SpaceInvaders.SpaceInvadersMechanics.PLAYFIELD_WIDTH;
import static edu.farmingdale.csc311capstone.SpaceInvaders.extermination.GameSettings.*;
import static edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Stages.STAGES;

/**
 * Game rules and state for Extermination, the bullet-hell game mode. Its pieces (enemies, bullets,
 * waves, items...) each have their own file in this folder.
 *
 * The player ship flies freely in 8 directions, slows down while focused, and holds fire for a
 * steady stream of shots. In the sandbox, enemies (the Space Invaders aliens) are placed by hand to
 * lay out a level. Each one has:
 * - a flight path: waypoints it flies through in order at its own speed, once or on a loop. Any
 *   point (the start too) can be a stop, where the enemy holds still for a set time before going on
 * - a spawn time: how many seconds into the level it shows up
 * - a count: how many enemies fly that path, one behind the other
 * There are two ways to spawn. An enemy that starts off-screen (placed at the edge) flies in from
 * the side; one that starts on screen appears out of nowhere, fading in before it moves.
 * Each group also has a bullet pattern (aimed, fan, ring, spiral or random), which starts out as the
 * alien type's own shot and can be changed. Enemy bullets that touch the ship's tiny hitbox count as
 * a hit. A shot destroys an enemy, and a reset starts the level over.
 *
 * Enemy groups are organised into waves. The first wave starts with the level; each later wave
 * starts once the wave before it is cleared (every enemy spawned and then shot or flown off) or
 * once it has started, and then waits a few seconds. A group's spawn time counts from the start
 * of its own wave, so waves can be timed without knowing how long the player takes.
 *
 * Levels are saved as text (see {@link #saveLevel()} and {@link #loadLevel(String)}) and kept in
 * {@link Stages#STAGES}, so a level designed in the sandbox can be copied and pasted into Stages.java.
 */
public final class Extermination {

    private double playerX = PLAYFIELD_WIDTH / 2;
    private double playerY = PLAYER_START_Y;
    private boolean focused = false;
    private double shotCooldown = 0;
    /** Which side fires next when full-power rockets take turns. */
    private int nextShotSide = 0;
    /** How many times the ship has fired so far (for its sound). */
    private int shotsFired = 0;
    /** How many of those shots were full-power rockets (they have their own sound). */
    private int rocketsFired = 0;
    /** How many bullets the enemies have fired so far (for their sound). */
    private int enemyBulletsFired = 0;
    /** Flak explosions playing: {x, y, seconds so far}. */
    private final List<double[]> flaks = new ArrayList<>();
    /** Enemy death animations playing: {x, y, seconds so far, size}. */
    private final List<double[]> deaths = new ArrayList<>();

    /** Player shots. Each one is {x, y, x speed, y speed, kind, power stage}: kind 0 is a bullet, 1 a full-power rocket; power stage is the POWER_LEVELS row it was fired at (picks its picture). */
    private final List<double[]> shots = new ArrayList<>();
    /** The enemies as they were designed: the level layout. */
    private final List<EnemyDesign> layout = new ArrayList<>();
    /** The enemies flying right now. */
    private final List<Enemy> enemies = new ArrayList<>();
    /** Seconds since the level (re)started. */
    private double levelTime = 0;
    /** The waves' settings, in order. There's always at least one. */
    private final List<Wave> waves = new ArrayList<>(List.of(new Wave()));
    /** The wave this run started from (0 unless playing from a later wave). */
    private int firstWave = 0;
    /** When each wave started and was cleared this run, in level time; -1 for not yet. */
    private final List<Double> waveStartTimes = new ArrayList<>();
    private final List<Double> waveClearTimes = new ArrayList<>();
    /** A wave that mustn't start yet even when its turn comes (the boss waiting for the asteroid to pass), or -1. */
    private int heldWave = -1;
    /** Each time the screen was cleared of tanks this run (all shot down or flown off), in level time. */
    private final List<Double> tanksGoneTimes = new ArrayList<>();
    private boolean tanksOnScreen;
    /** How many of each design's enemies have spawned so far this run. */
    private final Map<EnemyDesign, Integer> spawned = new HashMap<>();
    /** When each group was cleared this run (all spawned, none left flying). */
    private final Map<EnemyDesign, Double> groupClearTimes = new HashMap<>();
    // For groups whose next batch waits until the last one is gone: when that batch was gone, and when the batch being sent began
    private final Map<EnemyDesign, Double> batchGoneTimes = new HashMap<>();
    private final Map<EnemyDesign, Double> batchStartTimes = new HashMap<>();
    // When each batch of such a group began, so groups linked to it can send theirs alongside
    private final Map<EnemyDesign, List<Double>> batchHistory = new HashMap<>();
    /** When the first enemy of each group spawned this run. */
    private final Map<EnemyDesign, Double> groupSpawnTimes = new HashMap<>();
    private final List<EnemyBullet> enemyBullets = new ArrayList<>();
    private final List<Laser> lasers = new ArrayList<>();
    /** How many times the ship has been hit this run. */
    private int hits = 0;
    // The run: carried from one level to the next (see startNextLevel)
    private int lives = STARTING_LIVES;
    private int bombs = STARTING_BOMBS;
    private double power = 0;
    private long score = 0;
    private int extraLivesGiven = 0;
    private int continuesLeft = CONTINUES;
    /** Bullets (and beams) grazed this run. */
    private int grazes = 0;
    private boolean outOfLives = false;
    /** Set while a new level of the same run is loaded, so the run isn't reset. */
    private boolean keepRun = false;
    private final List<Item> items = new ArrayList<>();
    /** Seconds left of the beam bomb, and of the barrier bomb (hold, then grow); 0 when none is on. */
    private double beamTimeLeft = 0;
    private double barrierTime = -1;
    private double barrierRadius = 0;
    private final Random dropRandom = new Random();
    /** Seconds left before the ship can be hit again. */
    private double invincibleTimeLeft = 0;
    /** Seconds left of the stop after a hit, while the ship explodes (0 = playing). */
    private double deathFreezeLeft = 0;
    private final Random random = new Random();

    /** Advances the game by one tick (1/60 s). See {@link #update}. */
    public void tick(int dx, int dy, boolean focusHeld, boolean fireHeld) {
        tick(dx, dy, focusHeld, fireHeld, false);
    }

    /** Advances the game by one tick; bombPressed uses a bomb if there's one and none is going off. */
    public void tick(int dx, int dy, boolean focusHeld, boolean fireHeld, boolean bombPressed) {
        if (bombPressed) {
            useBomb(focusHeld);
        }
        update(TICK, dx, dy, focusHeld, fireHeld);
    }

    /**
     * Advances the game by the given time. dx and dy are -1, 0 or 1 from the arrow keys, focusHeld slows
     * the ship down, and fireHeld fires a stream of shots. The game calls it through tick().
     */
    public void update(double deltaSeconds, int dx, int dy, boolean focusHeld, boolean fireHeld) {
        if (deathFreezeLeft > 0) {
            // The ship was hit: everything stops while it explodes, then it comes back (invincible for a while)
            deathFreezeLeft = Math.max(0, deathFreezeLeft - deltaSeconds);
            flaks.removeIf(flak -> (flak[2] += deltaSeconds) >= FLAK_TIME);
            return;
        }
        levelTime += deltaSeconds;
        focused = focusHeld;
        movePlayer(deltaSeconds, dx, dy);

        shotCooldown = Math.max(0, shotCooldown - deltaSeconds);
        if (fireHeld && shotCooldown == 0) {
            fireShots();
        }
        for (double[] shot : shots) {
            shot[0] += shot[2] * deltaSeconds;
            shot[1] += shot[3] * deltaSeconds;
        }
        shots.removeIf(shot -> shot[1] + SHOT_HEIGHT / 2 < 0 || shot[0] < -SHOT_WIDTH || shot[0] > PLAYFIELD_WIDTH + SHOT_WIDTH);

        updateWaves();
        spawnDueEnemies();
        for (Enemy enemy : enemies) {
            enemy.fly(deltaSeconds);
            for (int layer : enemy.layersReadyToFire(deltaSeconds)) {
                fire(enemy, layer);
            }
            if (enemy.takeAttackEnded()) {
                clearEnemyBullets();
            }
        }
        enemies.removeIf(Enemy::hasLeftScreen);
        shots.removeIf(this::hitEnemy);
        flaks.removeIf(flak -> (flak[2] += deltaSeconds) >= FLAK_TIME);
        deaths.removeIf(death -> (death[2] += deltaSeconds) >= ENEMY_DEATH_TIME);
        boolean tanksNow = enemies.stream().anyMatch(enemy -> !enemy.getDesign().isBoss() && enemy.getDesign().getHealth() >= TANK_HEALTH);
        if (tanksOnScreen && !tanksNow) {
            tanksGoneTimes.add(levelTime);
        }
        tanksOnScreen = tanksNow;
        updateBombs(deltaSeconds);
        moveEnemyBullets(deltaSeconds);
        moveItems(deltaSeconds);
    }

    // ---- The run: power, score, lives, items and bombs

    /**
     * A rocket killed a small enemy or a tank: a flak explosion where it was. In that instant it destroys every
     * small enemy and tank inside FLAK_RADIUS (they play their normal death, no new explosion) and every enemy bullet.
     */
    private void flakExplosion(double x, double y) {
        deaths.remove(deaths.size() - 1); // the explosion shows instead of the killed enemy's own death animation
        flaks.add(new double[]{x, y, 0});
        for (Enemy enemy : new ArrayList<>(enemies)) {
            if (enemy.getDesign().isBoss() || enemy.isAppearing()
                    || Math.hypot(enemy.getX() - x, enemy.getY() - y) > FLAK_RADIUS) {
                continue;
            }
            enemies.remove(enemy);
            enemyDestroyed(enemy);
        }
        enemyBullets.removeIf(b -> Math.hypot(b.getX() - x, b.getY() - y) < FLAK_RADIUS + b.getRadius());
    }

    /** The row of POWER_LEVELS the ship's power has reached. */
    public int getPowerLevel() {
        int level = 0;
        for (int i = 0; i < POWER_LEVELS.length; i++) {
            if (power >= POWER_LEVELS[i][0]) level = i;
        }
        return level;
    }

    /** How many times the ship has fired so far; it goes up by one for each shot (all its bullets together). */
    public int getShotsFired() {
        return shotsFired;
    }

    /** How many of the ship's shots so far were full-power rockets. */
    public int getRocketsFired() {
        return rocketsFired;
    }

    /** How many bullets the enemies have fired so far (pieces from a bullet splitting don't count). */
    public int getEnemyBulletsFired() {
        return enemyBulletsFired;
    }

    /** Fires one shot as the power level says: one or more bullets, side by side and/or fanned out. */
    private void fireShots() {
        double[] level = POWER_LEVELS[getPowerLevel()];
        int count = Math.max(1, (int) level[2]);
        boolean fullPower = power >= MAX_POWER;
        // Full-power rockets can take turns: one side per shot, twice as often, so the damage stays the same
        boolean takeTurns = fullPower && MAX_POWER_ALTERNATES && count > 1;
        for (int i = 0; i < count; i++) {
            if (takeTurns && i != nextShotSide % count) {
                continue;
            }
            double t = count == 1 ? 0 : i / (count - 1.0) - 0.5; // -0.5 .. 0.5 across the bullets
            double x = playerX + t * level[3] * (count - 1);
            double angle = Math.toRadians(-90 + t * level[4]);
            shots.add(new double[]{x, playerY - PLAYER_HEIGHT / 2, Math.cos(angle) * SHOT_SPEED, Math.sin(angle) * SHOT_SPEED,
                    fullPower ? 1 : 0, getPowerLevel()});
        }
        nextShotSide = (nextShotSide + 1) % count;
        shotsFired++;
        if (fullPower) {
            rocketsFired++;
        }
        shotCooldown = (takeTurns ? level[1] / count : level[1]) * (fullPower ? ROCKET_DAMAGE : 1);
    }

    private void addScore(long points) {
        score += points;
        while (extraLivesGiven < EXTRA_LIFE_SCORES.length && score >= EXTRA_LIFE_SCORES[extraLivesGiven]) {
            extraLivesGiven++;
            lives = Math.min(MAX_LIVES, lives + 1);
            outOfLives = false;
        }
    }

    /** The ship was hit: a life and some power are lost, and it gets a moment where it can't be hit. */
    private void loseLife() {
        hits++;
        lives = Math.max(0, lives - 1);
        if (lives == 0) {
            outOfLives = true;
        }
        power = Math.max(0, power - DEATH_POWER_LOSS);
        invincibleTimeLeft = DEATH_INVINCIBLE_TIME; // counts down only once the stop below is over
        deathFreezeLeft = DEATH_FREEZE_TIME;
        flaks.add(new double[]{playerX, playerY, 0}); // the ship explodes (the flak explosion's picture for now)
        if (DEATH_CLEARS_BULLETS) {
            clearEnemyBullets();
        }
        if (DEATH_RESPAWNS_AT_START) {
            playerX = PLAYFIELD_WIDTH / 2;
            playerY = PLAYER_START_Y;
        }
    }

    /** A non-boss enemy was shot down (or caught in the beam): score and its drops. */
    private void enemyDestroyed(Enemy enemy) {
        double x = enemy.getX();
        double y = enemy.getY();
        deaths.add(new double[]{x, y, 0, enemy.getDesign().getScale()});
        if (enemy.getDesign().getHealth() >= TANK_HEALTH) {
            addScore(TANK_KILL_SCORE);
            dropBurst(x, y, ItemType.BIG_POWER, TANK_BIG_POWER_ITEMS, false);
            dropBurst(x, y, ItemType.SMALL_POWER, TANK_POWER_ITEMS, false);
            dropBurst(x, y, ItemType.POINT, TANK_POINT_ITEMS, false);
            return;
        }
        addScore(SMALL_KILL_SCORE);
        double roll = dropRandom.nextDouble();
        if (roll < BIG_POWER_CHANCE) {
            dropBurst(x, y, ItemType.BIG_POWER, 1, false);
        } else if (roll < BIG_POWER_CHANCE + SMALL_POWER_CHANCE) {
            dropBurst(x, y, ItemType.SMALL_POWER, 1, false);
        } else if (roll < BIG_POWER_CHANCE + SMALL_POWER_CHANCE + POINT_CHANCE) {
            dropBurst(x, y, ItemType.POINT, 1, false);
        }
    }

    /** A boss attack was beaten: its score, and a burst of items. */
    private void bossAttackBeaten(Enemy boss) {
        addScore(BOSS_ATTACK_SCORE);
        dropBurst(boss.getX(), boss.getY(), ItemType.POINT, BOSS_ATTACK_POINT_ITEMS, BOSS_ITEMS_FLY_TO_YOU);
        dropBurst(boss.getX(), boss.getY(), ItemType.SMALL_POWER, BOSS_ATTACK_POWER_ITEMS, BOSS_ITEMS_FLY_TO_YOU);
    }

    /** Drops items around a spot; a single one drops right there. At full power, power items drop as point items. */
    private void dropBurst(double x, double y, ItemType type, int count, boolean flyToShip) {
        if (power >= MAX_POWER && (type == ItemType.SMALL_POWER || type == ItemType.BIG_POWER)) {
            type = ItemType.POINT;
        }
        for (int i = 0; i < count; i++) {
            double ix = x, iy = y;
            if (count > 1 || type == ItemType.BIG_POWER && flyToShip) {
                ix += (dropRandom.nextDouble() * 2 - 1) * BURST_SPREAD;
                iy += (dropRandom.nextDouble() * 2 - 1) * BURST_SPREAD;
            }
            Item item = new Item(type, Math.max(5, Math.min(PLAYFIELD_WIDTH - 5, ix)), Math.max(5, iy));
            item.vy = -ITEM_POP_SPEED * (count > 1 ? 0.6 + dropRandom.nextDouble() * 0.8 : 1);
            item.homing = flyToShip;
            item.fullValue = flyToShip; // sent to the ship: worth as much as if caught at the top
            items.add(item);
        }
    }

    /** Drops a bomb from the top of the screen (a wave set to give one was cleared). */
    private void dropBombFromTop() {
        Item bomb = new Item(ItemType.BOMB, PLAYFIELD_WIDTH / 2, -ITEM_SIZE);
        bomb.vy = ITEM_FALL_SPEED;
        items.add(bomb);
    }

    /** Moves the items: they hop up and fall, and fly to the ship only above the collect line or when a boss sends them. */
    private void moveItems(double deltaSeconds) {
        boolean collectAll = playerY < COLLECT_LINE;
        for (Item item : items) {
            double dx = playerX - item.x;
            double dy = playerY - item.y;
            double distance = Math.hypot(dx, dy);
            if (collectAll && !item.homing) {
                item.homing = true;
                item.fullValue = true; // collected at the top: score boxes are worth the most
            }
            if (item.homing) {
                double step = Math.min(distance, ITEM_HOMING_SPEED * deltaSeconds);
                if (distance > 0) {
                    item.x += dx / distance * step;
                    item.y += dy / distance * step;
                }
            } else {
                item.vy = Math.min(ITEM_FALL_SPEED, item.vy + ITEM_GRAVITY * deltaSeconds);
                item.y += item.vy * deltaSeconds;
            }
        }
        items.removeIf(item -> {
            if (Math.hypot(playerX - item.x, playerY - item.y) < GRAZE_RADIUS + ITEM_SIZE / 2) {
                collect(item);
                return true;
            }
            return !item.homing && item.y > PLAYFIELD_HEIGHT + ITEM_SIZE * 2;
        });
    }

    private void collect(Item item) {
        switch (item.type) {
            case SMALL_POWER, BIG_POWER -> {
                boolean big = item.type == ItemType.BIG_POWER;
                if (power >= MAX_POWER) {
                    addScore(FULL_POWER_ITEM_SCORE * (big ? 4 : 1));
                } else {
                    power = Math.min(MAX_POWER, power + (big ? BIG_POWER_VALUE : SMALL_POWER_VALUE));
                    addScore(POWER_ITEM_SCORE);
                }
            }
            case POINT -> {
                // Worth the most at the top of the screen, less the lower it's caught
                double height = item.fullValue ? 1
                        : Math.max(0, Math.min(1, (PLAYFIELD_HEIGHT - item.y) / (PLAYFIELD_HEIGHT - COLLECT_LINE)));
                addScore(Math.round(POINT_VALUE_MIN + (POINT_VALUE_MAX - POINT_VALUE_MIN) * height));
            }
            case BOMB -> bombs = Math.min(MAX_BOMBS, bombs + 1);
        }
    }

    /**
     * Uses a bomb if there's one left and none is going off. Not focused: a wide beam straight up
     * that destroys every enemy in it and hurts bosses. Focused: a barrier around the ship that
     * then grows over the whole screen, wiping out every bullet (enemies are left alone).
     */
    private void useBomb(boolean focusedNow) {
        if (bombs <= 0 || isBombGoingOff()) {
            return;
        }
        bombs--;
        if (focusedNow) {
            barrierTime = 0;
            barrierRadius = BARRIER_RADIUS;
            invincibleTimeLeft = Math.max(invincibleTimeLeft, BARRIER_HOLD_TIME + BARRIER_EXPAND_TIME + BOMB_INVINCIBLE_EXTRA);
        } else {
            beamTimeLeft = BEAM_TIME;
            invincibleTimeLeft = Math.max(invincibleTimeLeft, BEAM_TIME + BOMB_INVINCIBLE_EXTRA);
        }
    }

    private void updateBombs(double deltaSeconds) {
        if (beamTimeLeft > 0) {
            beamTimeLeft = Math.max(0, beamTimeLeft - deltaSeconds);
            for (Enemy enemy : new ArrayList<>(enemies)) {
                double scale = enemy.getDesign().getScale();
                boolean inBeam = !enemy.isAppearing() && enemy.getY() < playerY
                        && enemy.getY() > -Alien.HEIGHT * scale / 2
                        && Math.abs(enemy.getX() - playerX) < beamHalfWidth(enemy.getY()) + Alien.WIDTH * scale / 2;
                if (!inBeam) continue;
                if (enemy.getDesign().isBoss()) {
                    enemy.beamDamageOwed += BEAM_BOSS_DAMAGE * deltaSeconds;
                    int whole = (int) enemy.beamDamageOwed;
                    if (whole > 0) {
                        enemy.beamDamageOwed -= whole;
                        boolean destroyed = enemy.takeHit(whole);
                        afterBossHit(enemy, destroyed);
                    }
                } else {
                    enemies.remove(enemy);
                    enemyDestroyed(enemy);
                }
            }
            if (BEAM_CLEARS_BULLETS) {
                enemyBullets.removeIf(b -> b.getY() < playerY + 10 && Math.abs(b.getX() - playerX) < beamHalfWidth(b.getY()) + b.getRadius());
            }
        }
        if (barrierTime >= 0) {
            barrierTime += deltaSeconds;
            if (barrierTime <= BARRIER_HOLD_TIME) {
                barrierRadius = BARRIER_RADIUS;
            } else {
                double grow = Math.min(1, (barrierTime - BARRIER_HOLD_TIME) / BARRIER_EXPAND_TIME);
                double screen = Math.hypot(PLAYFIELD_WIDTH, PLAYFIELD_HEIGHT);
                barrierRadius = BARRIER_RADIUS + (screen - BARRIER_RADIUS) * grow;
            }
            double r = barrierRadius;
            enemyBullets.removeIf(b -> Math.hypot(b.getX() - playerX, b.getY() - playerY) < r + b.getRadius());
            if (barrierTime >= BARRIER_HOLD_TIME + BARRIER_EXPAND_TIME) {
                clearEnemyBullets(); // it has covered the whole screen: lasers go too
                barrierTime = -1;
                barrierRadius = 0;
            }
        }
    }

    /** After a boss takes damage: its beaten attack's items, the bullets cleared, and removed if destroyed. */
    private void afterBossHit(Enemy boss, boolean destroyed) {
        if (boss.takeAttackBeaten()) {
            bossAttackBeaten(boss);
        }
        if (destroyed) {
            enemies.remove(boss);
        }
        if (boss.takeAttackEnded()) {
            clearEnemyBullets();
        }
    }

    /**
     * Half the beam's width at a height on the screen: thin at the ship, flaring out like a bell over
     * BEAM_FLARE px, then BEAM_WIDTH wide all the way up. 0 below the ship.
     */
    public double beamHalfWidth(double y) {
        double above = playerY - y;
        if (above < 0) {
            return 0;
        }
        double t = Math.min(1, above / BEAM_FLARE);
        double bell = 1 - (1 - t) * (1 - t); // eases out: widens fast, then levels off
        return (12 + (BEAM_WIDTH / 2 - 12) * bell);
    }

    /** True while a bomb (the beam or the barrier) is going off. */
    public boolean isBombGoingOff() {
        return beamTimeLeft > 0 || barrierTime >= 0;
    }

    /** Seconds left of the beam bomb, or 0. */
    public double getBeamTimeLeft() {
        return beamTimeLeft;
    }

    /** Seconds since the barrier bomb went off, or -1 when there's none. */
    public double getBarrierTime() {
        return barrierTime;
    }

    /** The barrier bomb's radius right now, or 0 when there's none. */
    public double getBarrierRadius() {
        return barrierTime >= 0 ? barrierRadius : 0;
    }

    public List<Item> getItems() {
        return items;
    }

    public int getLives() {
        return lives;
    }

    public int getBombs() {
        return bombs;
    }

    public double getPower() {
        return power;
    }

    /** Sets the power meter (0 to MAX_POWER). For testing in the sandbox. */
    public void setPower(double value) {
        power = Math.max(0, Math.min(MAX_POWER, value));
    }

    public long getScore() {
        return score;
    }

    public int getContinuesLeft() {
        return continuesLeft;
    }

    /**
     * Uses a continue after the last life is lost: the ship comes back with CONTINUE_LIVES lives and
     * CONTINUE_BOMBS bombs, and the score is kept. False when there are none left.
     */
    public boolean useContinue() {
        if (continuesLeft <= 0) {
            return false;
        }
        continuesLeft--;
        lives = CONTINUE_LIVES;
        bombs = CONTINUE_BOMBS;
        outOfLives = false;
        invincibleTimeLeft = DEATH_INVINCIBLE_TIME;
        clearEnemyBullets();
        return true;
    }

    /** Bullets grazed this run. */
    public int getGrazes() {
        return grazes;
    }

    /** The levels a run plays, in order: the first RUN_LEVELS STAGES, skipping empty ones. */
    public static List<String> runLevels() {
        if (DEMO_LEVEL) {
            return List.of(demoLevel(STAGES[0]));
        }
        List<String> levels = new ArrayList<>();
        for (int i = 0; i < Math.min(RUN_LEVELS, STAGES.length); i++) {
            if (!STAGES[i].isBlank()) {
                levels.add(STAGES[i]);
            }
        }
        return levels;
    }

    /**
     * A short version of a stage for showing the game: only its waves listed in DEMO_WAVES, renumbered 1, 2, 3...
     * When the kept waves end with the boss, the asteroid still flies past before it, like in the full stage.
     * Tanks come only once in the demo (they don't come back after they're killed).
     */
    public static String demoLevel(String stage) {
        StringBuilder demo = new StringBuilder();
        int wave = 0;
        boolean keep = false;
        for (String line : stage.split("\n")) {
            String[] words = line.trim().split("\\s+");
            if (words[0].equalsIgnoreCase("WAVE") && words.length > 1) {
                int number = Integer.parseInt(words[1]);
                keep = java.util.Arrays.stream(DEMO_WAVES).anyMatch(w -> w == number);
                if (keep) {
                    wave++;
                    line = line.replaceFirst("WAVE\\s+\\d+", "WAVE " + wave);
                }
            }
            java.util.regex.Matcher health = java.util.regex.Pattern.compile("\\shp=(\\d+)").matcher(line);
            if (keep && health.find() && Integer.parseInt(health.group(1)) >= TANK_HEALTH) {
                line = line.replaceFirst("\\srepeats=\\d+", " repeats=0");
            }
            if (keep) {
                demo.append(line).append('\n');
            }
        }
        return demo.toString();
    }

    /** Whether this is the DEMO LEVEL run (see demoLevel). If its waves have no tanks, the asteroid comes in during the first wave. */
    private boolean demo;

    /** Marks this as the DEMO LEVEL run or not. */
    public void setDemo(boolean demo) {
        this.demo = demo;
    }

    public boolean isDemo() {
        return demo;
    }

    /** True once the last life is lost. (In the sandbox the game just keeps going.) */
    public boolean isOutOfLives() {
        return outOfLives;
    }

    /** Starts a new run: lives, bombs, power and score back to how a run begins. */
    public void resetRun() {
        lives = STARTING_LIVES;
        bombs = STARTING_BOMBS;
        power = 0;
        score = 0;
        extraLivesGiven = 0;
        continuesLeft = CONTINUES;
        grazes = 0;
        outOfLives = false;
        items.clear();
        beamTimeLeft = 0;
        barrierTime = -1;
        barrierRadius = 0;
    }

    /** Loads the next level of a run, keeping the lives, bombs, power and score. */
    public void startNextLevel(String text) {
        keepRun = true;
        try {
            loadLevel(text);
        } finally {
            keepRun = false;
        }
        playerX = PLAYFIELD_WIDTH / 2;
        playerY = PLAYER_START_Y;
    }




    /** Fires one shot of one of the enemy's patterns (its phase at that index) from where it is. */
    private void fire(Enemy enemy, int layer) {
        ShotPhase design = enemy.getDesign().getPhases().get(layer);
        int count = design.getBulletCount();
        double speed = design.getBulletSpeed();
        double spread = Math.toRadians(design.getSpread());
        // Bullets come from the enemy, or from the pattern's own spot on the screen
        double fromX = design.hasFromSpot() ? design.getFromX() : enemy.getX();
        double fromY = design.hasFromSpot() ? design.getFromY() : enemy.getY();
        double aim = aimAngle(enemy, design, layer, fromX, fromY);
        switch (design.getPattern()) {
            case AIMED -> {
                // A line of bullets: same direction, each a little faster than the one before
                for (int i = 0; i < count; i++) {
                    addEnemyBullet(fromX, fromY, design, aim, speed * (1 + 0.15 * i));
                }
            }
            case FAN -> {
                for (int i = 0; i < count; i++) {
                    double offset = count == 1 ? 0 : -spread / 2 + spread * i / (count - 1);
                    addEnemyBullet(fromX, fromY, design, aim + offset, speed);
                }
            }
            case RING, SPIRAL -> {
                // Starts at the aim (straight down unless changed); a spiral's start turns a bit more after every shot
                double start = aim + Math.toRadians(enemy.getSpinAngle(layer));
                for (int i = 0; i < count; i++) {
                    addEnemyBullet(fromX, fromY, design, start + 2 * Math.PI * i / count, speed);
                }
                if (design.getPattern() == Pattern.SPIRAL) {
                    enemy.addSpin(layer, design.getSpin());
                }
            }
            case RANDOM -> {
                for (int i = 0; i < count; i++) {
                    double offset = (random.nextDouble() - 0.5) * spread;
                    addEnemyBullet(fromX, fromY, design, aim + offset, speed * (0.7 + random.nextDouble() * 0.6));
                }
            }
            case LASER -> {
                // The beams keep following the sweep, so they drag across the screen as they last
                double sweepNow = Math.toRadians(design.sweepAngle(enemy.getPhaseTime()));
                boolean allAround = spread >= 2 * Math.PI - 1e-9;
                for (int i = 0; i < count; i++) {
                    double offset = count == 1 ? 0
                            : allAround ? 2 * Math.PI * i / count
                            : -spread / 2 + spread * i / (count - 1);
                    lasers.add(new Laser(enemy, aim - sweepNow + offset, design, enemy.getPhaseTime()));
                }
            }
            case WALL -> {
                // A line across the direction it flies, centred on the enemy
                double width = design.getWallWidth();
                double acrossX = -Math.sin(aim);
                double acrossY = Math.cos(aim);
                for (int i = 0; i < count; i++) {
                    double along = count == 1 ? 0 : -width / 2 + width * i / (count - 1);
                    addEnemyBullet(fromX + acrossX * along, fromY + acrossY * along, aim, speed, design);
                    if (design.getWave() > 0 && !enemyBullets.isEmpty()) {
                        // A wavy wall bends like a snake: each bullet a little further along the wave
                        enemyBullets.get(enemyBullets.size() - 1).wavePhase = 2 * Math.PI * i / count;
                    }
                }
            }
            case NONE -> { }
        }
    }

    private void addEnemyBullet(double x, double y, ShotPhase phase, double angle, double speed) {
        addEnemyBullet(x, y, angle, speed, phase);
    }

    private void addEnemyBullet(double x, double y, double angle, double speed, ShotPhase phase) {
        if (enemyBullets.size() >= MAX_ENEMY_BULLETS) {
            return;
        }
        enemyBullets.add(new EnemyBullet(x, y, speed, angle, phase));
        enemyBulletsFired++;
    }

    /** The direction the enemy shoots in right now, in radians: its phase's aim, turned by the sweep. */
    private double aimAngle(Enemy enemy, ShotPhase phase, int layer, double fromX, double fromY) {
        double base = switch (phase.getAim()) {
            case PLAYER -> Math.atan2(playerY - fromY, playerX - fromX);
            case ONCE -> enemy.lockAim(layer, Math.atan2(playerY - fromY, playerX - fromX));
            case FIXED -> Math.toRadians(phase.getDirection());
        };
        return base + Math.toRadians(phase.sweepAngle(enemy.getPhaseTime()));
    }

    /** Moves the enemy bullets, drops the ones that left the screen, and checks them against the hitbox. */
    private void moveEnemyBullets(double deltaSeconds) {
        invincibleTimeLeft = Math.max(0, invincibleTimeLeft - deltaSeconds);
        List<EnemyBullet> splits = new ArrayList<>();
        for (EnemyBullet bullet : enemyBullets) {
            bullet.move(deltaSeconds, playerX, playerY, splits);
        }
        for (EnemyBullet piece : splits) {
            if (enemyBullets.size() < MAX_ENEMY_BULLETS) {
                enemyBullets.add(piece);
            }
        }
        for (Laser laser : lasers) {
            laser.update(deltaSeconds);
        }
        lasers.removeIf(Laser::isOver);
        // A bullet that curves can come back, so it gets a margin before it counts as gone
        double margin = BULLET_RADIUS + 40;
        for (EnemyBullet b : enemyBullets) {
            if (b.getX() >= -margin && b.getX() <= PLAYFIELD_WIDTH + margin && b.getY() >= -margin && b.getY() <= PLAYFIELD_HEIGHT + margin) {
                b.entered = true;
            }
        }
        // One fired from off the screen (like the end of a wall fired from an edge) gets a few seconds to fly in
        enemyBullets.removeIf(b -> (b.entered || b.getAge() > OFFSCREEN_GRACE)
                && (b.getX() < -margin || b.getX() > PLAYFIELD_WIDTH + margin
                || b.getY() < -margin || b.getY() > PLAYFIELD_HEIGHT + margin) || b.getAge() > MAX_BULLET_AGE);
        if (invincibleTimeLeft > 0) {
            return;
        }
        // Grazing: the first time a bullet comes inside the graze zone it scores (each one once)
        for (EnemyBullet bullet : enemyBullets) {
            if (!bullet.grazed && Math.hypot(bullet.getX() - playerX, bullet.getY() - playerY) < bullet.getRadius() + GRAZE_RADIUS) {
                bullet.grazed = true;
                grazes++;
                addScore(GRAZE_SCORE);
            }
        }
        for (Laser laser : lasers) {
            if (!laser.grazed && laser.touches(playerX, playerY, GRAZE_RADIUS)) {
                laser.grazed = true;
                grazes++;
                addScore(LASER_GRAZE_SCORE);
            }
        }
        for (EnemyBullet bullet : enemyBullets) {
            // Only the tiny hitbox counts, so bullets can graze the ship drawing
            if (Math.hypot(bullet.getX() - playerX, bullet.getY() - playerY) < bullet.getRadius() + HITBOX_RADIUS) {
                enemyBullets.remove(bullet);
                loseLife();
                return;
            }
        }
        for (Laser laser : lasers) {
            if (laser.touches(playerX, playerY, HITBOX_RADIUS)) {
                loseLife();
                return;
            }
        }
        if (ENEMIES_KILL_ON_TOUCH) {
            // Flying into an enemy's body is a hit too (not while it's still fading in)
            for (Enemy enemy : enemies) {
                double scale = enemy.getDesign().getScale();
                if (!enemy.isAppearing()
                        && Math.abs(enemy.getX() - playerX) < Alien.WIDTH * scale * ENEMY_TOUCH_SIZE / 2 + HITBOX_RADIUS
                        && Math.abs(enemy.getY() - playerY) < Alien.HEIGHT * scale * ENEMY_TOUCH_SIZE / 2 + HITBOX_RADIUS) {
                    loseLife();
                    return;
                }
            }
        }
    }

    /**
     * Marks waves that have been cleared, and starts the next wave once its rule allows: the first
     * wave of the run after its wait, and every other wave after the previous one is cleared (or
     * has started) plus its wait. Waves start in order.
     */
    private void updateWaves() {
        while (waveStartTimes.size() < waves.size()) {
            waveStartTimes.add(-1.0);
            waveClearTimes.add(-1.0);
        }
        for (int k = firstWave; k < waves.size(); k++) {
            if (isWaveStarted(k) && waveClearTimes.get(k) < 0 && isWaveDone(k)) {
                waveClearTimes.set(k, levelTime);
                if (waves.get(k).isDropsBomb()) {
                    dropBombFromTop();
                }
            }
        }
        for (int k = firstWave; k < waves.size(); k++) {
            if (isWaveStarted(k)) {
                continue;
            }
            if (k == heldWave) {
                break; // held back for now; it starts as soon as it's let go
            }
            Wave wave = waves.get(k);
            double readyAt;
            if (k == firstWave) {
                readyAt = k == 0 ? wave.getWait() : 0; // playing from a later wave starts it right away
            } else if (wave.isAfterCleared()) {
                readyAt = waveClearTimes.get(k - 1) < 0 ? -1 : waveClearTimes.get(k - 1) + wave.getWait();
            } else {
                readyAt = waveStartTimes.get(k - 1) < 0 ? -1 : waveStartTimes.get(k - 1) + wave.getWait();
            }
            if (readyAt >= 0 && levelTime >= readyAt) {
                waveStartTimes.set(k, levelTime);
            } else {
                break; // later waves wait for this one
            }
        }
    }

    /** True when every enemy of the wave has spawned and none of them is still flying. */
    private boolean isWaveDone(int wave) {
        for (EnemyDesign design : layout) {
            if (design.getWave() == wave && spawned.getOrDefault(design, 0) < totalToSend(design)) {
                return false;
            }
        }
        for (Enemy enemy : enemies) {
            if (enemy.getDesign().getWave() == wave) {
                return false;
            }
        }
        return true;
    }

    /**
     * Spawns every enemy whose time has come. A group's spawn time counts from the start of its wave,
     * or, for a group that follows another, from the moment that group was cleared.
     */
    private void spawnDueEnemies() {
        for (EnemyDesign design : layout) {
            int wave = design.getWave();
            if (!isWaveStarted(wave) || groupClearTimes.containsKey(design)) {
                continue;
            }
            if (spawned.getOrDefault(design, 0) >= totalToSend(design)
                    && enemies.stream().noneMatch(enemy -> enemy.getDesign() == design)) {
                groupClearTimes.put(design, levelTime);
            }
        }
        for (EnemyDesign design : layout) {
            int wave = design.getWave();
            if (!isWaveStarted(wave)) {
                continue;
            }
            double startTime = waveStartTimes.get(wave);
            EnemyDesign leader = design.getFollows();
            if (leader != null) {
                // It counts from when the group it waits for is cleared, or (if set) when it first spawns
                Map<EnemyDesign, Double> times = design.isFollowsSpawn() ? groupSpawnTimes : groupClearTimes;
                if (!times.containsKey(leader)) {
                    continue; // still waiting for the group it follows
                }
                startTime = times.get(leader);
            }
            double timeInWave = levelTime - startTime;
            int count = spawned.getOrDefault(design, 0);
            int total = totalToSend(design);
            boolean timed = !design.isRepeatAfterGone() && design.getUntil() == null;
            while (count < total) {
                if (timed) {
                    // Every batch on the wave's timer
                    if (timeInWave < design.spawnTimeOf(count)) {
                        break;
                    }
                } else {
                    int perBatch = design.getCount();
                    int first = count / perBatch * perBatch; // the first enemy of this batch
                    if (count > 0 && !batchStartTimes.containsKey(design)) {
                        // Switched to this while the run was going: carry on from where its timer had the last batch
                        int lastFirst = (count - 1) / perBatch * perBatch;
                        batchStartTimes.put(design, startTime + design.spawnTimeOf(lastFirst));
                    }
                    if (count == first) {
                        if (count == 0) {
                            if (timeInWave < design.spawnTimeOf(0)) {
                                break;
                            }
                            batchStartTimes.put(design, startTime + design.spawnTimeOf(0));
                            batchHistory.computeIfAbsent(design, d -> new ArrayList<>()).add(startTime + design.spawnTimeOf(0));
                        } else {
                            double sinceLast = levelTime - batchStartTimes.get(design);
                            EnemyDesign pairedWith = linkedLeader(design);
                            if (pairedWith != null) {
                                // Linked to the group it follows: each batch comes when that group's batch does
                                List<Double> leaderBatches = batchHistory.getOrDefault(pairedWith, List.of());
                                int batch = count / perBatch;
                                if (leaderBatches.size() <= batch || levelTime < leaderBatches.get(batch) + design.spawnTimeOf(0)) {
                                    break;
                                }
                            } else if (design.isRepeatAfterGone()) {
                                // The next batch waits until the last one (and any group linked to it) is shot down or has flown off, then the gap
                                List<EnemyDesign> linked = linkedGroups(design);
                                if (enemies.stream().anyMatch(enemy -> linked.contains(enemy.getDesign()))) {
                                    batchGoneTimes.remove(design);
                                    break;
                                }
                                batchGoneTimes.putIfAbsent(design, levelTime);
                                if (levelTime < batchGoneTimes.get(design) + design.getRepeatGap()) {
                                    break;
                                }
                            } else if (sinceLast < design.spawnTimeOf(first) - design.spawnTimeOf(first - perBatch)) {
                                break; // on the timer, a gap after the batch before
                            }
                            batchGoneTimes.remove(design);
                            batchStartTimes.put(design, levelTime);
                            batchHistory.computeIfAbsent(design, d -> new ArrayList<>()).add(levelTime);
                        }
                    } else if (levelTime < batchStartTimes.get(design) + design.spawnTimeOf(count) - design.spawnTimeOf(first)) {
                        break; // the rest of a line follow on
                    }
                }
                groupSpawnTimes.putIfAbsent(design, levelTime);
                enemies.add(new Enemy(design, count % design.getCount())); // its place within its batch
                count++;
            }
            spawned.put(design, count);
        }
    }

    /**
     * The group this one is linked to: both send their next batch only when both are gone. That's
     * a group set to "when gone" that follows another "when gone" group from when it spawns.
     */
    private static EnemyDesign linkedLeader(EnemyDesign design) {
        EnemyDesign leader = design.getFollows();
        if (leader != null && design.isFollowsSpawn() && design.isRepeatAfterGone() && leader.isRepeatAfterGone()) {
            return leader;
        }
        return null;
    }

    /** The first group of a chain of linked groups (see {@link #linkedLeader}). */
    private static EnemyDesign linkedRoot(EnemyDesign design) {
        for (int i = 0; i < 100 && linkedLeader(design) != null; i++) {
            design = linkedLeader(design);
        }
        return design;
    }

    /** The group and every group linked to it, directly or through others. */
    private List<EnemyDesign> linkedGroups(EnemyDesign root) {
        List<EnemyDesign> groups = new ArrayList<>(List.of(root));
        for (int i = 0; i < groups.size(); i++) {
            for (EnemyDesign d : layout) {
                if (linkedLeader(d) == groups.get(i) && !groups.contains(d)) {
                    groups.add(d);
                }
            }
        }
        return groups;
    }

    /**
     * How many enemies the group sends this run. One that keeps coming until another group is gone
     * sends batch after batch until then, and finishes the batch it's on.
     */
    private int totalToSend(EnemyDesign design) {
        EnemyDesign until = design.getUntil();
        if (until == null) {
            return design.getTotalCount();
        }
        for (EnemyDesign group : linkedGroups(linkedRoot(until))) {
            if (!groupClearTimes.containsKey(group)) {
                return Integer.MAX_VALUE; // that group, or one linked to it, is still going
            }
        }
        int sent = spawned.getOrDefault(design, 0);
        int perBatch = design.getCount();
        return (sent + perBatch - 1) / perBatch * perBatch;
    }

    public boolean isWaveStarted(int wave) {
        return wave < waveStartTimes.size() && waveStartTimes.get(wave) >= 0;
    }

    public boolean isWaveCleared(int wave) {
        return wave < waveClearTimes.size() && waveClearTimes.get(wave) >= 0;
    }

    /** The level time when the wave started this run, or -1 if it hasn't. */
    public double getWaveStartTime(int wave) {
        return isWaveStarted(wave) ? waveStartTimes.get(wave) : -1;
    }

    /** The level time when the wave was cleared this run, or -1 if it hasn't been. */
    public double getWaveClearTime(int wave) {
        return isWaveCleared(wave) ? waveClearTimes.get(wave) : -1;
    }

    /** Each time the screen was cleared of tanks this run (all shot down or flown off), in level time, in order. */
    public List<Double> getTanksGoneTimes() {
        return tanksGoneTimes;
    }

    /** Keeps a wave from starting until this is set back to -1 (or to another wave). */
    public void setHeldWave(int wave) {
        heldWave = wave;
    }

    /** The latest wave that has started this run, or -1 before the first one starts. */
    public int getRunningWave() {
        int running = -1;
        for (int k = firstWave; k < waves.size(); k++) {
            if (isWaveStarted(k)) running = k;
        }
        return running;
    }

    /** Seconds since the given wave started, or 0 if it hasn't. */
    public double getTimeInWave(int wave) {
        return isWaveStarted(wave) ? levelTime - waveStartTimes.get(wave) : 0;
    }

    /** True once every wave of the run has been cleared. */
    public boolean isLevelClear() {
        for (int k = firstWave; k < waves.size(); k++) {
            if (!isWaveCleared(k)) return false;
        }
        return true;
    }

    public List<Wave> getWaves() {
        return waves;
    }

    /** Adds an empty wave at the end and returns its index. */
    public int addWave() {
        waves.add(new Wave());
        return waves.size() - 1;
    }

    private void movePlayer(double deltaSeconds, int dx, int dy) {
        double speed = focused ? FOCUS_SPEED : PLAYER_SPEED;
        if (beamTimeLeft > 0) {
            speed *= BEAM_SLOWDOWN; // firing the beam holds the ship back
        }
        // Diagonals move at the same speed as straight lines
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length > 0) {
            playerX += dx / length * speed * deltaSeconds;
            playerY += dy / length * speed * deltaSeconds;
        }
        playerX = Math.max(PLAYER_WIDTH / 2, Math.min(PLAYFIELD_WIDTH - PLAYER_WIDTH / 2, playerX));
        playerY = Math.max(PLAYER_HEIGHT / 2, Math.min(PLAYFIELD_HEIGHT - PLAYER_HEIGHT / 2, playerY));
    }

    /** Destroys the first enemy the shot touches. Returns true when it hit one, so the shot goes away. */
    /** Every enemy bullet and laser on screen vanishes, as when a boss attack ends. */
    public void clearEnemyBullets() {
        enemyBullets.clear();
        lasers.clear();
    }

    /** The boss flying now (the first one, if there are several), or null. */
    public Enemy getBoss() {
        for (Enemy enemy : enemies) {
            if (enemy.getDesign().isBoss()) {
                return enemy;
            }
        }
        return null;
    }

    private boolean hitEnemy(double[] shot) {
        for (Enemy enemy : enemies) {
            double scale = enemy.getDesign().getScale();
            if (!enemy.isAppearing()
                    && Math.abs(shot[0] - enemy.getX()) < (Alien.WIDTH * scale + SHOT_WIDTH) / 2
                    && Math.abs(shot[1] - enemy.getY()) < (Alien.HEIGHT * scale + SHOT_HEIGHT) / 2) {
                // A tank takes several hits; it flashes on each one and is destroyed when its health runs out
                boolean rocket = shot.length > 4 && shot[4] == 1;
                boolean destroyed = enemy.takeHit(rocket ? ROCKET_DAMAGE : 1);
                if (enemy.getDesign().isBoss()) {
                    afterBossHit(enemy, destroyed); // a beaten attack drops its items and clears the bullets
                } else if (destroyed) {
                    enemies.remove(enemy);
                    enemyDestroyed(enemy);
                    if (rocket) {
                        flakExplosion(enemy.getX(), enemy.getY());
                    }
                }
                return true;
            }
        }
        return false;
    }

    /**
     * Adds quick wave number index (see {@link QuickWaves#QUICK_WAVES}) to the given wave and returns its
     * groups. If the wave already has groups, it spawns 2 s after the last of them, so it doesn't land on top.
     */
    public List<EnemyDesign> addQuickWave(int index, int wave) {
        double later = 0;
        boolean waveHasGroups = false;
        for (EnemyDesign d : layout) {
            if (d.getWave() == wave) {
                waveHasGroups = true;
                later = Math.max(later, d.getSpawnTime() + 2);
            }
        }
        List<EnemyDesign> added = new ArrayList<>();
        for (String line : QuickWaves.QUICK_WAVES[index][1].split("\n")) {
            if (line.strip().toUpperCase().startsWith("PHASE")) {
                // The next pattern (or layer) of the group above
                ShotPhase phase = added.get(added.size() - 1).addPhase();
                LevelText.parsePhaseSettings(LevelText.readSettings(line.strip().substring("PHASE".length()).strip()), phase);
                continue;
            }
            EnemyDesign design = LevelText.parseEnemyLine(line);
            design.setWave(wave);
            if (waveHasGroups) {
                design.setSpawnTime(design.getSpawnTime() + later);
            }
            layout.add(design);
            added.add(design);
        }
        return added;
    }

    /**
     * Adds a copy of a group (path, shots, phases and all) right after it, spawning 2 s later, so
     * a second batch flies the same path. Returns the copy.
     */
    public EnemyDesign duplicateGroup(EnemyDesign design) {
        EnemyDesign copy = copyGroup(design, false);
        copy.setSpawnTime(design.getSpawnTime() + 2);
        return copy;
    }

    /**
     * Adds a copy of a group flipped left to right, right after it and spawning at the same time:
     * its path, fixed directions, sweeps, spins and curves all turn the other way. Returns the copy.
     */
    public EnemyDesign mirrorGroup(EnemyDesign design) {
        EnemyDesign copy = copyGroup(design, true);
        // The leaning shapes lean the other way
        if (copy.getFormation() == Formation.DIAGONAL_DOWN) {
            copy.setFormation(Formation.DIAGONAL_UP);
        } else if (copy.getFormation() == Formation.DIAGONAL_UP) {
            copy.setFormation(Formation.DIAGONAL_DOWN);
        }
        for (ShotPhase phase : copy.getPhases()) {
            phase.setDirection(180 - phase.getDirection());
            phase.setSweep(-phase.getSweep());
            phase.setSpin(-phase.getSpin());
            phase.setCurve(-phase.getCurve());
            for (double[] point : phase.getMovePath()) {
                point[0] = PLAYFIELD_WIDTH - point[0];
            }
            for (BulletStep step : phase.getSteps()) {
                step.setTurn(-step.getTurn());
                step.setCurve(-step.getCurve());
            }
        }
        return copy;
    }

    /** Copies a group through its level text (mirrored or not) and puts the copy right after it. */
    private EnemyDesign copyGroup(EnemyDesign design, boolean mirrored) {
        StringBuilder text = new StringBuilder();
        appendEnemyLine(text, design, mirrored);
        String[] lines = text.toString().split("\n");
        EnemyDesign copy = LevelText.parseEnemyLine(lines[0]);
        for (int i = 1; i < lines.length; i++) {
            ShotPhase phase = copy.addPhase();
            LevelText.parsePhaseSettings(LevelText.readSettings(lines[i].strip().substring("PHASE".length()).strip()), phase);
        }
        copy.setWave(design.getWave());
        if (design.getFollows() != null && copy.canFollow(design.getFollows())) {
            copy.setFollows(design.getFollows());
        }
        if (design.getUntil() != null && copy.canKeepComingUntil(design.getUntil())) {
            copy.setUntil(design.getUntil());
        }
        layout.add(layout.indexOf(design) + 1, copy);
        return copy;
    }

    /**
     * Adds an enemy to the level layout at (x, y). A spot within EDGE_SNAP of an edge is moved just
     * off that edge, so the enemy flies in from the side. It joins the given wave and spawns on
     * schedule once that wave has started.
     */
    public EnemyDesign placeEnemy(Alien.Type type, double x, double y, int wave) {
        EnemyDesign design = new EnemyDesign(type, snapX(x), snapY(y));
        design.setWave(wave);
        layout.add(design);
        return design;
    }

    /** Moves an x within EDGE_SNAP of the left or right edge to just off that edge. */
    static double snapX(double x) {
        if (x < EDGE_SNAP) return -Alien.WIDTH;
        if (x > PLAYFIELD_WIDTH - EDGE_SNAP) return PLAYFIELD_WIDTH + Alien.WIDTH;
        return x;
    }

    /** Moves a y within EDGE_SNAP of the top or bottom edge to just off that edge. */
    static double snapY(double y) {
        if (y < EDGE_SNAP) return -Alien.HEIGHT;
        if (y > PLAYFIELD_HEIGHT - EDGE_SNAP) return PLAYFIELD_HEIGHT + Alien.HEIGHT;
        return y;
    }

    /**
     * The placed enemy of the given wave whose start marker is nearest to (x, y), or null if none is
     * within PICK_RADIUS.
     */
    public EnemyDesign findEnemyNear(double x, double y, int wave) {
        EnemyDesign nearest = null;
        double best = PICK_RADIUS;
        for (EnemyDesign design : layout) {
            if (design.getWave() != wave) {
                continue;
            }
            double distance = Math.hypot(design.getMarkerX() - x, design.getMarkerY() - y);
            if (distance <= best) {
                best = distance;
                nearest = design;
            }
        }
        return nearest;
    }

    /**
     * Every placed enemy of the given wave whose start marker is within PICK_RADIUS of (x, y),
     * nearest first (groups at the same spot, like a duplicate, stay in level order).
     */
    public List<EnemyDesign> findEnemiesNear(double x, double y, int wave) {
        List<EnemyDesign> near = new ArrayList<>();
        for (EnemyDesign design : layout) {
            if (design.getWave() == wave
                    && Math.hypot(design.getMarkerX() - x, design.getMarkerY() - y) <= PICK_RADIUS) {
                near.add(design);
            }
        }
        near.sort(java.util.Comparator.comparingDouble(d -> Math.hypot(d.getMarkerX() - x, d.getMarkerY() - y)));
        return near;
    }

    /** Removes the wave's placed enemy nearest to (x, y). Returns the one removed, or null if none was close enough. */
    public EnemyDesign removeEnemyNear(double x, double y, int wave) {
        EnemyDesign removed = findEnemyNear(x, y, wave);
        if (removed != null) {
            removeEnemy(removed);
        }
        return removed;
    }

    /** Removes one placed enemy from the layout, along with any of its enemies flying right now. */
    public void removeEnemy(EnemyDesign design) {
        layout.remove(design);
        for (EnemyDesign other : layout) {
            if (other.getFollows() == design) {
                other.setFollows(null); // goes back to counting from the wave's start
            }
            if (other.getUntil() == design) {
                other.setUntil(null);
            }
        }
        spawned.remove(design);
        enemies.removeIf(enemy -> enemy.getDesign() == design);
    }

    /**
     * The level layout as text, one line per enemy group, in the format described at {@link Stages#STAGES}.
     * Paste it into STAGES to keep it.
     */
    public String saveLevel() {
        StringBuilder text = new StringBuilder();
        for (int k = 0; k < waves.size(); k++) {
            Wave wave = waves.get(k);
            text.append(String.format(Locale.ROOT, "WAVE %d after=%s wait=%.1f%s%n", k + 1,
                    wave.isAfterCleared() ? "cleared" : "started", wave.getWait(), wave.isDropsBomb() ? " bomb=yes" : ""));
            for (EnemyDesign d : layout) {
                if (d.getWave() == k) {
                    appendEnemyLine(text, d);
                }
            }
        }
        return text.toString();
    }

    /**
     * Adds a copied level's waves after this level's last wave that has enemies (an empty wave at
     * the end, like one just made with + New wave, is filled by the first pasted wave). Pasted
     * wave 1 becomes the next wave, and so on. Text with no WAVE line counts as one wave.
     * Throws IllegalArgumentException if the text can't be read; the level is left as it was.
     */
    public void addLevelAtEnd(String text) {
        int used = 0;
        for (EnemyDesign d : layout) {
            used = Math.max(used, d.getWave() + 1);
        }
        StringBuilder all = new StringBuilder();
        for (String line : saveLevel().split("\\R")) {
            String[] words = line.strip().split("\\s+");
            if (words[0].equalsIgnoreCase("WAVE") && words.length > 1 && Integer.parseInt(words[1]) > used) {
                break;
            }
            all.append(line).append('\n');
        }
        boolean inWave = false;
        for (String raw : text.split("\\R")) {
            String line = raw.strip();
            if (line.toUpperCase().startsWith("WAVE")) {
                String[] words = line.split("\\s+", 3);
                if (words.length < 2) {
                    throw new IllegalArgumentException("WAVE needs a number, like WAVE 2");
                }
                line = "WAVE " + (Integer.parseInt(words[1]) + used) + (words.length > 2 ? " " + words[2] : "");
                inWave = true;
            } else if (!inWave && !line.isEmpty() && !line.startsWith("#")) {
                all.append("WAVE ").append(used + 1).append('\n');
                inWave = true;
            }
            all.append(line).append('\n');
        }
        if (!inWave) {
            throw new IllegalArgumentException("there are no enemies in the pasted text");
        }
        loadLevel(all.toString());
    }

    /** The group's number in its wave, counting the wave's groups in order from 1. */
    public static int groupNumber(List<EnemyDesign> layout, EnemyDesign group) {
        int number = 0;
        for (EnemyDesign d : layout) {
            if (d.getWave() == group.getWave()) {
                number++;
                if (d == group) {
                    return number;
                }
            }
        }
        return -1;
    }

    /** The group's number in its wave (see {@link #groupNumber(List, EnemyDesign)}). */
    public int groupNumber(EnemyDesign group) {
        return groupNumber(layout, group);
    }

    private void appendEnemyLine(StringBuilder text, EnemyDesign d) {
        appendEnemyLine(text, d, false);
    }

    /** The enemy's line (and PHASE lines) as level text; mirrored swaps left and right. */
    private void appendEnemyLine(StringBuilder text, EnemyDesign d, boolean mirrored) {
            text.append(String.format(Locale.ROOT, "%s start=%s speed=%d count=%d repeats=%d gap=%.1f hp=%d formation=%s spacing=%d face=%s spawn=%.1f loop=%s first=%.1f fire=%s ",
                    d.getType(), LevelText.pointText(mirrored ? PLAYFIELD_WIDTH - d.getStartX() : d.getStartX(), d.getStartY(), d.getStopTime(0)), Math.round(d.getSpeed()),
                    d.getCount(), d.getRepeats(), d.getRepeatGap(), d.getHealth(), d.getFormation(), Math.round(d.getSpacing()), d.isFacesMovement() ? "yes" : "no", d.getSpawnTime(), d.isLoop() ? "yes" : "no", d.getFirstShotDelay(),
                    d.isFireOnlyWhenStopped() ? "stopped" : "always"));
            if (d.getPointing() != Pointing.UPRIGHT) {
                text.append("point=").append(d.getPointing() == Pointing.HEAD_FIRST ? "head" : "feet").append(' ');
            }
            if (d.getFollows() != null) {
                text.append("follows=").append(groupNumber(layout, d.getFollows()))
                        .append(d.isFollowsSpawn() ? " when=spawned " : " when=cleared ");
            }
            if (d.isRepeatAfterGone()) {
                text.append("next=gone ");
            }
            if (d.getUntil() != null) {
                text.append("until=").append(groupNumber(layout, d.getUntil())).append(' ');
            }
            if (d.isBoss()) {
                text.append("boss=yes ");
            }
            text.append(LevelText.phaseText(d.getPhases().get(0), d.isBoss())).append(" path=");
            List<String> points = new ArrayList<>();
            for (int i = 1; i <= d.getWaypoints().size(); i++) {
                double[] point = d.getWaypoints().get(i - 1);
                points.add(LevelText.pointText(mirrored ? PLAYFIELD_WIDTH - point[0] : point[0], point[1], d.getStopTime(i)));
            }
            text.append(String.join(" ", points)).append("\n");
            for (int i = 1; i < d.getPhases().size(); i++) {
                text.append("  PHASE ").append(LevelText.phaseText(d.getPhases().get(i), d.isBoss())).append("\n");
            }
    }

    /**
     * Replaces the layout with the level in the text (the format described at {@link Stages#STAGES}) and
     * starts it from time 0. Enemy lines belong to the WAVE line above them (wave 1 if there is
     * none). Settings left out of a line keep the alien type's or wave's defaults.
     * Throws IllegalArgumentException, naming the line, if the text can't be read; the layout is
     * left as it was.
     */
    public void loadLevel(String text) {
        List<EnemyDesign> loaded = new ArrayList<>();
        List<Wave> loadedWaves = new ArrayList<>(List.of(new Wave()));
        // follows=N is looked up once every line is read, since group N can come after it
        Map<EnemyDesign, Integer> followNumbers = new HashMap<>();
        Map<EnemyDesign, Integer> followLines = new HashMap<>();
        Map<EnemyDesign, Integer> untilNumbers = new HashMap<>();
        int currentWave = 0;
        String[] lines = text.split("\\R");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            try {
                if (line.toUpperCase().startsWith("WAVE")) {
                    currentWave = LevelText.parseWaveLine(line, loadedWaves);
                } else if (line.toUpperCase().startsWith("PHASE")) {
                    if (loaded.isEmpty()) {
                        throw new IllegalArgumentException("a PHASE line has to come after an enemy line");
                    }
                    EnemyDesign design = loaded.get(loaded.size() - 1);
                    if (design.getPhases().size() >= MAX_PHASES) {
                        throw new IllegalArgumentException("an enemy can have at most " + MAX_PHASES + " phases");
                    }
                    ShotPhase phase = design.addPhase();
                    LevelText.parsePhaseSettings(LevelText.readSettings(line.substring("PHASE".length()).strip()), phase);
                } else {
                    EnemyDesign design = LevelText.parseEnemyLine(line);
                    design.setWave(currentWave);
                    loaded.add(design);
                    int pathAt = LevelText.pathStart(line);
                    String settings = pathAt >= 0 ? line.substring(0, pathAt) : line;
                    String[] typeAndSettings = settings.strip().split("\\s+", 2);
                    Map<String, String> keys = LevelText.readSettings(typeAndSettings.length > 1 ? typeAndSettings[1] : "");
                    String follows = keys.get("follows");
                    if (follows != null) {
                        followNumbers.put(design, Integer.parseInt(follows));
                        followLines.put(design, i + 1);
                    }
                    if (keys.get("until") != null) {
                        untilNumbers.put(design, Integer.parseInt(keys.get("until")));
                        followLines.put(design, i + 1);
                    }
                }
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Line " + (i + 1) + ": expected a number but found "
                        + e.getMessage().replace("For input string: ", ""), e);
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Line " + (i + 1) + ": " + e.getMessage(), e);
            }
        }
        for (Map.Entry<EnemyDesign, Integer> entry : followNumbers.entrySet()) {
            EnemyDesign design = entry.getKey();
            EnemyDesign leader = null;
            int number = 0;
            for (EnemyDesign d : loaded) {
                if (d.getWave() == design.getWave() && ++number == entry.getValue()) {
                    leader = d;
                }
            }
            if (leader == null || !design.canFollow(leader)) {
                throw new IllegalArgumentException("Line " + followLines.get(design) + ": follows=" + entry.getValue()
                        + " doesn't name another group of the same wave (or the groups would wait for each other)");
            }
            design.setFollows(leader);
        }
        for (Map.Entry<EnemyDesign, Integer> entry : untilNumbers.entrySet()) {
            EnemyDesign design = entry.getKey();
            EnemyDesign other = null;
            int number = 0;
            for (EnemyDesign d : loaded) {
                if (d.getWave() == design.getWave() && ++number == entry.getValue()) {
                    other = d;
                }
            }
            if (other == null || !design.canKeepComingUntil(other)) {
                throw new IllegalArgumentException("Line " + followLines.get(design) + ": until=" + entry.getValue()
                        + " doesn't name another group of the same wave (or that group waits for this one)");
            }
            design.setUntil(other);
        }
        layout.clear();
        layout.addAll(loaded);
        waves.clear();
        waves.addAll(loadedWaves);
        resetEnemies();
    }

    /** Removes every placed enemy and wave, leaving an empty level with one wave. */
    public void clearLayout() {
        layout.clear();
        waves.clear();
        waves.add(new Wave());
        resetEnemies();
    }

    /** Starts the level over from time 0: the enemies spawn again on schedule and the shots are cleared. */
    public void resetEnemies() {
        playFromWave(0);
    }

    /**
     * Starts the run over from the given wave, which begins straight away; the waves before it are
     * skipped. Handy for testing one wave without playing the whole level.
     */
    public void playFromWave(int wave) {
        firstWave = Math.max(0, Math.min(wave, waves.size() - 1));
        waveStartTimes.clear();
        tanksGoneTimes.clear();
        tanksOnScreen = false;
        waveClearTimes.clear();
        levelTime = 0;
        enemies.clear();
        spawned.clear();
        groupClearTimes.clear();
        groupSpawnTimes.clear();
        batchGoneTimes.clear();
        batchStartTimes.clear();
        batchHistory.clear();
        shots.clear();
        flaks.clear();
        deaths.clear();
        enemyBullets.clear();
        lasers.clear();
        hits = 0;
        invincibleTimeLeft = 0;
        deathFreezeLeft = 0;
        items.clear();
        beamTimeLeft = 0;
        barrierTime = -1;
        barrierRadius = 0;
        if (!keepRun) {
            resetRun(); // a restart in the sandbox starts the run over too
        }
    }

    public double getPlayerX() {
        return playerX;
    }

    public double getPlayerY() {
        return playerY;
    }

    public boolean isFocused() {
        return focused;
    }

    /** Each shot is its center as {x, y}. */
    public List<double[]> getShots() {
        return shots;
    }

    /** Flak explosions on screen, each {x, y, how far along it is from 0 to 1}. */
    public List<double[]> getFlaks() {
        List<double[]> list = new ArrayList<>();
        for (double[] flak : flaks) {
            list.add(new double[]{flak[0], flak[1], flak[2] / FLAK_TIME});
        }
        return list;
    }

    /** Enemy death animations: {x, y, how far along 0..1, size}. */
    public List<double[]> getDeaths() {
        List<double[]> list = new ArrayList<>();
        for (double[] death : deaths) {
            list.add(new double[]{death[0], death[1], death[2] / ENEMY_DEATH_TIME, death[3]});
        }
        return list;
    }

    public List<Enemy> getEnemies() {
        return enemies;
    }

    public List<EnemyDesign> getLayout() {
        return layout;
    }

    public double getLevelTime() {
        return levelTime;
    }

    public List<Laser> getLasers() {
        return lasers;
    }

    public List<EnemyBullet> getEnemyBullets() {
        return enemyBullets;
    }

    public int getHits() {
        return hits;
    }

    /** True for a moment after the ship is hit, while it can't be hit again. */
    /** True during the stop after a hit, while the ship is exploding (it isn't drawn). */
    public boolean isShipExploding() {
        return deathFreezeLeft > 0;
    }

    public boolean isInvincible() {
        return invincibleTimeLeft > 0;
    }







}
