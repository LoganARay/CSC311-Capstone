package edu.farmingdale.csc311capstone.Bomberman;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class BossRebalanceTest {
    @Test void rushGetsEquipmentButOtherModesKeepTheirStarts(){
        for(var mode:CampaignGame.Mode.values()){
            var g=new CampaignGame(mode);boolean rush=mode==CampaignGame.Mode.BOSS_RUSH;
            assertEquals(rush?3:1,g.capacity());assertEquals(rush?4:1,g.getRange());assertEquals(rush?2:0,g.speed());assertEquals(3,g.lives());assertEquals(rush,g.unlocked(CampaignGame.Upgrade.KICK));
            g.resetGame();assertEquals(rush?3:1,g.capacity());assertEquals(rush?4:1,g.getRange());
        }
    }
    @Test void bossCratesGuaranteeAccessibleBeneficialEquipment(){
        for(var mode:List.of(CampaignGame.Mode.STORY,CampaignGame.Mode.BOSS_RUSH))for(int world=0;world<3;world++){
            var g=new CampaignGame(mode,mode==CampaignGame.Mode.STORY?(world+1)*4:world+1);
            assertTrue(g.hidden().containsValue(CampaignGame.Upgrade.EXTRA_BOMB));
            assertTrue(g.hidden().containsValue(CampaignGame.Upgrade.ACCELERATOR));
            assertEquals(g.getRange()<4,g.hidden().containsValue(CampaignGame.Upgrade.EXPLOSION_EXPANDER));
            if(world==2)assertTrue(g.hidden().containsValue(CampaignGame.Upgrade.REMOTE_CONTROL));
            for(var cell:g.hidden().keySet()){
                assertEquals(GameMap.BLOCK,g.arena().tiles()[cell.row()][cell.column()]);assertFalse(g.boss().occupies(cell.row(),cell.column()));
                assertFalse(GridNavigator.path(g.playerCell(),c->GridNavigator.distance(c,cell)==1,c->g.arena().open(c.row(),c.column())&&!g.boss().occupies(c.row(),c.column())).isEmpty());
            }
        }
    }
    @Test void pickupsWaitForFlamesToClear(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);var hidden=g.hidden().entrySet().stream().findFirst().orElseThrow();var cell=hidden.getKey();
        g.startGame();g.hostileBlast(List.of(cell));g.updateGame(.025);assertFalse(g.upgrades().containsKey(cell));g.updateGame(.45);assertEquals(hidden.getValue(),g.upgrades().get(cell));
    }
    @Test void vulnerabilityAllowsAFullFuseAndRetreatGrace(){
        for(int stage=1;stage<=3;stage++){
            var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH,stage);Boss b=g.boss();
            for(int i=0;i<1500&&b.state()!=Boss.State.VULNERABLE;i++)b.update(.025,g);
            assertEquals(Boss.State.VULNERABLE,b.state());int row=b.row(),col=b.column();double duration=b.vulnerabilityDuration();assertTrue(duration>=BombermanBalance.FUSE+.5);
            b.update(2.1,g);assertEquals(Boss.State.VULNERABLE,b.state());assertEquals(row,b.row());assertEquals(col,b.column());b.update(duration-2.1+.025,g);assertEquals(Boss.State.DISENGAGING,b.state());
            b.update(BombermanBalance.POST_EXPOSURE_GRACE/2,g);assertEquals(Boss.State.DISENGAGING,b.state());
            assertTrue(b.fits(b.row(),b.column(),g));
        }
    }
    @Test void fullFootprintReceivesBombHitsButEmptySpriteCornersDoNotContact(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH,2);Boss b=g.boss();assertTrue(b.occupies(b.row(),b.column()));assertFalse(b.contacts(b.row(),b.column()));assertTrue(b.contacts(b.row()+1,b.column()+1));
    }
    @Test void rushEquipmentAndNewUnlocksCarryAcrossEncounterTransition()throws Exception{
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);g.collect(CampaignGame.Upgrade.REMOTE_CONTROL);g.collect(CampaignGame.Upgrade.EXTRA_BOMB);g.collect(CampaignGame.Upgrade.ACCELERATOR);g.startGame();
        // Progression-only fixture; ordinary combat is checked separately.
        var health=Boss.class.getDeclaredField("health");health.setAccessible(true);health.setInt(g.boss(),0);var exit=ArenaMap.exit();g.getPlayer().setRow(exit.row());g.getPlayer().setColumn(exit.column());g.updateGame(.025);g.startGame();
        assertEquals(2,g.getLevel());assertEquals(4,g.capacity());assertEquals(4,g.getRange());assertEquals(3,g.speed());assertTrue(g.unlocked(CampaignGame.Upgrade.KICK));assertTrue(g.unlocked(CampaignGame.Upgrade.REMOTE_CONTROL));
    }
}
