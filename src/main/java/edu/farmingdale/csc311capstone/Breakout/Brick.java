package edu.farmingdale.csc311capstone.Breakout;

public class Brick {
    private double x;
    private double y;
    private double width;
    private double height;
    private final boolean target;
    private int health = 1;
    private int initialHealth = 1;
    public void setDurability(int value) { initialHealth = health = Math.max(1,value); }
    public int getHealth() { return health; }
    public boolean isCracked() { return health < initialHealth; }
    public boolean hit() { if (health > 0) health--; return health == 0; }

    public Brick(double x, double y, double width, double height) {
        this(x, y, width, height, false);
    }

    public Brick(double x, double y, double width, double height, boolean target) {
        this.target = target;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public boolean isTarget() {
        return target;
    }

    public double getX() {
        return x;
    }

    public void setX(double x) {
        this.x = x;
    }

    public double getY() {
        return y;
    }

    public void setY(double y) {
        this.y = y;
    }

    public double getWidth() {
        return width;
    }

    public void setWidth(double width) {
        this.width = width;
    }

    public double getHeight() {
        return height;
    }

    public void setHeight(double height) {
        this.height = height;
    }
}
