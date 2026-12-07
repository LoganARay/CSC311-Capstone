package edu.farmingdale.csc311capstone.MoleMiner;

import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;

/**
 * Mole Miner's pictures, all from other artists (see CREDITS.md):
 * <ul>
 *   <li>The miner and the surface house: dkproductions' "16Bit Miner Animated Character"
 *       (Miner_AllAnimations_SpriteSheet.png and Miner16Bit_WorldTiles_01.png, unchanged, renamed).</li>
 *   <li>The mole, the ghost, the poof cloud, the rock, the rock breaking, the radish and the sky: the
 *       "Bunji Cottontale" pack (CC0). The ghost and the rock's tile sheet came as Aseprite files and were
 *       converted to PNG with their pixels unchanged.</li>
 * </ul>
 * The miner is drawn lighter than his picture (MINER_BRIGHTEN) so he shows up in the black tunnels.
 * The dirt layers and the tunnels are plain colored shapes drawn in code.
 */
public final class MoleMinerArt {
    private MoleMinerArt() { }

    public static final Image MINER_SHEET = load("miner_sheet.png");
    /** The miner's animations: rows of 16x16 frames in the sheet, all facing right. */
    public static final Image[] MINER_WALK = row(MINER_SHEET, 0, 6);
    public static final Image[] MINER_UP = row(MINER_SHEET, 5, 4);        // the climbing frames, for going up
    public static final Image[] MINER_SWING = row(MINER_SHEET, 2, 6);     // mining right: digging sideways and pumping
    public static final Image[] MINER_DOWN = row(MINER_SHEET, 3, 6);      // mining down: digging down
    public static final Image[] MINER_IDLE = row(MINER_SHEET, 4, 12);
    public static final Image[] MINER_DEATH = row(MINER_SHEET, 6, 5);

    public static final Image WORLD_TILES = load("miner_world_tiles.png");
    public static final Image HOUSE = crop(WORLD_TILES, 96, 96, 32, 32);

    public static final Image MOLE_SHEET = load("mole_walk.png");
    /** The mole's walk, 4 frames of 21x14, facing right. */
    public static final Image[] MOLE_WALK = strip(MOLE_SHEET, 4);
    public static final Image MOLE_FLAT = load("mole_flat.png");        // squashed under a rock
    public static final Image GHOST_SHEET = load("ghost.png");
    /** The ghost: a calm frame and an angry one (20x20, facing left). */
    public static final Image[] GHOST = strip(GHOST_SHEET, 2);
    public static final Image POOF_SHEET = load("poof.png");
    public static final Image[] POOF = strip(POOF_SHEET, 5);
    public static final Image BREAK_SHEET = load("rock_break.png");
    public static final Image[] ROCK_BREAK = strip(BREAK_SHEET, 6);
    public static final Image TILE_SHEET = load("tile_honey.png");
    public static final Image ROCK = crop(TILE_SHEET, 96, 0, 16, 16);
    public static final Image RADISH = load("radish.png");
    public static final Image SKY = load("sky.png");

    /** Loads a picture from the MoleMinerGraphics folder; null if it isn't there. */
    public static Image load(String name) {
        java.io.InputStream in = MoleMinerArt.class.getResourceAsStream(
                "/edu/farmingdale/csc311capstone/MoleMinerGraphics/" + name);
        return in == null ? null : new Image(in);
    }

    public static Image crop(Image sheet, int x, int y, int w, int h) {
        if (sheet == null) {
            return null;
        }
        return new WritableImage(sheet.getPixelReader(), x, y, w, h);
    }

    /** One row of the miner sheet, brightened (see MINER_BRIGHTEN). */
    private static Image[] row(Image sheet, int row, int count) {
        Image[] frames = new Image[count];
        for (int i = 0; i < count; i++) {
            frames[i] = brighten(crop(sheet, i * 16, row * 16, 16, 16), MINER_BRIGHTEN);
        }
        return frames;
    }

    /**
     * The miner's picture is dark grey, which almost disappears in the black tunnels, so the game lightens
     * it: each color moves this fraction of the way to white.
     */
    public static final double MINER_BRIGHTEN = 0.4;

    private static Image brighten(Image img, double amount) {
        if (img == null) {
            return null;
        }
        int w = (int) img.getWidth(), h = (int) img.getHeight();
        WritableImage out = new WritableImage(w, h);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = img.getPixelReader().getArgb(x, y);
                int a = argb >>> 24;
                int r = (argb >> 16) & 255, gr = (argb >> 8) & 255, b = argb & 255;
                r += (int) ((255 - r) * amount);
                gr += (int) ((255 - gr) * amount);
                b += (int) ((255 - b) * amount);
                out.getPixelWriter().setArgb(x, y, (a << 24) | (r << 16) | (gr << 8) | b);
            }
        }
        return out;
    }

    private static Image[] strip(Image sheet, int count) {
        Image[] frames = new Image[count];
        if (sheet == null) {
            return frames;
        }
        int w = (int) sheet.getWidth() / count;
        for (int i = 0; i < count; i++) {
            frames[i] = crop(sheet, i * w, 0, w, (int) sheet.getHeight());
        }
        return frames;
    }
}
