package edu.farmingdale.csc311capstone.Bomberman;

import edu.farmingdale.csc311capstone.PixelSprites;
import javafx.scene.image.Image;

final class TerrainTiles {
    private static final Image FLOOR = load("tile_floor");
    private static final Image WALL = load("tile_wall");
    private static final Image CRATE = load("tile_crate");
    private TerrainTiles() {}
    private static Image load(String name) {
        return PixelSprites.strip("BombermanArt/" + name + ".png", 32, 32, 1)[0];
    }
    static Image tile(int kind) {
        return switch (kind) {
            case GameMap.WALL -> WALL;
            case GameMap.BLOCK -> CRATE;
            default -> FLOOR;
        };
    }
}
