package edu.farmingdale.csc311capstone.SpaceInvaders.classic;

/**
 * One alien in the formation. The row it starts in decides its type and points.
 */
public class Alien {
    public static final double WIDTH = 28;
    public static final double HEIGHT = 20;

    /** The three classic alien types, from the top row down. */
    public enum Type {
        SQUID(30), CRAB(20), OCTOPUS(10);

        private final int points;

        Type(int points) {
            this.points = points;
        }

        public int getPoints() {
            return points;
        }
    }

    private double x;
    private double y;
    private final Type type;
    private final int column;

    public Alien(double x, double y, Type type, int column) {
        this.x = x;
        this.y = y;
        this.type = type;
        this.column = column;
    }

    public void move(double dx, double dy) {
        x += dx;
        y += dy;
    }

    public double getLeft() {
        return x - WIDTH / 2;
    }

    public double getRight() {
        return x + WIDTH / 2;
    }

    public double getTop() {
        return y - HEIGHT / 2;
    }

    public double getBottom() {
        return y + HEIGHT / 2;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public Type getType() {
        return type;
    }

    public int getColumn() {
        return column;
    }
}
