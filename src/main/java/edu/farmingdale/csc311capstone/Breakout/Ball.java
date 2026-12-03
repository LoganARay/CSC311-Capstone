package edu.farmingdale.csc311capstone.Breakout;

public class Ball {
    private double x;
    private double y;
    private double radius;

    private double velocityX;
    private double velocityY;

    public Ball(double x, double y, double radius) {
        this.x = x;
        this.y = y;
        this.radius = radius;
        this.velocityX = 180;
        this.velocityY = -180;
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

    public double getRadius() {
        return radius;
    }

    public void setRadius(double radius) {
        this.radius = radius;
    }

    public double getVelocityX() {return this.velocityX;}

    public double getVelocityY() {return this.velocityY;}


    public void move(double elapsedSeconds) {
        x += velocityX * elapsedSeconds;
        y += velocityY * elapsedSeconds;
    }

    boolean overlaps(double left, double top, double width, double height) {
        return x + radius >= left && x - radius <= left + width
                && y + radius >= top && y - radius <= top + height;
    }

    void scaleVelocity(double factor) {
        velocityX *= factor;
        velocityY *= factor;
    }

    void bounceFromPaddle(double hitOffset) {
        double speed = Math.hypot(velocityX, velocityY);
        double angle = Math.max(-1, Math.min(1, hitOffset)) * Math.toRadians(62);
        double minimumAngle = Math.toRadians(5);
        if (Math.abs(angle) < minimumAngle) {
            angle = Math.copySign(minimumAngle, angle == 0 ? velocityX : angle);
        }
        velocityX = speed * Math.sin(angle);
        velocityY = -speed * Math.cos(angle);
    }

    public void reverseX() {
        velocityX = -velocityX;
    }
    public void reverseY() { velocityY = -velocityY; }
}
