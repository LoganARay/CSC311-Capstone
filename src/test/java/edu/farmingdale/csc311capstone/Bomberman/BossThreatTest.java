package edu.farmingdale.csc311capstone.Bomberman;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class BossThreatTest {
    @Test void bossPhasesUnlockDistinctAttacksAndHaveFairTimings(){
        for(Boss b:List.of(new CrabBoss(),new BalloonBoss(),new GhostBoss())){
            assertEquals(b instanceof CrabBoss?8:b instanceof BalloonBoss?10:14,b.maximumHealth);
            for(Boss.Attack a:Boss.Attack.values()){var t=BombermanBalance.timing(a);assertTrue(t.warning()>=.9);assertTrue(t.recovery()>.3);}
            var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);int previous=b.phase();
            for(int i=0;i<b.maximumHealth-1;i++){
                boolean hit=false;
                for(int guard=0;guard<1000&&!hit;guard++){
                    hit=b.receiveExplosion(i+1,g);
                    if(!hit)b.update(.025,g);
                }
                assertTrue(hit);assertTrue(b.phase()>=previous);previous=b.phase();
            }
            assertEquals(b instanceof CrabBoss?2:b instanceof BalloonBoss?3:4,b.phase());
        }
    }
    @Test void distinctBombsRespectCooldownAndEachExplosionHitsOnlyOnce(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);Boss b=g.boss();
        for(int i=0;i<1000&&b.state()!=Boss.State.VULNERABLE;i++)b.update(.025,g);
        assertTrue(b.receiveExplosion(101,g));int hp=b.health();assertFalse(b.receiveExplosion(102,g));assertEquals(hp,b.health());
        b.update(1.975,g);assertFalse(b.receiveExplosion(103,g));b.update(.05,g);
        assertFalse(b.receiveExplosion(101,g));assertTrue(b.receiveExplosion(103,g));assertEquals(hp-1,b.health());
    }
    @Test void weightedSelectionDoesNotRepeatAndEveryAttackTelegraphs(){
        for(int stage=1;stage<=3;stage++){
            var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH,stage);Boss b=g.boss();Boss.Attack previous=null;Set<Boss.Attack> seen=EnumSet.noneOf(Boss.Attack.class);
            for(int cycle=0;cycle<14;cycle++){
                for(int i=0;i<1000&&b.state()!=Boss.State.TELEGRAPHING;i++)b.update(.025,g);
                assertEquals(Boss.State.TELEGRAPHING,b.state());assertNotEquals(previous,b.attack());previous=b.attack();seen.add(previous);assertTrue(b.clockRemaining()>=.89);
                for(int i=0;i<1000&&b.state()!=Boss.State.MOVING;i++)b.update(.025,g);
            }
            assertTrue(seen.size()>=2);
        }
    }
    @Test void pursuitMovesTowardPlayerWithoutRowSnapping(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH,2);Boss b=g.boss();int r=b.row(),c=b.column();g.getPlayer().setRow(3);g.getPlayer().setColumn(3);b.update(.25,g);
        assertTrue(Math.abs(b.row()-r)+Math.abs(b.column()-c)<=1);assertFalse(b.row()==r&&b.column()==c);
    }
}
