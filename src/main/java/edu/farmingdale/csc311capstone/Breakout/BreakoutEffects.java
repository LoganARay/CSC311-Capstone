package edu.farmingdale.csc311capstone.Breakout;

import edu.farmingdale.csc311capstone.PixelSprites;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.Image;

import java.util.ArrayList;
import java.util.List;

final class BreakoutEffects extends Canvas {
    private static final double IMPACT_FRAME = 0.055;
    private static final double IMPACT_DURATION = 3 * IMPACT_FRAME;
    private static final Image BACKGROUND = sprite("background_tile", 32, 32);
    private static final Image PADDLE = sprite("paddle", 64, 16);
    private static final Image PADDLE_HIT = sprite("paddle_hit", 64, 16);
    private static final Image[] BALL = frames("ball_2frames", 8, 8, 2);
    private static final Image[] SPARK = frames("impact_spark_3frames", 16, 16, 3);
    private static final Image[][] BRICKS = {
            brickStrip("coral"), brickStrip("blue"), brickStrip("mint"),
            brickStrip("violet"), brickStrip("amber")
    };
    private static final Image EXPAND = sprite("powerup_expand", 16, 16);
    private static final Image SLOW = sprite("powerup_slow", 16, 16);
    private static final Image MULTIBALL = sprite("powerup_multiball", 16, 16);
    private static final Image LIFE = sprite("powerup_life", 16, 16);

    private static final class Impact {
        final double x;
        final double y;
        final Brick brick;
        double age;

        Impact(double x, double y, Brick brick) {
            this.x = x;
            this.y = y;
            this.brick = brick;
        }
    }

    private final List<Impact> impacts = new ArrayList<>();
    private double time;
    private double paddleFlash;

    BreakoutEffects() {
        super(BreakoutGame.FIELD_WIDTH, BreakoutGame.FIELD_HEIGHT);
        setMouseTransparent(true);
        getGraphicsContext2D().setImageSmoothing(false);
    }

    private static Image sprite(String name, int width, int height) {
        return frames(name, width, height, 1)[0];
    }

    private static Image[] brickStrip(String color) {
        return frames("brick_" + color + "_3frames", 32, 16, 3);
    }

    private static Image[] frames(String name, int width, int height, int count) {
        return PixelSprites.strip("BreakoutArt/" + name + ".png", width, height, count);
    }

    private static Image[] brickArt(Brick brick, boolean targetHunt) {
        int row = (int) ((brick.getY() - 30) / 24);
        int column = (int) ((brick.getX() - 17.5) / 65);
        return BRICKS[brick.isTarget() ? 4 : Math.floorMod(row + column, targetHunt ? 4 : BRICKS.length)];
    }

    void impact(double x, double y, Brick brick) {
        if (brick == null) paddleFlash = 0.10;
        if (impacts.size() == 24) impacts.removeFirst();
        impacts.add(new Impact(x, y, brick));
    }

    boolean hasImpacts() {
        return !impacts.isEmpty();
    }

    void render(BreakoutGame game, double elapsed, boolean running, boolean targetHunt) {
        var graphics = getGraphicsContext2D();
        graphics.clearRect(0, 0, getWidth(), getHeight());
        time += elapsed;
        paddleFlash = Math.max(0, paddleFlash - elapsed);
        for (int y = 0; y < getHeight(); y += 32) {
            for (int x = 0; x < getWidth(); x += 32) graphics.drawImage(BACKGROUND, x, y);
        }
        for (Brick brick : game.getBricks()) {
            graphics.drawImage(brickArt(brick, targetHunt)[brick.isCracked() ? 1 : 0], brick.getX(), brick.getY(), brick.getWidth(), brick.getHeight());
        }
        Paddle paddle = game.getPaddle();
        graphics.drawImage(paddleFlash > 0 ? PADDLE_HIT : PADDLE, paddle.getX(), paddle.getY(),
                paddle.getWidth(), paddle.getHeight());
        Image ballFrame = BALL[running ? (int) (time * 9) % BALL.length : 0];
        for (Ball active : game.getBalls()) graphics.drawImage(ballFrame,
                active.getX() - active.getRadius(), active.getY() - active.getRadius(),active.getRadius()*2,active.getRadius()*2);
        for (var drop : game.getDrops()) {
            Image pickup = switch (drop.type) {
                case WIDE -> EXPAND;
                case SLOW -> SLOW;
                case LIFE -> LIFE;
                case MULTIBALL -> MULTIBALL;
            };
            graphics.drawImage(pickup, drop.x - 9, drop.y - 9, 18, 18);
        }
        for (var iterator = impacts.iterator(); iterator.hasNext();) {
            Impact impact = iterator.next();
            if (impact.age >= IMPACT_DURATION) {
                iterator.remove();
                continue;
            }
            int frame = (int) (impact.age / IMPACT_FRAME);
            if (impact.brick != null && !game.getBricks().contains(impact.brick)) {
                Brick brick = impact.brick;
                graphics.drawImage(brickArt(brick, targetHunt)[frame == 0 ? 1 : 2],
                        brick.getX(), brick.getY(), brick.getWidth(), brick.getHeight());
            }
            graphics.drawImage(SPARK[frame], impact.x - 8, impact.y - 8);
            impact.age += elapsed;
        }
    }

    void clear() {
        impacts.clear();
        paddleFlash = 0;
        time = 0;
    }

}
