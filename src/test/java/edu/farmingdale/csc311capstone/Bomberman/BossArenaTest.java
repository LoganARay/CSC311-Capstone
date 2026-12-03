package edu.farmingdale.csc311capstone.Bomberman;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class BossArenaTest {
    @Test void arenasRetainCoverAndBossesHaveValidSmallerFootprints(){
        for(int stage=1;stage<=3;stage++){
            var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH,stage);Boss b=g.boss();assertEquals(stage==3?4:3,b.size);assertTrue(b.fits(b.row(),b.column(),g));assertTrue(g.arena().countBlocks()>0);
            long pillars=g.interiorCells().stream().filter(c->g.arena().tiles()[c.row()][c.column()]==GameMap.WALL).count();assertTrue(pillars>0);
            g.getPlayer().setRow(b.row());g.getPlayer().setColumn(b.column());assertTrue(b.fits(b.row(),b.column(),g),"Player occupancy must not block contact attacks");
            assertFalse(b.fits(0,0,g));
        }
    }
    @Test void summonsAreUniqueLimitedAndDoNotAwardFarmableScore(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH,3);g.startGame();for(int i=0;i<20;i++)g.summonGhosts();
        assertTrue(g.enemies().size()<=3);assertEquals(g.enemies().size(),g.enemies().stream().map(e->new Boss.Cell(e.row,e.column)).distinct().count());
        assertTrue(g.enemies().stream().allMatch(e->e.summoned));
    }
    @Test void attacksLeaveReachableSpace(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH,3);g.startGame();
        var pattern=g.fairPattern(g.interiorCells());
        assertTrue(pattern.contains(g.playerCell()),"The escape route must not make camping immune");
        var route=GridNavigator.path(g.playerCell(),c->GridNavigator.distance(c,g.playerCell())>=3&&!pattern.contains(c),c->g.walkable(c.row(),c.column()));assertFalse(route.isEmpty());
        var bombs=g.strategicBombCells(4);assertTrue(bombs.size()<=4);assertTrue(bombs.stream().noneMatch(g.playerCell()::equals));
    }
    @Test void pathfindingRoutesAroundPillarsAndChainsPropagateDanger(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);var path=GridNavigator.path(new Boss.Cell(1,1),c->c.equals(new Boss.Cell(3,3)),c->g.walkable(c.row(),c.column()));assertFalse(path.isEmpty());assertFalse(path.contains(new Boss.Cell(2,2)));
        g.collect(CampaignGame.Upgrade.EXTRA_BOMB);g.collect(CampaignGame.Upgrade.EXPLOSION_EXPANDER);g.startGame();g.placeBomb();g.updateGame(.5);g.movePlayer(0,1);g.placeBomb();
        assertEquals(1.5,g.danger().impact(1,3),.03);
    }
}
