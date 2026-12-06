package edu.farmingdale.csc311capstone.SpaceInvaders.graphics;

import javafx.scene.paint.Color;

/** The game's pictures, loaded once from the SpaceInvadersGraphics folder, and how big they're drawn. */
public final class Sprites {
    private Sprites() {
    }

    // The aliens' colors (their pictures are recolored to these)
    public static final Color SQUID = Color.MAGENTA;
    public static final Color CRAB = Color.CYAN;
    public static final Color OCTOPUS = Color.LIMEGREEN;

    /** The player ship's picture (from SpaceInvadersGraphics), or null if it's missing: then a plain arrow is drawn. */
    public static final javafx.scene.image.Image PLAYER_SHIP = loadImage("player_ship.png");
    /** Degrees the ship turns at full lean, and how much narrower it gets, so it looks like it banks. */
    public static final double SHIP_LEAN_ANGLE = 8;
    public static final double SHIP_LEAN_SQUASH = 0.18;
    /** The engine flame pictures, played in a loop under each engine so it looks like it's running. */
    public static final javafx.scene.image.Image[] EXHAUST = {
            loadImage("exhaust_1.png"), loadImage("exhaust_2.png"),
            loadImage("exhaust_3.png"), loadImage("exhaust_4.png")};
    /** How long each flame picture shows, in milliseconds. Lower = faster flicker. */
    public static final int EXHAUST_FRAME_MS = 60;
    /** Where the two engines are on player_ship.png, in pixels from its left edge, and the row the flames start on. */
    public static final double[] EXHAUST_X = {15, 24};
    public static final double EXHAUST_Y = 39;
    /**
     * The ship's bullet for each power stage, in the same order as POWER_LEVELS (0, 50, 90 power...).
     * A stage past the end of this list uses the last one. At full power it fires PLAYER_ROCKET instead.
     */
    public static final javafx.scene.image.Image[] PLAYER_BULLETS = {
            loadImage("player_bullet_default_power.png"), // yellow, from 0 power
            loadImage("player_bullet_stage_2.png"),       // red, from 50 power
            loadImage("player_bullet_stage_1.png")};      // blue, from 90 power
    public static final javafx.scene.image.Image PLAYER_ROCKET = loadImage("player_bullet_max_power.png");
    /** How big each is drawn on screen, in pixels {width, height}. */
    public static final double[] PLAYER_BULLET_SIZE = {8, 31};
    public static final double[] PLAYER_ROCKET_SIZE = {15, 21};
    /** The aliens' pictures: two frames each, swapped back and forth so they look like they're moving. */
    /** Each is recolored to its alien's color (SQUID, CRAB, OCTOPUS above), keeping the picture's light and dark parts. */
    public static final javafx.scene.image.Image[] SQUID_FRAMES = {tint(loadImage("Squid_v1.png"), SQUID), tint(loadImage("Squid_v2.png"), SQUID)};
    public static final javafx.scene.image.Image[] CRAB_FRAMES = {tint(loadImage("Crab_v1.png"), CRAB), tint(loadImage("Crab_v2.png"), CRAB)};
    public static final javafx.scene.image.Image[] OCTOPUS_FRAMES = {tint(loadImage("Octopus_v1.png"), OCTOPUS), tint(loadImage("Octopus_v2.png"), OCTOPUS)};
    /** How many screen pixels each picture pixel takes (keep it a whole number so the pixels stay even). */
    public static final double ALIEN_PIXEL_SCALE = 2;
    /** Item pictures: a small power item (one bullet, tilted up-left or up-right) and a big one (three bullets). */
    public static final javafx.scene.image.Image SMALL_POWER_ITEM = loadImage("small_power_box.png");
    public static final javafx.scene.image.Image BIG_POWER_ITEM = loadImage("big_power_box.png");
    public static final javafx.scene.image.Image POINT_ITEM = loadImage("score_box.png");
    /** The bomb picture: the bomb pickup, and one per bomb in stock on the HUD. */
    public static final javafx.scene.image.Image BOMB_ITEM = loadImage("bomb_stock_art.png");
    /**
     * The beam bomb (linkninja's "Charged Laser Beam"): 7 frames of 64x64 side by side, the beam pointing right.
     * The first 3 frames charge up and the last 4 loop.
     */
    public static final javafx.scene.image.Image LASER_BEAM = loadImage("laser_beam.png");
    /**
     * The barrier bomb (Pipoya's "VFX HEX Shield", 192x192 frames, 9 across): frames 0-11 are the shield forming,
     * 12-26 the shield holding (a loop).
     */
    public static final javafx.scene.image.Image BARRIER_SHIELD = loadImage("barrier_shield.png");
    /** The barrier bursting as it grows over the screen (same art, 480x480 frames, 4 across, 8 frames). */
    public static final javafx.scene.image.Image BARRIER_BURST = loadImage("barrier_burst.png");
    /**
     * Planet Defense's pictures, cut from Comp-3 Interactive's "Invaders From Outerspace" sheet (SpaceInvaders.png,
     * unchanged, saved as classic_sheet.png): the UFO, the cannon, the cannon's shot, the zigzag alien shot (two
     * frames, recolored for each alien type: squid, crab, octopus) and the explosion (two frames).
     */
    public static final javafx.scene.image.Image CLASSIC_SHEET = loadImage("classic_sheet.png");
    public static final javafx.scene.image.Image CLASSIC_UFO = crop(CLASSIC_SHEET, 48, 5, 16, 7);
    public static final javafx.scene.image.Image CLASSIC_CANNON = crop(CLASSIC_SHEET, 68, 4, 9, 10);
    public static final javafx.scene.image.Image CLASSIC_SHOT = crop(CLASSIC_SHEET, 39, 5, 1, 6);
    public static final javafx.scene.image.Image[] CLASSIC_EXPLOSION = {
            crop(CLASSIC_SHEET, 34, 52, 13, 9), crop(CLASSIC_SHEET, 33, 67, 15, 11)};
    public static final javafx.scene.image.Image[][] CLASSIC_ALIEN_SHOTS = {
            {tint(crop(CLASSIC_SHEET, 38, 21, 3, 7), SQUID), tint(crop(CLASSIC_SHEET, 87, 21, 3, 7), SQUID)},
            {tint(crop(CLASSIC_SHEET, 38, 21, 3, 7), CRAB), tint(crop(CLASSIC_SHEET, 87, 21, 3, 7), CRAB)},
            {tint(crop(CLASSIC_SHEET, 38, 21, 3, 7), OCTOPUS), tint(crop(CLASSIC_SHEET, 87, 21, 3, 7), OCTOPUS)}};
    /**
     * The city along the bottom of Planet Defense, the planet being defended: Comp-3 Interactive's
     * SpaceInvaders_BackgroundBuildings.png (a 64x64 skyline, saved unchanged as classic_city.png) and
     * SpaceInvaders_BackgroundFloor.png (64x64, saved unchanged as classic_floor.png).
     */
    public static final javafx.scene.image.Image CLASSIC_CITY = loadImage("classic_city.png");
    public static final javafx.scene.image.Image CLASSIC_FLOOR = loadImage("classic_floor.png");
    /** The sheet's green, for the shields and the ground line. */
    public static final Color CLASSIC_GREEN = Color.rgb(154, 217, 65);

    // Heart picture for each life in the HUD
    public static final javafx.scene.image.Image LIFE_ICON = loadImage("heart_stock_art.png");
    /** Enemy bullet pictures, all on one sheet (FoX71's shot sheet); BULLET_PICTURES says where each one is. */
    public static final javafx.scene.image.Image BULLET_SHEET = loadImage("enemy_bullets.png");
    /** Enemy death animation, played in order (small and tank enemies). */
    public static final javafx.scene.image.Image[] ENEMY_DEATH_FRAMES = {
            loadImage("enemy_death_frame1.png"), loadImage("enemy_death_frame2.png"),
            loadImage("enemy_death_frame3.png"), loadImage("enemy_death_frame4.png")};
    /** How many screen pixels each death animation pixel takes (bigger enemies get a bigger blast). */
    public static final double ENEMY_DEATH_PIXEL_SCALE = 3;
    /** Flak explosion from a rocket kill, played in order. */
    public static final javafx.scene.image.Image[] FLAK_FRAMES = new javafx.scene.image.Image[8];
    static {
        for (int i = 0; i < FLAK_FRAMES.length; i++) {
            FLAK_FRAMES[i] = loadImage("flak_gun_explosion_frame" + (i + 1) + ".png");
        }
    }
    /** How many screen pixels each flak explosion pixel takes (4.8 makes the biggest frame about as wide as FLAK_RADIUS reaches). */
    public static final double FLAK_PIXEL_SCALE = 4.8;
    /** How many screen pixels each item picture pixel takes, and how far a small power item tilts (degrees). */
    public static final double ITEM_PIXEL_SCALE = 1;
    public static final double SMALL_POWER_TILT = 45;
    /** How long each alien frame shows, in milliseconds. */
    public static final int ALIEN_FRAME_MS = 400;


    /**
     * A copy of a picture in another color: each pixel takes the color, as bright as that pixel was
     * compared with the brightest one, so shading stays. Null stays null.
     */
    public static javafx.scene.image.Image tint(javafx.scene.image.Image image, Color color) {
        if (image == null) {
            return null;
        }
        int w = (int) image.getWidth();
        int h = (int) image.getHeight();
        javafx.scene.image.PixelReader in = image.getPixelReader();
        double brightest = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                brightest = Math.max(brightest, in.getColor(x, y).getBrightness());
            }
        }
        javafx.scene.image.WritableImage out = new javafx.scene.image.WritableImage(w, h);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                Color pixel = in.getColor(x, y);
                double shade = brightest == 0 ? 1 : pixel.getBrightness() / brightest;
                out.getPixelWriter().setColor(x, y, Color.color(color.getRed() * shade, color.getGreen() * shade,
                        color.getBlue() * shade, pixel.getOpacity()));
            }
        }
        return out;
    }

    /** One part of a picture (x, y, width, height in its pixels); null stays null. */
    public static javafx.scene.image.Image crop(javafx.scene.image.Image sheet, int x, int y, int w, int h) {
        return sheet == null ? null : new javafx.scene.image.WritableImage(sheet.getPixelReader(), x, y, w, h);
    }

    /** Loads a picture from the SpaceInvadersGraphics folder; null if it isn't there. */
    public static javafx.scene.image.Image loadImage(String name) {
        java.io.InputStream in = Sprites.class.getResourceAsStream(
                "/edu/farmingdale/csc311capstone/SpaceInvadersGraphics/" + name);
        return in == null ? null : new javafx.scene.image.Image(in);
    }
}
