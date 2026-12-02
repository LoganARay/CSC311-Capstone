package edu.farmingdale.csc311capstone.Bomberman;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ArenaVisualTest {
    @Test void regularStagesKeepAllThirtyClassicPillars(){
        for(int stage=1;stage<=12;stage++)if(stage%4!=0){
            var g=new CampaignGame(CampaignGame.Mode.STORY,stage);int count=0;
            for(int r=1;r<ArenaMap.ROWS-1;r++)for(int c=1;c<ArenaMap.COLUMNS-1;c++)if(g.arena().tiles()[r][c]==GameMap.WALL){assertEquals(0,r%2);assertEquals(0,c%2);count++;}
            assertEquals(30,count);for(int r=2;r<ArenaMap.ROWS-1;r+=2){int rowCount=0;for(int c=1;c<ArenaMap.COLUMNS-1;c++)if(g.arena().tiles()[r][c]==GameMap.WALL)rowCount++;assertEquals(6,rowCount);}
        }
    }
    @Test void bossesRetainMorePillarsWithoutBlockingTheirFootprints(){
        for(int stage=1;stage<=3;stage++){
            var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH,stage);long count=g.interiorCells().stream().filter(c->g.arena().tiles()[c.row()][c.column()]==GameMap.WALL).count();
            assertEquals(stage==3?20:24,count);assertTrue(g.boss().fits(g.boss().row(),g.boss().column(),g));
            assertFalse(GridNavigator.path(g.playerCell(),ArenaMap.exit()::equals,c->g.arena().tiles()[c.row()][c.column()]!=GameMap.WALL).isEmpty());
        }
    }
}
