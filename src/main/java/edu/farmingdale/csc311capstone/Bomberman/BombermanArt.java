package edu.farmingdale.csc311capstone.Bomberman;

import edu.farmingdale.csc311capstone.PixelSprites;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;

final class BombermanArt {
    private static final Image FLOOR = frames("tile_floor", 1)[0];
    private static final Image WALL = frames("tile_wall", 1)[0];
    private static final Image CRATE = frames("tile_crate", 1)[0];
    private static final Image[] PLAYER = frames("player_2frame_walk", 8);
    private static final Image[][] PATROLS = {
            frames("enemy_mossling", 2), frames("enemy_duskbat", 2), frames("enemy_ember", 2)
    };
    private static final Image[] BOMB = frames("bomb_flash", 2);
    private static final Image[] BLAST = frames("explosion_3frame", 3);

    private BombermanArt() {}

    private static Image[] frames(String name, int count) {
        return PixelSprites.strip("BombermanArt/" + name + ".png", 32, 32, count);
    }

    static Image player(KeyCode facing, double time, boolean walking) {
        int direction = switch (facing) {
            case LEFT -> 1;
            case RIGHT -> 2;
            case UP -> 3;
            default -> 0;
        };
        return PLAYER[direction * 2 + (walking ? (int) (time * 12) % 2 : 0)];
    }

    static Image tile(int kind) {
        return switch (kind) {
            case GameMap.WALL -> WALL;
            case GameMap.BLOCK -> CRATE;
            default -> FLOOR;
        };
    }

    static Image patrol(int level, double time) {
        return PATROLS[level - 1][(int) (time * 9) % 2];
    }

    static Image bomb(double remaining) {
        double ticks = remaining > 1 ? (2 - remaining) * 4 : 4 + (1 - remaining) * 12;
        return BOMB[(int) ticks % 2];
    }

    static Image blast(double remaining) {
        int frame = (int) ((1 - remaining / BombermanGame.BLAST_DURATION) * BLAST.length);
        return BLAST[Math.clamp(frame, 0, BLAST.length - 1)];
    }
}
