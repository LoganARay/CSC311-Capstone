package edu.farmingdale.csc311capstone.Breakout;

import java.util.ArrayList;
import java.util.List;

public class BreakoutGame {
    public enum Mode {
        NORMAL("Normal"),
        MULTI_BALL("Multi-Ball"),
        TIME_ATTACK("Time Attack"),
        POWER_UP("Power-Up"),
        TARGET_HUNT("Target Hunt");

        private final String label;

        Mode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    static final double FIELD_WIDTH = 550;
    static final double FIELD_HEIGHT = 330;
    private static final double PADDLE_WIDTH = 100;
    private static final double EFFECT_SECONDS = 12;
    private static final int CAMPAIGN_LEVELS = 3;

    private final Mode mode;
    private int level;
    private int score;
    private int lives;
    private Paddle paddle;
    private Ball ball;
    private final List<Ball> balls = new ArrayList<>();
    private double timeRemaining;
    private double elapsedTime;
    private boolean expired;
    private boolean bonusAwarded;
    public Mode getMode() { return mode; }
    public List<Ball> getBalls() { return java.util.Collections.unmodifiableList(balls); }
    public double getTimeRemaining() { return timeRemaining; }
    public double getElapsedTime() { return elapsedTime; }
    public boolean isExpired() { return expired; }
    public boolean isFinalVictory() { return hasWon() && mode == Mode.TARGET_HUNT; }
    public static Mode[] selectableModes() { return new Mode[]{Mode.NORMAL,Mode.MULTI_BALL,Mode.TIME_ATTACK,Mode.POWER_UP}; }
    public String description() {
        return switch(mode) {
            case NORMAL -> "Endless sectors. Steer rebounds with the paddle. Three lives.";
            case MULTI_BALL -> "Three balls per serve. A life is lost only when every ball falls.";
            case TIME_ATTACK -> "Clear repeating sectors before each countdown expires.";
            case POWER_UP -> "Catch Wide, Slow, Multi-Ball and Extra Life capsules. Effects last 12 seconds.";
            case TARGET_HUNT -> "Clear the gold targets.";
        };
    }
    private final List<Brick> bricks = new ArrayList<>();

    enum PowerUp {
        WIDE("Wide", "W"), SLOW("Slow", "S"), LIFE("Extra life", "+"), MULTIBALL("Multi-Ball", "M");
        final String label;
        final String symbol;

        PowerUp(String label, String symbol) {
            this.label = label;
            this.symbol = symbol;
        }
    }

    private static final PowerUp[] DROP_TYPES = PowerUp.values();

    static final class Drop {
        final PowerUp type;
        final double x;
        double y;

        Drop(PowerUp type, double x, double y) {
            this.type = type;
            this.x = x;
            this.y = y;
        }
    }

    record Contact(Brick brick, boolean paddleHit, boolean ballLost) {}
    private static final Contact NO_CONTACT = new Contact(null, false, false);

    private final List<Drop> drops = new ArrayList<>();
    private double wideSeconds;
    private double slowSeconds;

    List<Drop> getDrops() { return drops; }
    double getWideSeconds() { return wideSeconds; }
    double getSlowSeconds() { return slowSeconds; }

    public BreakoutGame() {
        this(Mode.NORMAL);
    }

    public BreakoutGame(Mode mode) {
        this.mode = mode;
        initializeGame();
    }

    public void initializeGame() {
        level = 1;
        score = 0;
        lives = 3;
        elapsedTime = 0; expired = false;
        wideSeconds = 0; slowSeconds = 0; balls.clear();
        buildLevel();
    }

    private void buildLevel() {
        resetPositions(true);
        int layout = (level - 1) % CAMPAIGN_LEVELS + 1;
        timeRemaining = 100 - (layout - 1) * 10;
        bonusAwarded = false;
        bricks.clear();
        for (int row = 0; row < 4; row++) {
            for (int column = 0; column < 8; column++) {
                if (layout == 2 && (row + column) % 3 == 0) continue;
                if (layout == 3 && Math.abs(column - 3.5) > 1.5 + row) continue;
                boolean target = mode == Mode.TARGET_HUNT && column == 1 + row * 2;
                Brick brick = new Brick(17.5 + column * 65, 30 + row * 24, 60, 18, target);
                brick.setDurability(layout > 1 && row % 2 == 0 ? layout : 1);
                bricks.add(brick);
            }
        }
    }

    public void startGame() {
        // The controller owns the running state and calls step while the ball is in play.
    }

    public void updateGame() {
        // Timing and input are provided by the controller through step.
    }

    public int getLevel() {
        return level;
    }

    boolean advanceLevel() {
        if (mode == Mode.TARGET_HUNT || !hasWon() || lives == 0 || expired) {
            return false;
        }
        awardTimeBonus();
        level++;
        buildLevel();
        return true;
    }

    public void resetGame() {
        initializeGame();
    }

    private void resetPositions(boolean preservePowerUps) {
        int ballCount = preservePowerUps ? Math.max(1, balls.size()) : 1;
        if (mode == Mode.MULTI_BALL) ballCount = Math.max(3, ballCount);
        drops.clear();
        if (!preservePowerUps) { wideSeconds = 0; slowSeconds = 0; }
        double width = wideSeconds > 0 ? 150 : PADDLE_WIDTH;
        paddle = new Paddle((FIELD_WIDTH - width) / 2, 300, width, 12);
        ball = new Ball(275, 280, 8);
        ball.scaleVelocity(1 + ((level - 1) % CAMPAIGN_LEVELS) * 0.12);
        if (slowSeconds > 0) ball.scaleVelocity(0.74);
        balls.clear(); balls.add(ball);
        while (balls.size() < ballCount) addBalls();
        while (balls.size() > ballCount) balls.removeLast();
    }

    public void loseLife() {
        if (lives > 0) {
            lives--;
            resetPositions(false);
        }
    }

    public int getLives() {
        return lives;
    }

    public void removeBrick(Brick brick) {
        if (bricks.remove(brick)) {
            score += 50;
            int row = (int) ((brick.getY() - 30) / 24);
            int column = (int) ((brick.getX() - 17.5) / 65);
            if (mode == Mode.POWER_UP && !brick.isTarget() && (column + 2 * row + level) % 4 == 0) {
                PowerUp type = (column + row) % 5 == 0 ? PowerUp.MULTIBALL : DROP_TYPES[Math.floorMod(column + row + level, 3)];
                drops.add(new Drop(type, brick.getX() + brick.getWidth() / 2,
                        brick.getY() + brick.getHeight() / 2));
            }
        }
    }

    void updateDrops(double elapsed) {
        if (wideSeconds > 0) {
            wideSeconds = Math.max(0, wideSeconds - elapsed);
            if (wideSeconds == 0) resizePaddle(PADDLE_WIDTH);
        }
        if (slowSeconds > 0) {
            slowSeconds = Math.max(0, slowSeconds - elapsed);
            if (slowSeconds == 0) balls.forEach(b -> b.scaleVelocity(1 / 0.74));
        }
        for (var iterator = drops.iterator(); iterator.hasNext();) {
            Drop drop = iterator.next();
            double previousY = drop.y;
            drop.y += 105 * elapsed;
            if (previousY - 9 <= paddle.getY() + paddle.getHeight()
                    && drop.y + 9 >= paddle.getY()
                    && drop.x + 9 >= paddle.getX() && drop.x - 9 <= paddle.getX() + paddle.getWidth()) {
                collect(drop.type);
                iterator.remove();
            } else if (drop.y - 9 > FIELD_HEIGHT) {
                iterator.remove();
            }
        }
    }

    private void collect(PowerUp type) {
        switch (type) {
            case WIDE -> {
                resizePaddle(150);
                wideSeconds = EFFECT_SECONDS;
            }
            case SLOW -> {
                if (slowSeconds == 0) balls.forEach(b -> b.scaleVelocity(0.74));
                slowSeconds = EFFECT_SECONDS;
            }
            case LIFE -> lives = Math.min(9,lives + 1);
            case MULTIBALL -> addBalls();
        }
    }

    private void addBalls() {
        if (balls.isEmpty()) return;
        Ball source = balls.getFirst();
        for (double angle : new double[]{-0.65,0.65}) {
            if (balls.size() >= 6) break;
            Ball extra = new Ball(source.getX(),source.getY(),source.getRadius());
            double sourceSpeed = Math.hypot(source.getVelocityX(),source.getVelocityY());
            extra.scaleVelocity(sourceSpeed / Math.hypot(extra.getVelocityX(),extra.getVelocityY()));
            extra.bounceFromPaddle(angle);
            balls.add(extra);
        }
    }
    void awardTimeBonus() {
        if (mode == Mode.TIME_ATTACK && hasWon() && !bonusAwarded) {
            score += (int)Math.ceil(timeRemaining) * 10; bonusAwarded = true;
        }
    }

    private void resizePaddle(double width) {
        paddle.setX(paddle.getX() + (paddle.getWidth() - width) / 2);
        paddle.setWidth(width);
        paddle.move(0, FIELD_WIDTH);
    }

    Contact step(double elapsed, int direction) {
        if (!Double.isFinite(elapsed) || elapsed <= 0 || expired || lives == 0) return NO_CONTACT;
        elapsedTime += elapsed;
        if (mode == Mode.TIME_ATTACK) {
            timeRemaining = Math.max(0,timeRemaining - elapsed);
            if (timeRemaining == 0) { expired = true; return NO_CONTACT; }
        }
        paddle.move(direction * 360 * elapsed, FIELD_WIDTH);
        updateDrops(elapsed);
        Contact result = NO_CONTACT;
        for (Ball active : List.copyOf(balls)) {
            ball = active;
            Contact contact = stepBall(elapsed);
            if (contact.ballLost()) balls.remove(active);
            if (contact.brick() != null || contact.paddleHit()) result = contact;
        }
        if (balls.isEmpty()) {
            loseLife();
            return new Contact(null,false,true);
        }
        ball = balls.getFirst();
        return result;
    }

    private Contact stepBall(double elapsed) {
        double previousX = ball.getX();
        double previousY = ball.getY();
        ball.move(elapsed);
        double radius = ball.getRadius();
        boolean paddleHit = ball.getVelocityY() > 0
                && ball.getY() + radius >= paddle.getY()
                && previousY + radius <= paddle.getY()
                && ball.getX() + radius >= paddle.getX()
                && ball.getX() - radius <= paddle.getX() + paddle.getWidth();
        if (paddleHit) {
            ball.setY(paddle.getY() - radius);
            double halfWidth = paddle.getWidth() / 2;
            ball.bounceFromPaddle((ball.getX() - paddle.getX() - halfWidth) / halfWidth);
        }

        if (ball.getX() - radius <= 0 && ball.getVelocityX() < 0) {
            ball.setX(radius);
            ball.reverseX();
        } else if (ball.getX() + radius >= FIELD_WIDTH && ball.getVelocityX() > 0) {
            ball.setX(FIELD_WIDTH - radius);
            ball.reverseX();
        }
        if (ball.getY() - radius <= 0 && ball.getVelocityY() < 0) {
            ball.setY(radius);
            ball.reverseY();
        }
        if (ball.getY() - radius >= FIELD_HEIGHT) {
            return new Contact(null, false, true);
        }

        double dx = ball.getX() - previousX;
        double dy = ball.getY() - previousY;
        Brick nearest = null;
        List<Brick> simultaneous = new ArrayList<>();
        double hitTime = Double.POSITIVE_INFINITY;
        double horizontalEntry = 0;
        double verticalEntry = 0;
        for (Brick brick : bricks) {
            double left = brick.getX() - radius;
            double top = brick.getY() - radius;
            double right = brick.getX() + brick.getWidth() + radius;
            double bottom = brick.getY() + brick.getHeight() + radius;
            if ((dx == 0 && (previousX < left || previousX > right))
                    || (dy == 0 && (previousY < top || previousY > bottom))) continue;

            double enterX = entry(previousX, dx, left, right);
            double enterY = entry(previousY, dy, top, bottom);
            double enter = Math.max(enterX, enterY);
            double exit = Math.min(exit(previousX, dx, left, right),
                    exit(previousY, dy, top, bottom));

            if (enter >= 0 && enter <= 1 && enter <= exit && enter <= hitTime + 1e-9) {
                if (enter < hitTime - 1e-9) simultaneous.clear();
                simultaneous.add(brick);
                nearest = brick;
                hitTime = enter;
                horizontalEntry = enterX;
                verticalEntry = enterY;
            }
        }
        if (nearest == null) return paddleHit ? new Contact(null, true, false) : NO_CONTACT;

        ball.setX(previousX + dx * hitTime);
        ball.setY(previousY + dy * hitTime);
        if (horizontalEntry >= verticalEntry) ball.reverseX();
        if (verticalEntry >= horizontalEntry) ball.reverseY();
        for (Brick hit : simultaneous) if (hit.hit()) removeBrick(hit);
        return new Contact(nearest, paddleHit, false);
    }

    private static double entry(double start, double delta, double min, double max) {
        return delta == 0 ? Double.NEGATIVE_INFINITY : ((delta > 0 ? min : max) - start) / delta;
    }

    private static double exit(double start, double delta, double min, double max) {
        return delta == 0 ? Double.POSITIVE_INFINITY : ((delta > 0 ? max : min) - start) / delta;
    }

    public int getTargetsRemaining() {
        return (int) bricks.stream().filter(Brick::isTarget).count();
    }

    public boolean hasWon() {
        return mode == Mode.TARGET_HUNT ? getTargetsRemaining() == 0 : bricks.isEmpty();
    }

    public int getScore() {
        return score;
    }

    public Paddle getPaddle() {
        return paddle;
    }

    public Ball getBall() {
        return ball;
    }

    public List<Brick> getBricks() {
        return bricks;
    }
}
