package edu.farmingdale.csc311capstone.Bomberman;

import edu.farmingdale.csc311capstone.PixelSprites;
import javafx.scene.image.Image;

final class BombSprites {
    private static final Image[] BOMB = PixelSprites.strip("BombermanArt/bomb_flash.png", 32, 32, 2);
    private static final Image[] BLAST = PixelSprites.strip("BombermanArt/explosion_3frame.png", 32, 32, 3);
    private BombSprites() {}
    static Image bomb(double remaining) {
        double ticks = remaining > 1 ? (2 - remaining) * 4 : 4 + (1 - remaining) * 12;
        return BOMB[(int) ticks % 2];
    }
    static Image blast(double remaining, double duration) {
        int frame = (int) ((1 - remaining / duration) * BLAST.length);
        return BLAST[Math.clamp(frame, 0, BLAST.length - 1)];
    }
}
