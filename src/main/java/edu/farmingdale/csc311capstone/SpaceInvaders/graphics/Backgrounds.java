package edu.farmingdale.csc311capstone.SpaceInvaders.graphics;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import static edu.farmingdale.csc311capstone.SpaceInvaders.graphics.Sprites.loadImage;

/** Draws the backgrounds: the main menu's, each stage's scrolling one, and the boss's. */
public final class Backgrounds {
    private Backgrounds() {
    }

    /** How many screen pixels each background pixel takes. */
    public static final double BACKGROUND_PIXEL_SCALE = 3;
    /** How dark the background is made so bullets stand out (0 = as drawn, 1 = black). */
    public static final double BACKGROUND_DIM = 0.3;
    /** Frames per second for the twinkling background stars and passers. */
    public static final double BACKGROUND_FRAME_RATE = 8;
    /**
     * Main menu background (ansimuz's Space Background, old version, CC0): the big red planet side of it,
     * zoomed in. The stars and far planets drift slowly sideways (they repeat seamlessly) and the big
     * planet floats a little.
     */
    public static final javafx.scene.image.Image MENU_BACK = loadImage("menu_bg_back.png");
    public static final javafx.scene.image.Image MENU_STARS = loadImage("menu_bg_stars.png");
    public static final javafx.scene.image.Image MENU_FAR_PLANETS = loadImage("menu_bg_far_planets.png");
    public static final javafx.scene.image.Image MENU_BIG_PLANET = loadImage("menu_bg_big_planet.png");
    public static final double MENU_PIXEL_SCALE = 4;
    public static final double MENU_VIEW_X = 102, MENU_VIEW_Y = 10;    // top-left of the part shown, in picture pixels
    public static final double MENU_BIG_PLANET_X = 128, MENU_BIG_PLANET_Y = 40; // where the big planet sits, in picture pixels
    public static final double MENU_STAR_SPEED = 8, MENU_FAR_SPEED = 3; // screen pixels per second
    /**
     * The boss background (ansimuz's Space Backgrounds 3, "Ring"): the blue ringed planet over purple space,
     * zoomed in, with the planet bobbing slowly up and down. It takes over while the asteroid covers the screen.
     */
    public static final javafx.scene.image.Image RING_BACK = loadImage("bg_ring_back.png");
    public static final javafx.scene.image.Image RING_PLANET = loadImage("bg_ring_planet.png");
    public static final double RING_PIXEL_SCALE = 4;
    public static final double RING_VIEW_X = 100, RING_VIEW_Y = 10; // top-left of the part shown, in picture pixels
    public static final double RING_BOB = 6;                        // screen pixels the planet drifts up and down
    public static final double RING_BOB_TIME = 10;                  // seconds for one slow trip up and back down

    /** Planet Defense's stars: the blue stage's star layer, how big its pixels are, how bright, and how fast it drifts down. */
    public static final javafx.scene.image.Image CLASSIC_STARS = loadImage("bg_blue_stars.png");
    public static final double CLASSIC_STARS_SCALE = 2;
    public static final double CLASSIC_STARS_ALPHA = 0.6;
    public static final double CLASSIC_STARS_SPEED = 6;   // screen pixels per second

    /** Planet Defense's night sky: the dark blue-green of Comp-3 Interactive's pack (the inside of SpaceInvaders_Borders.png). */
    public static final Color CLASSIC_SKY = Color.rgb(0, 43, 64);

    /** Planet Defense's background: the night sky with the blue stage's stars drifting slowly down, repeated to fill the screen. */
    public static void drawStarField(GraphicsContext g) {
        double w = g.getCanvas().getWidth();
        double h = g.getCanvas().getHeight();
        g.setFill(CLASSIC_SKY);
        g.fillRect(0, 0, w, h);
        if (CLASSIC_STARS == null) {
            return;
        }
        double lw = CLASSIC_STARS.getWidth() * CLASSIC_STARS_SCALE;
        double lh = CLASSIC_STARS.getHeight() * CLASSIC_STARS_SCALE;
        double offset = (System.nanoTime() / 1e9 * CLASSIC_STARS_SPEED) % lh;
        g.save();
        g.setImageSmoothing(false); // keeps pixel art sharp
        g.setGlobalAlpha(CLASSIC_STARS_ALPHA);
        for (double y = offset - lh; y < h; y += lh) {
            for (double x = 0; x < w; x += lw) {
                g.drawImage(CLASSIC_STARS, x, y, lw, lh);
            }
        }
        g.restore();
    }

    /** A small right-pointing pixel arrow, as tall as one line of option text. */
    /** The main menu's moving background, under the menu text. */
    public static void drawMenuBackground(GraphicsContext g) {
        if (MENU_BACK == null) {
            return;
        }
        double t = System.nanoTime() / 1e9;
        double sc = MENU_PIXEL_SCALE;
        g.save();
        g.setImageSmoothing(false); // keeps pixel art sharp
        g.drawImage(MENU_BACK, -MENU_VIEW_X * sc, -MENU_VIEW_Y * sc, MENU_BACK.getWidth() * sc, MENU_BACK.getHeight() * sc);
        drawMenuDrift(g, MENU_FAR_PLANETS, t * MENU_FAR_SPEED);
        drawMenuDrift(g, MENU_STARS, t * MENU_STAR_SPEED);
        double floatX = 2 * Math.sin(t * 0.6), floatY = 6 * Math.sin(t * 0.8);
        g.drawImage(MENU_BIG_PLANET, (MENU_BIG_PLANET_X - MENU_VIEW_X) * sc + floatX, (MENU_BIG_PLANET_Y - MENU_VIEW_Y) * sc + floatY,
                MENU_BIG_PLANET.getWidth() * sc, MENU_BIG_PLANET.getHeight() * sc);
        g.restore();
    }

    /** One menu layer moved left by offset pixels, repeated side by side so it never runs out. */
    private static void drawMenuDrift(GraphicsContext g, javafx.scene.image.Image layer, double offset) {
        double lw = layer.getWidth() * MENU_PIXEL_SCALE;
        double lh = layer.getHeight() * MENU_PIXEL_SCALE;
        double start = -MENU_VIEW_X * MENU_PIXEL_SCALE - (offset % lw);
        for (double x = start; x < g.getCanvas().getWidth(); x += lw) {
            g.drawImage(layer, x, -MENU_VIEW_Y * MENU_PIXEL_SCALE, lw, lh);
        }
    }

    /** A stage's scrolling background: back layer, stars, drifting props, then a dim and a dark fade at the top. */
    public static void drawStageBackground(GraphicsContext g, StageBackground bg, double t) {
        if (bg == null) {
            return;
        }
        double w = g.getCanvas().getWidth();
        double h = g.getCanvas().getHeight();
        g.save();
        g.setImageSmoothing(false); // keeps pixel art sharp
        drawScrollingLayer(g, bg.back, t * bg.backSpeed);
        if (bg.stars != null) {
            drawScrollingLayer(g, bg.stars, t * bg.starSpeed);
        }
        // Every time something comes back in at the top it gets a new random spot, on the other half of the screen
        int frame = (int) (t * BACKGROUND_FRAME_RATE);
        for (int i = 0; i < bg.top.length; i++) {
            Object[] star = bg.top[i];
            double scale = (double) star[4];
            double sw = ((javafx.scene.image.Image) star[0]).getWidth() / (int) star[1] * scale;
            double sh = ((javafx.scene.image.Image) star[0]).getHeight() * scale;
            double travelled = (double) star[3] + t * bg.topSpeed;
            long pass = (long) Math.floor(travelled / bg.topLength);
            drawStripFrame(g, star, frame, backgroundSpot(g, 100 + i, pass, sw), travelled - pass * bg.topLength - sh, scale);
        }
        for (int i = 0; i < bg.passers.length; i++) {
            Object[] passer = bg.passers[i];
            double since = t - (double) passer[3];
            if (since >= 0) {
                double scale = (double) passer[6];
                double pw = ((javafx.scene.image.Image) passer[0]).getWidth() / (int) passer[1] * scale;
                double ph = ((javafx.scene.image.Image) passer[0]).getHeight() * scale;
                long pass = (long) Math.floor(since / (double) passer[5]);
                double y = (since - pass * (double) passer[5]) * (double) passer[4];
                drawStripFrame(g, passer, frame, backgroundSpot(g, 200 + i, pass, pw), y - ph, scale);
            }
        }
        for (int i = 0; i < bg.props.length; i++) {
            Object[] prop = bg.props[i];
            javafx.scene.image.Image picture = (javafx.scene.image.Image) prop[0];
            double pw = picture.getWidth() * BACKGROUND_PIXEL_SCALE;
            double ph = picture.getHeight() * BACKGROUND_PIXEL_SCALE;
            double loop = h + ph + 200; // off the bottom, a short gap, then back in at the top
            double travelled = (double) prop[2] + t * (double) prop[3];
            long pass = (long) Math.floor(travelled / loop);
            g.drawImage(picture, backgroundSpot(g, i, pass, pw), travelled - pass * loop - ph, pw, ph);
        }
        g.setFill(Color.color(0, 0, 0, BACKGROUND_DIM));
        g.fillRect(0, 0, w, h);
        g.setFill(new javafx.scene.paint.LinearGradient(0, 0, 0, h / 3, false, javafx.scene.paint.CycleMethod.NO_CYCLE,
                new javafx.scene.paint.Stop(0, Color.color(0, 0, 0, 0.5)), new javafx.scene.paint.Stop(1, Color.TRANSPARENT)));
        g.fillRect(0, 0, w, h / 3);
        g.restore();
    }

    /** The boss background: the purple space, the ringed planet bobbing gently over it, then the same dim as the stages. */
    public static void drawBossBackground(GraphicsContext g, double t) {
        double w = g.getCanvas().getWidth();
        double h = g.getCanvas().getHeight();
        double bob = RING_BOB * Math.sin(2 * Math.PI * t / RING_BOB_TIME);
        double x = -RING_VIEW_X * RING_PIXEL_SCALE;
        double y = -RING_VIEW_Y * RING_PIXEL_SCALE;
        g.save();
        g.setImageSmoothing(false); // keeps pixel art sharp
        g.drawImage(RING_BACK, x, y, RING_BACK.getWidth() * RING_PIXEL_SCALE, RING_BACK.getHeight() * RING_PIXEL_SCALE);
        g.drawImage(RING_PLANET, x, y + Math.round(bob), RING_PLANET.getWidth() * RING_PIXEL_SCALE, RING_PLANET.getHeight() * RING_PIXEL_SCALE);
        g.setFill(Color.color(0, 0, 0, BACKGROUND_DIM));
        g.fillRect(0, 0, w, h);
        g.restore();
    }

    /**
     * One background layer, scaled up and centered across, then its left-right flipped copy under it, repeated
     * top to bottom and moved down by offset pixels.
     */
    private static void drawScrollingLayer(GraphicsContext g, javafx.scene.image.Image layer, double offset) {
        double lw = layer.getWidth() * BACKGROUND_PIXEL_SCALE;
        double lh = layer.getHeight() * BACKGROUND_PIXEL_SCALE;
        double x = (g.getCanvas().getWidth() - lw) / 2;
        for (double y = offset % (2 * lh) - 2 * lh; y < g.getCanvas().getHeight(); y += 2 * lh) {
            g.drawImage(layer, x, y, lw, lh);
            g.drawImage(layer, 0, 0, layer.getWidth(), layer.getHeight(), x + lw, y + lh, -lw, lh); // flipped
        }
    }

    /**
     * Where across the screen a background thing goes on one trip down: a random spot that stays the same
     * for that whole trip, on the left half one trip and the right half the next (which half it starts on
     * depends on the thing, so they don't all bunch up on one side).
     */
    private static double backgroundSpot(GraphicsContext g, int thing, long pass, double width) {
        java.util.Random random = new java.util.Random(thing * 7919L + pass * 104729L);
        double half = Math.max(0, (g.getCanvas().getWidth() - width) / 2);
        boolean right = Math.floorMod(pass + thing, 2) == 1;
        return (right ? half : 0) + random.nextDouble() * half;
    }

    /** One frame of a sprite strip (frames side by side), drawn at x, y and scale, skipped when off screen. */
    private static void drawStripFrame(GraphicsContext g, Object[] sprite, int frame, double x, double y, double scale) {
        javafx.scene.image.Image strip = (javafx.scene.image.Image) sprite[0];
        int frames = (int) sprite[1];
        double fw = strip.getWidth() / frames;
        double fh = strip.getHeight();
        if (y + fh * scale < 0 || y > g.getCanvas().getHeight()) {
            return;
        }
        g.drawImage(strip, (frame % frames) * fw, 0, fw, fh, x, y, fw * scale, fh * scale);
    }
}
