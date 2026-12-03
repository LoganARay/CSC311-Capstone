package edu.farmingdale.csc311capstone.Bomberman;
import org.junit.jupiter.api.Test;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class SpriteIntegrationTest {
    @org.junit.jupiter.api.BeforeAll static void initializeGraphics(){javafx.application.Platform.startup(()->{});}
    @org.junit.jupiter.api.AfterAll static void shutdownGraphics(){javafx.application.Platform.exit();}
    @Test void allNineCachedFramesHaveOneFootBaselineAndTransparentMargins(){
        Set<Integer> hashes=new HashSet<>();
        for(int i=0;i<9;i++){
            boolean walking=i>=3;double time=walking?(i-3+.1)/9:(i+.1)/4;
            Image frame=CampaignArt.player(KeyCode.RIGHT,time,walking,false,false,false);assertEquals(32,frame.getWidth());assertEquals(48,frame.getHeight());
            assertSame(frame,CampaignArt.player(KeyCode.RIGHT,time,walking,false,false,false));int feet=-1,hash=1;
            for(int y=0;y<48;y++)for(int x=0;x<32;x++){int pixel=frame.getPixelReader().getArgb(x,y);hash=31*hash+pixel;if((pixel>>>24)>0)feet=Math.max(feet,y);if(x==0||x==31||y==0||y==47)assertEquals(0,pixel>>>24);}
            assertEquals(45,feet);hashes.add(hash);
        }
        assertEquals(9,hashes.size());
    }
    @Test void leftFacingMirrorsWithoutResamplingOrChangingAlignment(){
        var right=CampaignArt.player(KeyCode.RIGHT,0,false,false,false,false);var left=CampaignArt.player(KeyCode.LEFT,0,false,false,false,false);
        for(int y=0;y<48;y++)for(int x=0;x<32;x++)assertEquals(right.getPixelReader().getArgb(x,y),left.getPixelReader().getArgb(31-x,y));
    }
    @Test void idleAndWalkingLoopsUseOnlyTheirSuppliedFrames(){
        Set<Integer> idle=new HashSet<>(),walk=new HashSet<>();for(int i=0;i<100;i++){idle.add(CampaignArt.playerFrameIndex(i*.025,false));walk.add(CampaignArt.playerFrameIndex(i*.025,true));}
        assertEquals(Set.of(0,1,2),idle);assertEquals(Set.of(3,4,5,6,7,8),walk);
    }
    @Test void arenaMaterialsAreDistinctCachedAlignedTiles(){
        for(int world=0;world<3;world++){
            Set<Integer> hashes=new HashSet<>();
            for(int kind=0;kind<4;kind++){
                Image tile=kind==3?CampaignArt.tile(world,GameMap.WALL,0,1):CampaignArt.tile(world,kind,2,2);
                assertEquals(32,tile.getWidth());assertEquals(32,tile.getHeight());int hash=1;
                for(int y=0;y<32;y++)for(int x=0;x<32;x++){int pixel=tile.getPixelReader().getArgb(x,y);assertEquals(255,pixel>>>24);hash=31*hash+pixel;}
                hashes.add(hash);
            }
            assertEquals(4,hashes.size());assertSame(CampaignArt.tile(world,GameMap.WALL,0,1),CampaignArt.tile(world,GameMap.WALL,0,2));
            assertNotSame(CampaignArt.tile(world,GameMap.WALL,0,1),CampaignArt.tile(world,GameMap.WALL,2,2));
        }
    }
}
