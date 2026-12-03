package edu.farmingdale.csc311capstone.Pong;

import static edu.farmingdale.csc311capstone.PixelDisplay.steppedBox;
import static edu.farmingdale.csc311capstone.Pong.PongConfig.*;

import edu.farmingdale.csc311capstone.PixelDisplay;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.text.TextAlignment;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Draws the cabinet court in logical match coordinates without moving gameplay objects. */
final class PongRenderer {
    private static final Color MATTE = Color.web("#100921");
    private static final Color FIELD = Color.web("#0c1028");
    private static final Color GRID = Color.web("#231a40");
    private static final Color RAIL = Color.web("#43286c");
    private static final Color CYAN = Color.web("#67f7e5");
    private static final Color PINK = Color.web("#ff83d6");
    private static final Color DIM_CYAN = Color.web("#22545f");
    private static final Color DIM_PINK = Color.web("#57305d");
    private static final Color NET = Color.web("#584170");
    private static final Image LEFT_PADDLE = PixelDisplay.sprite("PongGraphics/paddle-cyan.png");
    private static final Image RIGHT_PADDLE = PixelDisplay.sprite("PongGraphics/paddle-pink.png");
    private static final Image BALL = PixelDisplay.sprite("PongGraphics/ball.png");
    private static final double TRAIL_SECONDS = .15;
    private static final double SPARK_SECONDS = .32;

    private record Dot(double x, double y, double birth) {}

    private static class Particle {
        double x, y, life = SPARK_SECONDS;
        final double vx, vy;
        final Color color;

        Particle(double x, double y, Color color, Random random) {
            this.x = x;
            this.y = y;
            this.color = color;
            vx = (random.nextDouble() - .5) * 260;
            vy = (random.nextDouble() - .5) * 260;
        }
    }

    private final Canvas canvas;
    private final ArrayDeque<Dot> trail = new ArrayDeque<>();
    private final List<Particle> particles = new ArrayList<>();
    private final Random random = new Random(311);
    private double flash, trailTime;

    PongRenderer(Canvas canvas) {
        this.canvas = canvas;
    }

    void clear() {
        trail.clear();
        particles.clear();
        flash = 0;
        trailTime = 0;
    }

    void effect(PongMechanics.Event event, PongMechanics model) {
        if (event == PongMechanics.Event.SCORE) {
            flash = .28;
            trail.clear();
        }
        if (event == PongMechanics.Event.PADDLE || event == PongMechanics.Event.WALL) {
            Color color = event == PongMechanics.Event.WALL
                    ? Color.web("#bc9bff") : model.getBallX() < WIDTH / 2 ? CYAN : PINK;
            for (int i = 0; i < 12 && particles.size() < 96; i++)
                particles.add(new Particle(model.getBallX(), model.getBallY(), color, random));
        }
    }

    void draw(PongMechanics model, double time, double dt, boolean menu) {
        GraphicsContext g = canvas.getGraphicsContext2D();
        double w = canvas.getWidth(), h = canvas.getHeight();
        if (w <= 0 || h <= 0) return;
        g.setImageSmoothing(false);
        g.setFill(MATTE);
        g.fillRect(0, 0, w, h);

        double fit = Math.min(w / WIDTH, h / HEIGHT);
        // At larger sizes each four-unit court mark maps to a whole number of pixels.
        double scale = fit >= 1 ? Math.floor(fit * 4) / 4 : fit;
        g.save();
        g.translate(Math.floor((w - WIDTH * scale) / 2), Math.floor((h - HEIGHT * scale) / 2));
        g.scale(scale, scale);
        g.beginPath();
        g.rect(0, 0, WIDTH, HEIGHT);
        g.clip();
        drawCourt(g);

        boolean paused = !menu && model.getState() == PongMechanics.State.PAUSED;
        double bx = menu ? WIDTH / 2 + Math.sin(time * .9) * 333 : model.getBallX();
        double by = menu ? HEIGHT / 2 + Math.sin(time * 1.7) * 154 : model.getBallY();
        if (!paused) {
            trailTime += dt;
            while (!trail.isEmpty() && trailTime - trail.getFirst().birth() > TRAIL_SECONDS)
                trail.removeFirst();
            if (menu || model.getState() == PongMechanics.State.PLAYING) {
                if (trail.isEmpty() || trailTime - trail.getLast().birth() >= 1.0 / 75)
                    trail.addLast(new Dot(bx, by, trailTime));
            }
        }
        for (Dot point : trail) {
            double age = 1 - (trailTime - point.birth()) / TRAIL_SECONDS;
            double size = 4 + 4 * Math.round(age);
            g.setFill(Color.color(CYAN.getRed(), CYAN.getGreen(), CYAN.getBlue(), .23 * age));
            g.fillRect(snap(point.x()) - size / 2, snap(point.y()) - size / 2, size, size);
        }
        paddle(g, LEFT_X, menu ? 196 + Math.sin(time) * 110 : model.getLeftY(), LEFT_PADDLE, DIM_CYAN);
        paddle(g, RIGHT_X, menu ? 196 + Math.sin(time + .8) * 110 : model.getRightY(), RIGHT_PADDLE, DIM_PINK);
        double x = snap(bx), y = snap(by);
        steppedBox(g, x - 12, y - 12, 24, 24, 4, Color.web("#6dfff12b"));
        g.drawImage(BALL, x - BALL_RADIUS, y - BALL_RADIUS, 2 * BALL_RADIUS, 2 * BALL_RADIUS);

        particles.removeIf(p -> p.life <= 0);
        for (Particle p : particles) {
            if (!paused) {
                p.life = Math.max(0, p.life - dt);
                p.x += p.vx * dt;
                p.y += p.vy * dt;
            }
            g.setFill(p.color.deriveColor(0, 1, 1, p.life / SPARK_SECONDS));
            double size = p.life > .16 ? 4 : 2;
            g.fillRect(snap(p.x), snap(p.y), size, size);
        }
        if (flash > 0) {
            g.setFill(Color.rgb(152, 117, 255, flash * .29));
            g.fillRect(0, 0, WIDTH, HEIGHT);
            if (!paused) flash = Math.max(0, flash - dt);
        }
        g.restore();

        PixelDisplay.glass(g, w, h);
        if (!menu && model.getState() == PongMechanics.State.READY) countdown(g, w, h, model);
    }

    private void drawCourt(GraphicsContext g) {
        steppedBox(g, 0, 0, WIDTH, HEIGHT, 8, RAIL);
        steppedBox(g, 2, 2, WIDTH - 4, HEIGHT - 4, 8, FIELD);
        g.setFill(GRID);
        for (int x = 40; x < WIDTH; x += 40) g.fillRect(x, 4, 2, HEIGHT - 8);
        for (int y = 40; y < HEIGHT; y += 40) g.fillRect(4, y, WIDTH - 8, 2);
        g.setFill(NET);
        for (int y = 20; y < HEIGHT - 20; y += 20) g.fillRect(WIDTH / 2 - 2, y, 4, 8);

        rail(g, 0, DIM_CYAN, CYAN);
        rail(g, WIDTH - 12, DIM_PINK, PINK);
        for (int i = 0; i < 4; i++) {
            int offset = i * 8;
            g.setFill(DIM_CYAN);
            g.fillRect(20 + offset, 20 + offset, 8, 2);
            g.fillRect(20 + offset, HEIGHT - 22 - offset, 8, 2);
            g.setFill(DIM_PINK);
            g.fillRect(WIDTH - 28 - offset, 20 + offset, 8, 2);
            g.fillRect(WIDTH - 28 - offset, HEIGHT - 22 - offset, 8, 2);
        }
        g.setFill(RAIL);
        for (int i = 0; i < 5; i++) {
            double x = WIDTH / 2 - 22 + i * 10;
            g.fillRect(x, 0, 4, 8);
            g.fillRect(x, HEIGHT - 8, 4, 8);
        }
    }

    private void rail(GraphicsContext g, double x, Color dark, Color light) {
        g.setFill(dark);
        g.fillRect(x + 2, 16, 6, HEIGHT - 32);
        for (int y = 40; y < HEIGHT; y += 40) g.fillRect(x, y - 2, 12, 4);
        g.setFill(light);
        g.fillRect(x + 2, 16, 4, 20);
        g.fillRect(x + 2, HEIGHT - 36, 4, 20);
    }

    private void countdown(GraphicsContext g, double w, double h, PongMechanics model) {
        double x = Math.floor(w / 2), y = Math.floor(h / 2);
        steppedBox(g, x - 91, y - 55, 182, 110, 6, CYAN);
        steppedBox(g, x - 89, y - 53, 178, 106, 5, FIELD);
        g.setTextAlign(TextAlignment.CENTER);
        g.setFill(CYAN);
        g.setFont(PixelDisplay.font(40));
        g.fillText(String.valueOf((int) Math.ceil(model.getReadySeconds())), x, y + 8);
        g.setFont(PixelDisplay.font(10));
        g.fillText("GET READY", x, y + 35);
    }

    private void paddle(GraphicsContext g, double x, double y, Image image, Color dark) {
        x = snap(x);
        y = snap(y);
        steppedBox(g, x - 4, y - 2, PADDLE_WIDTH + 8, PADDLE_HEIGHT + 4, 4, dark);
        g.drawImage(image, x, y, PADDLE_WIDTH, PADDLE_HEIGHT);
    }

    private static double snap(double value) {
        return Math.round(value / 2) * 2;
    }
}
