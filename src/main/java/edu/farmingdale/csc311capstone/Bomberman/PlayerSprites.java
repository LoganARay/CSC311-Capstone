package edu.farmingdale.csc311capstone.Bomberman;

import edu.farmingdale.csc311capstone.PixelSprites;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;

/** Native sprite frames; animation timing belongs to the renderer. */
final class PlayerSprites {
    private static final Image[] FRAMES = PixelSprites.strip("BombermanArt/player_2frame_walk.png", 32, 32, 8);
    private PlayerSprites() {}
    static Image frame(KeyCode facing, int step) {
        int direction = switch (facing) {
            case LEFT -> 1;
            case RIGHT -> 2;
            case UP -> 3;
            default -> 0;
        };
        if (step < 0 || step > 1) throw new IllegalArgumentException("Walk step must be 0 or 1");
        return FRAMES[direction * 2 + step];
    }
}
