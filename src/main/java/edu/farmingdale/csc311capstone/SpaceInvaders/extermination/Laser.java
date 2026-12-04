package edu.farmingdale.csc311capstone.SpaceInvaders.extermination;

import static edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Extermination.*;

/**
 * A laser beam fired by an enemy. It starts as a thin warning line that can't hurt, then turns
 * into a beam for LASER_TIME seconds. It stays attached to the enemy and keeps its direction.
 */
public final class Laser {
    private final Enemy enemy;
    /** Its direction before the sweep, in radians. */
    private final double baseAngle;
    private final ShotPhase phase;
    /** How long the phase had run when it was fired, so the sweep carries on from there. */
    private final double firedAtPhaseTime;
    private double age = 0;
    /** True once its beam has been grazed. */
    boolean grazed = false;

    Laser(Enemy enemy, double baseAngle, ShotPhase phase, double firedAtPhaseTime) {
        this.enemy = enemy;
        this.baseAngle = baseAngle;
        this.phase = phase;
        this.firedAtPhaseTime = firedAtPhaseTime;
    }

    /** Its direction now, in radians: it turns with the phase's sweep while it lasts. */
    public double getAngle() {
        return baseAngle + Math.toRadians(phase.sweepAngle(firedAtPhaseTime + age));
    }

    void update(double deltaSeconds) {
        age += deltaSeconds;
    }

    boolean isOver() {
        return age > LASER_WARN_TIME + phase.getBeamTime();
    }

    /** True while it's the warning line, which can't hurt. */
    public boolean isWarning() {
        return age < LASER_WARN_TIME;
    }

    /** True if the beam (not the warning) touches a circle at x, y. */
    boolean touches(double x, double y, double radius) {
        if (isWarning()) {
            return false;
        }
        // Distance from the point to the beam, which runs from the enemy along the angle
        double dx = x - getStartX();
        double dy = y - getStartY();
        double angle = getAngle();
        double along = dx * Math.cos(angle) + dy * Math.sin(angle);
        if (along < 0) {
            return false;
        }
        double across = Math.abs(-dx * Math.sin(angle) + dy * Math.cos(angle));
        return across < getWidth() / 2 + radius;
    }

    public double getStartX() {
        return phase.hasFromSpot() ? phase.getFromX() : enemy.getX();
    }

    public double getStartY() {
        return phase.hasFromSpot() ? phase.getFromY() : enemy.getY();
    }

    public double getEndX() {
        return getStartX() + Math.cos(getAngle()) * LASER_LENGTH;
    }

    public double getEndY() {
        return getStartY() + Math.sin(getAngle()) * LASER_LENGTH;
    }

    /** Full width of the beam: the phase's bullet size is its half-width. */
    public double getWidth() {
        return phase.getBulletSize() * 2;
    }

    public BulletColor getColor() {
        return phase.getColor();
    }
}
