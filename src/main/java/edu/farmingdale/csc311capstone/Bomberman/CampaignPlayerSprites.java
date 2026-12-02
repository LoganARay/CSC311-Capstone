package edu.farmingdale.csc311capstone.Bomberman;

import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;

/** Supplied campaign player frames, including hurt, victory and defeat poses. */
final class CampaignPlayerSprites {
    private static final Image[] PLAYER = loadFrames();
    private CampaignPlayerSprites() {}
    private static Image[] loadFrames() {
        Image source=SpriteArtwork.load("player/explorer");
        Image[] frames=new Image[11];
        for(int n=0;n<11;n++) {
            int left=(int)(n*source.getWidth()/11), right=(int)((n+1)*source.getWidth()/11);
            frames[n]=SpriteArtwork.normalize(source,left,right-left,32,0);
        }
        return frames;
    }
    static Image frame(KeyCode facing,double time,boolean walking,boolean defeat,boolean victory,boolean hurt) {
        int direction = switch(facing) { case LEFT -> 1; case RIGHT -> 2; case UP -> 3; default -> 0; };
        int frame = defeat?10:victory?9:hurt?8:direction*2+(walking?(int)(time*10)%2:0);
        return PLAYER[frame];
    }
}
