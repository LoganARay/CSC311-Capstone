package edu.farmingdale.csc311capstone.Bomberman;

import javafx.scene.image.Image;

/** Cached campaign enemy artwork with the existing two-pose animation. */
final class CampaignEnemySprites {
    private static final Image[] ENEMIES = {SpriteArtwork.load("enemies/balloon"),SpriteArtwork.load("enemies/beetle"),SpriteArtwork.load("enemies/fire_ghost")};
    private static final Image[][] FRAMES = loadFrames();
    private CampaignEnemySprites() {}
    private static Image[][] loadFrames() {
        Image[][] frames = new Image[3][2];
        for(int n=0;n<3;n++) {
            frames[n][0]=SpriteArtwork.normalize(ENEMIES[n],0,(int)ENEMIES[n].getWidth(),32,0);
            frames[n][1]=SpriteArtwork.normalize(ENEMIES[n],0,(int)ENEMIES[n].getWidth(),32,1);
        }
        return frames;
    }
    static Image frame(ArenaEnemy.Type type, double time) {
        return FRAMES[type.ordinal()][(int)(time*5)%2];
    }
}
