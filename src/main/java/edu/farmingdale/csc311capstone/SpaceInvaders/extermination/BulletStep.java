package edu.farmingdale.csc311capstone.SpaceInvaders.extermination;

import static edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Extermination.*;

/**
 * A timed change to a bullet, like ZUN's bullet transforms: at the given time after the bullet was
 * fired its speed, acceleration and curve are set to new values, and it turns by some degrees or
 * re-aims at the player. With a few of these a plain ring can stop, wait, and then home in.
 */
public final class BulletStep {
    private double time;    // seconds after the bullet was fired
    private double speed;   // px/s
    private double accel;   // px/s per second
    private double curve;   // degrees per second
    private double turn;    // degrees turned at that moment (after aiming, if it aims)
    private boolean aim;    // points at the player
    private int split;      // bursts into this many bullets in a ring (0 = doesn't split)

    public void setTime(double seconds) {
        time = Math.max(0, Math.min(MAX_STEP_TIME, seconds));
    }

    public void setSpeed(double pxPerSecond) {
        speed = Math.max(0, Math.min(MAX_BULLET_SPEED, pxPerSecond));
    }

    public void setAccel(double pxPerSecond) {
        accel = Math.max(-MAX_BULLET_ACCEL, Math.min(MAX_BULLET_ACCEL, pxPerSecond));
    }

    public void setCurve(double degreesPerSecond) {
        curve = Math.max(-MAX_BULLET_CURVE, Math.min(MAX_BULLET_CURVE, degreesPerSecond));
    }

    public void setTurn(double degrees) {
        turn = Math.max(-180, Math.min(180, degrees));
    }

    public void setAim(boolean aim) {
        this.aim = aim;
    }

    public void setSplit(int bullets) {
        split = Math.max(0, Math.min(MAX_SPLIT, bullets));
    }

    public int getSplit() {
        return split;
    }

    public double getTime() {
        return time;
    }

    public double getSpeed() {
        return speed;
    }

    public double getAccel() {
        return accel;
    }

    public double getCurve() {
        return curve;
    }

    public double getTurn() {
        return turn;
    }

    public boolean isAim() {
        return aim;
    }
}
