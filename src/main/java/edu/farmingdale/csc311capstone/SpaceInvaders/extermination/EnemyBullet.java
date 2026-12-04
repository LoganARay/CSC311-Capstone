package edu.farmingdale.csc311capstone.SpaceInvaders.extermination;

import java.util.List;

import static edu.farmingdale.csc311capstone.SpaceInvaders.SpaceInvadersMechanics.PLAYFIELD_WIDTH;
import static edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Extermination.*;

/** One enemy bullet: where it is, how fast and which way it's going, and how it changes over time. */
public final class EnemyBullet {
    private double x;
    private double y;
    private double speed;
    private double angle;   // radians, 0 = right, pi/2 = down
    private double accel;
    private double curve;   // radians per second
    private double age = 0;
    /** The next step to apply from the phase that fired it. */
    private int nextStep = 0;
    private int bouncesLeft;
    private final ShotPhase phase;
    /** True once it has been on the screen (or near it); before that, being off it doesn't remove it. */
    boolean entered = false;
    /** Where along its side-to-side swing a wavy bullet starts, in radians. */
    double wavePhase = 0;
    /** True once it has been grazed, so it scores only once. */
    boolean grazed = false;

    EnemyBullet(double x, double y, double speed, double angle, ShotPhase phase) {
        this.x = x;
        this.y = y;
        this.speed = speed;
        this.angle = angle;
        this.phase = phase;
        this.accel = phase.getAccel();
        this.curve = Math.toRadians(phase.getCurve());
        this.bouncesLeft = phase.getBounces();
    }

    /** A copy heading another way, for when a bullet splits. */
    private EnemyBullet copyTurned(double newAngle) {
        EnemyBullet copy = new EnemyBullet(x, y, speed, newAngle, phase);
        copy.accel = accel;
        copy.curve = curve;
        copy.age = age;
        copy.nextStep = nextStep;
        copy.bouncesLeft = bouncesLeft;
        copy.wavePhase = wavePhase;
        return copy;
    }

    /** Moves by one time step, applying any steps that are due. Bullets it splits into go in newBullets. */
    void move(double deltaSeconds, double playerX, double playerY, List<EnemyBullet> newBullets) {
        age += deltaSeconds;
        List<BulletStep> steps = phase.getSteps();
        while (nextStep < steps.size() && age >= steps.get(nextStep).getTime()) {
            BulletStep step = steps.get(nextStep++);
            if (step.isAim()) {
                angle = Math.atan2(playerY - y, playerX - x);
            }
            angle += Math.toRadians(step.getTurn());
            speed = step.getSpeed();
            accel = step.getAccel();
            curve = Math.toRadians(step.getCurve());
            // Splitting: this bullet keeps going as one of them, the others fan out evenly around it
            for (int i = 1; i < step.getSplit(); i++) {
                newBullets.add(copyTurned(angle + 2 * Math.PI * i / step.getSplit()));
            }
        }
        speed = Math.max(0, Math.min(MAX_BULLET_SPEED, speed + accel * deltaSeconds));
        angle += curve * deltaSeconds;
        x += Math.cos(angle) * speed * deltaSeconds;
        y += Math.sin(angle) * speed * deltaSeconds;
        if (phase.getWave() > 0) {
            // Wavy: swings side to side across its way, like a snake
            double w = 2 * Math.PI * phase.getWaveRate();
            double side = phase.getWave() * (Math.sin(w * age + wavePhase) - Math.sin(w * (age - deltaSeconds) + wavePhase));
            x -= Math.sin(angle) * side;
            y += Math.cos(angle) * side;
        }
        // Bouncing off the sides and the top (never the bottom, the player's side)
        if (bouncesLeft > 0) {
            if (x < 0 || x > PLAYFIELD_WIDTH) {
                x = Math.max(0, Math.min(PLAYFIELD_WIDTH, x));
                angle = Math.PI - angle;
                bouncesLeft--;
            } else if (y < 0) {
                y = 0;
                angle = -angle;
                bouncesLeft--;
            }
        }
    }

    /** How close it has to be to hit: the pattern's bullet size, with a picture or without (the picture is scaled to fit it). */
    public double getRadius() {
        return phase.getBulletSize();
    }

    /** Its picture, or null when it's drawn from shape, color and size. */
    public BulletPicture getPicture() {
        return phase.getPicture();
    }

    /** How big its picture is drawn next to its usual size (the hitbox doesn't change). */
    public double getPictureSize() {
        return phase.getPictureSize();
    }

    public BulletColor getColor() {
        return phase.getColor();
    }

    public BulletShape getShape() {
        return phase.getShape();
    }

    /** The way it's flying, in radians (0 = right, pi/2 = down). */
    public double getAngle() {
        return angle;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getAge() {
        return age;
    }
}
