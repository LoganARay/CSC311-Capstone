package edu.farmingdale.csc311capstone.SpaceInvaders.classic;

import static edu.farmingdale.csc311capstone.SpaceInvaders.SpaceInvadersMechanics.PLAYFIELD_HEIGHT;

/**
 * A shot moving straight up (the player's) or straight down (an alien's).
 */
public class Bullet {
    public static final double WIDTH = 3;
    public static final double HEIGHT = 12;

    private final double x;
    private double y;
    private final double velocityY;

    public Bullet(double x, double y, double velocityY) {
        this.x = x;
        this.y = y;
        this.velocityY = velocityY;
    }

    public void update(double deltaSeconds) {
        y += velocityY * deltaSeconds;
    }

    /** True once the bullet has left the playfield. */
    public boolean isOffScreen() {
        return y + HEIGHT / 2 < 0 || y - HEIGHT / 2 > PLAYFIELD_HEIGHT;
    }

    public double getLeft() {
        return x - WIDTH / 2;
    }

    public double getTop() {
        return y - HEIGHT / 2;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }
}
