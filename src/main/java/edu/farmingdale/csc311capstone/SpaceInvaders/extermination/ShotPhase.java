package edu.farmingdale.csc311capstone.SpaceInvaders.extermination;

import java.util.ArrayList;
import java.util.List;

import static edu.farmingdale.csc311capstone.SpaceInvaders.SpaceInvadersMechanics.PLAYFIELD_HEIGHT;
import static edu.farmingdale.csc311capstone.SpaceInvaders.SpaceInvadersMechanics.PLAYFIELD_WIDTH;
import static edu.farmingdale.csc311capstone.SpaceInvaders.extermination.GameSettings.*;

/**
 * One phase of an enemy's shooting: a bullet pattern, how its bullets move, and how long the
 * phase lasts before the next one starts.
 */
public final class ShotPhase {
    private Pattern pattern = Pattern.AIMED;
    private int bulletCount = 1;
    private double spread = 0;          // degrees, for FAN and RANDOM
    private double bulletSpeed = 200;
    private double fireInterval = 1;    // seconds between shots
    private double spin = 15;           // degrees the SPIRAL turns per shot
    private double accel = 0;           // px/s each bullet speeds up (or, below 0, slows down) per second
    private double curve = 0;           // degrees each bullet turns per second
    private double duration = 0;        // seconds this phase lasts; 0 = for good
    private double bulletSize = BULLET_RADIUS;
    private BulletColor color = BulletColor.PINK;
    private BulletShape shape = BulletShape.ORB;
    /** The bullet picture, or null to draw the bullet from shape, color and size. */
    private BulletPicture picture = null;
    /** How big the picture is drawn next to its usual size (1); the hitbox stays the same. */
    private double pictureSize = 1;
    private int bounces = 0;            // times a bullet bounces off the sides and top
    private Aim aim = Aim.PLAYER;
    private double direction = 90;      // degrees, for Aim.FIXED: 0 right, 90 down, 180 left, 270 up
    private double sweep = 0;           // degrees per second the aim turns while the phase runs
    private double swing = 0;           // degrees the sweep goes back and forth across; 0 = keeps turning
    private double beamTime = LASER_TIME; // seconds a laser beam lasts after its warning
    private double wallWidth = 200;     // px from one end of a WALL to the other
    /** Where its bullets come from: a spot on the screen, or NaN to fire from the enemy itself. */
    private double fromX = Double.NaN;
    private double fromY = Double.NaN;
    /** Wavy bullets: px they swing to each side of their way as they fly (0 = straight), and swings per second. */
    private double wave = 0;
    private double waveRate = 1;
    /** Boss attacks only: the spell card's name ("" for a plain attack), shots to beat it, how it moves. */
    /** True to fire at the same time as the phase before it, as another layer of the same attack. */
    private boolean together = false;
    /** Seconds into the attack before this pattern starts firing. */
    private double delay = 0;
    /** Boss attacks: the path points (from 1) it fires at while stopped there, -1 for while moving; empty = anywhere. */
    private final java.util.TreeSet<Integer> atPoints = new java.util.TreeSet<>();
    /** Shots it fires per stop at its point (or in the whole attack when it fires anywhere); 0 = no limit. */
    private int volleys = 0;
    private String cardName = "";
    private int cardHealth = CARD_HEALTH;
    private BossMove move = BossMove.STAY;
    private double hop = 2;             // s between a moving boss's hops
    /** move=PATH: the points it flies to in order, each {x, y, stop seconds}; its speed; and whether it loops. */
    private final List<double[]> movePath = new ArrayList<>();
    private double moveSpeed = ENEMY_SPEED;
    private boolean moveLoop = true;
    /** True to fly the path back and forth instead of looping round it. */
    private boolean moveBounce = false;
    /** Timed changes to every bullet of this phase, in the order they happen. */
    private final List<BulletStep> steps = new ArrayList<>();

    void setValues(Pattern pattern, int count, double spread, double speed, double interval) {
        setPattern(pattern);
        this.bulletCount = count;
        this.spread = spread;
        this.bulletSpeed = speed;
        this.fireInterval = interval;
    }

    /**
     * Sets the pattern, and the aim that pattern usually has: rings and spirals start pointing
     * straight down, the rest at the player. The aim can be changed after.
     */
    public void setPattern(Pattern pattern) {
        this.pattern = pattern;
        if (pattern == Pattern.RING || pattern == Pattern.SPIRAL) {
            aim = Aim.FIXED;
            direction = 90;
        } else {
            aim = Aim.PLAYER;
        }
    }

    /** Switches to the next pattern in the list, wrapping around. */
    public void nextPattern() {
        Pattern[] all = Pattern.values();
        setPattern(all[(pattern.ordinal() + 1) % all.length]);
    }

    public void setAim(Aim aim) {
        this.aim = aim;
    }

    /** Sets the fixed direction in degrees, kept between 0 and 360. */
    public void setDirection(double degrees) {
        direction = ((degrees % 360) + 360) % 360;
    }

    public void setSweep(double degreesPerSecond) {
        sweep = Math.max(-MAX_SWEEP, Math.min(MAX_SWEEP, degreesPerSecond));
    }

    public void setSwing(double degrees) {
        swing = Math.max(0, Math.min(360, degrees));
    }

    public void setBeamTime(double seconds) {
        beamTime = Math.max(0.1, Math.min(MAX_BEAM_TIME, seconds));
    }

    public void setWallWidth(double px) {
        wallWidth = Math.max(0, Math.min(MAX_WALL_WIDTH, px));
    }

    public Aim getAim() {
        return aim;
    }

    public double getDirection() {
        return direction;
    }

    public double getSweep() {
        return sweep;
    }

    public double getSwing() {
        return swing;
    }

    public double getBeamTime() {
        return beamTime;
    }

    public double getWallWidth() {
        return wallWidth;
    }

    /**
     * How far the sweep has turned the aim, in degrees, after the phase has run this long. With a
     * swing it goes back and forth like a windshield wiper, starting from one end.
     */
    public double sweepAngle(double phaseSeconds) {
        double turned = sweep * phaseSeconds;
        if (swing <= 0) {
            return turned;
        }
        double along = Math.abs(turned) % (2 * swing);
        double offset = along <= swing ? along : 2 * swing - along;
        return Math.signum(sweep) * (offset - swing / 2);
    }

    /** Sets how many bullets one shot fires, kept between 1 and MAX_BULLETS_PER_SHOT. */
    public void setBulletCount(int count) {
        bulletCount = Math.max(1, Math.min(MAX_BULLETS_PER_SHOT, count));
    }

    /** Sets the spread in degrees, kept between 0 and 360. */
    public void setSpread(double degrees) {
        spread = Math.max(0, Math.min(360, degrees));
    }

    public void setBulletSpeed(double speed) {
        bulletSpeed = Math.max(MIN_BULLET_SPEED, Math.min(MAX_BULLET_SPEED, speed));
    }

    public void setFireInterval(double seconds) {
        fireInterval = Math.max(MIN_FIRE_INTERVAL, Math.min(MAX_FIRE_INTERVAL, seconds));
    }

    /** Sets how far a spiral turns per shot, in degrees, kept between -90 and 90. */
    public void setSpin(double degrees) {
        spin = Math.max(-90, Math.min(90, degrees));
    }

    public void setAccel(double pxPerSecond) {
        accel = Math.max(-MAX_BULLET_ACCEL, Math.min(MAX_BULLET_ACCEL, pxPerSecond));
    }

    public void setCurve(double degreesPerSecond) {
        curve = Math.max(-MAX_BULLET_CURVE, Math.min(MAX_BULLET_CURVE, degreesPerSecond));
    }

    public void setBulletSize(double radius) {
        bulletSize = Math.max(MIN_BULLET_SIZE, Math.min(MAX_BULLET_SIZE, radius));
    }

    public void setColor(BulletColor color) {
        this.color = color;
    }

    /** Switches to the next color in the list, wrapping around. */
    public void nextColor() {
        BulletColor[] all = BulletColor.values();
        color = all[(color.ordinal() + 1) % all.length];
    }

    public BulletShape getShape() {
        return shape;
    }

    public void setShape(BulletShape look) {
        shape = look;
    }

    public void nextShape() {
        BulletShape[] all = BulletShape.values();
        shape = all[(shape.ordinal() + 1) % all.length];
    }

    /** The bullet picture, or null when the bullet is drawn from its shape, color and size. */
    public BulletPicture getPicture() {
        return picture;
    }

    public void setPicture(BulletPicture picture) {
        this.picture = picture;
    }

    public double getPictureSize() {
        return pictureSize;
    }

    public void setPictureSize(double times) {
        pictureSize = Math.max(MIN_PICTURE_SIZE, Math.min(MAX_PICTURE_SIZE, times));
    }

    public void setBounces(int times) {
        bounces = Math.max(0, Math.min(MAX_BOUNCES, times));
    }

    public double getBulletSize() {
        return bulletSize;
    }

    public BulletColor getColor() {
        return color;
    }

    public int getBounces() {
        return bounces;
    }

    public boolean isTogether() {
        return together;
    }

    public void setTogether(boolean withThePhaseBefore) {
        together = withThePhaseBefore;
    }

    /** The path points it fires at (-1 = while moving); empty when it fires anywhere. */
    public java.util.SortedSet<Integer> getAtPoints() {
        return atPoints;
    }

    /** Adds the point to the ones it fires at, or takes it off if it's there. */
    public void toggleAtPoint(int point) {
        if (point == 0 || point < -1 || point > MAX_MOVE_POINTS) {
            return;
        }
        if (!atPoints.remove(point)) {
            atPoints.add(point);
        }
    }

    /** Fires anywhere again. */
    public void clearAtPoints() {
        atPoints.clear();
    }

    /**
     * Sets every shot setting from level text (shot= bullets= ... steps=), the rest going back to
     * plain values first, so a ready-made pattern looks the same whatever was there before. Its
     * place in the attack, where it fires and its boss settings are kept.
     */
    public void applyPattern(String text) {
        accel = 0;
        curve = 0;
        wave = 0;
        waveRate = 1;
        shape = BulletShape.ORB;
        sweep = 0;
        swing = 0;
        bounces = 0;
        spread = 0;
        bulletSize = BULLET_RADIUS;
        steps.clear();
        LevelText.parsePhaseSettings(LevelText.readSettings(text), this);
    }

    /** True when its bullets come from a spot on the screen rather than the enemy. */
    public boolean hasFromSpot() {
        return !Double.isNaN(fromX);
    }

    public double getFromX() {
        return fromX;
    }

    public double getFromY() {
        return fromY;
    }

    /** Fires from this spot on the screen (kept on the screen, its edges included). */
    public void setFromSpot(double x, double y) {
        fromX = Math.max(0, Math.min(PLAYFIELD_WIDTH, x));
        fromY = Math.max(0, Math.min(PLAYFIELD_HEIGHT, y));
    }

    /** Fires from the enemy again. */
    public void clearFromSpot() {
        fromX = Double.NaN;
        fromY = Double.NaN;
    }

    public double getWave() {
        return wave;
    }

    public void setWave(double px) {
        wave = Math.max(0, Math.min(MAX_WAVE_SIZE, px));
    }

    public double getWaveRate() {
        return waveRate;
    }

    public void setWaveRate(double perSecond) {
        waveRate = Math.max(0.1, Math.min(MAX_WAVE_RATE, perSecond));
    }

    public int getVolleys() {
        return volleys;
    }

    public void setVolleys(int shots) {
        volleys = Math.max(0, Math.min(MAX_VOLLEYS, shots));
    }

    public double getDelay() {
        return delay;
    }

    public void setDelay(double seconds) {
        delay = Math.max(0, Math.min(MAX_PHASE_TIME, seconds));
    }

    public String getCardName() {
        return cardName;
    }

    /** Sets the spell card's name; spaces at the ends are dropped, and "" makes it a plain attack. */
    public void setCardName(String name) {
        cardName = name == null ? "" : name.strip();
    }

    public int getCardHealth() {
        return cardHealth;
    }

    public void setCardHealth(int shots) {
        cardHealth = Math.max(1, Math.min(MAX_CARD_HEALTH, shots));
    }

    public BossMove getMove() {
        return move;
    }

    public void setMove(BossMove move) {
        this.move = move;
    }

    public List<double[]> getMovePath() {
        return movePath;
    }

    /** Adds a point to the end of the attack's movement path (unless it's full) and returns its index, or -1. */
    public int addMovePoint(double px, double py) {
        if (movePath.size() >= MAX_MOVE_POINTS) {
            return -1;
        }
        movePath.add(new double[]{px, py, 0});
        return movePath.size() - 1;
    }

    /** The movement path point within radius of (px, py), or -1. */
    public int findMovePointNear(double px, double py, double radius) {
        for (int i = 0; i < movePath.size(); i++) {
            if (Math.hypot(movePath.get(i)[0] - px, movePath.get(i)[1] - py) <= radius) {
                return i;
            }
        }
        return -1;
    }

    public void setMoveStop(int point, double seconds) {
        if (point >= 0 && point < movePath.size()) {
            movePath.get(point)[2] = Math.max(0, Math.min(MAX_STOP_TIME, seconds));
        }
    }

    public double getMoveSpeed() {
        return moveSpeed;
    }

    public void setMoveSpeed(double speed) {
        moveSpeed = Math.max(MIN_ENEMY_SPEED, Math.min(MAX_ENEMY_SPEED, speed));
    }

    public boolean isMoveBounce() {
        return moveBounce;
    }

    public void setMoveBounce(boolean backAndForth) {
        moveBounce = backAndForth;
    }

    public boolean isMoveLoop() {
        return moveLoop;
    }

    public void setMoveLoop(boolean loop) {
        moveLoop = loop;
    }

    public double getHop() {
        return hop;
    }

    public void setHop(double seconds) {
        hop = Math.max(MIN_HOP, Math.min(MAX_HOP, seconds));
    }

    /** Sets how long the phase lasts, 0 (for good) to MAX_PHASE_TIME seconds. */
    public void setDuration(double seconds) {
        duration = Math.max(0, Math.min(MAX_PHASE_TIME, seconds));
    }

    /** Adds a step after the last one (half a second later), unless there are MAX_BULLET_STEPS already. */
    public BulletStep addStep() {
        if (steps.size() >= MAX_BULLET_STEPS) {
            return steps.get(steps.size() - 1);
        }
        BulletStep step = new BulletStep();
        step.setTime(steps.isEmpty() ? 0.5 : steps.get(steps.size() - 1).getTime() + 0.5);
        step.setSpeed(bulletSpeed);
        steps.add(step);
        return step;
    }

    public void removeStep(BulletStep step) {
        steps.remove(step);
    }

    public Pattern getPattern() {
        return pattern;
    }

    public int getBulletCount() {
        return bulletCount;
    }

    public double getSpread() {
        return spread;
    }

    public double getBulletSpeed() {
        return bulletSpeed;
    }

    public double getFireInterval() {
        return fireInterval;
    }

    public double getSpin() {
        return spin;
    }

    public double getAccel() {
        return accel;
    }

    public double getCurve() {
        return curve;
    }

    public double getDuration() {
        return duration;
    }

    public List<BulletStep> getSteps() {
        return steps;
    }
}
