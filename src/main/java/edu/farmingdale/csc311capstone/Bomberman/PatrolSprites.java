package edu.farmingdale.csc311capstone.Bomberman;

import edu.farmingdale.csc311capstone.PixelSprites;
import javafx.scene.image.Image;

final class PatrolSprites {
    private static final Image[][] FRAMES = {
            load("enemy_mossling"), load("enemy_duskbat"), load("enemy_ember")
    };
    private PatrolSprites() {}
    private static Image[] load(String name) {
        return PixelSprites.strip("BombermanArt/" + name + ".png", 32, 32, 2);
    }
    static Image frame(int level, int step) { return FRAMES[level - 1][step]; }
}
