package edu.farmingdale.csc311capstone.Bomberman;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class OverhaulRegressionTest {
    @Test void remoteControlsNeverDirectlyDetonateHostileBombs(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);g.collect(CampaignGame.Upgrade.REMOTE_CONTROL);g.startGame();g.placeBomb();g.hostileBomb(1,9);g.movePlayer(0,1);g.movePlayer(0,1);g.detonateRemote();
        assertEquals(1,g.getBombs().size());assertTrue(g.hostile(g.getBombs().getFirst()));
    }
    @Test void remoteBombsRemainChainReactive(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);g.collect(CampaignGame.Upgrade.REMOTE_CONTROL);g.startGame();g.placeBomb();g.hostileBomb(1,2);g.detonateRemote();assertTrue(g.getBombs().isEmpty());
    }
    @Test void maximumExplosionDoesNotPierceCover(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);g.collect(CampaignGame.Upgrade.MAXIMUM_EXPLOSION);g.startGame();g.arena().tiles()[1][4]=GameMap.BLOCK;g.arena().tiles()[1][5]=GameMap.BLOCK;g.placeBomb();
        var cells=g.explosionCells(g.getBombs().getFirst());assertTrue(cells.contains(new Boss.Cell(1,4)));assertFalse(cells.contains(new Boss.Cell(1,5)));assertFalse(cells.contains(new Boss.Cell(0,1)));
    }
    @Test void dangerCacheAgesWithoutRecomputing(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);g.startGame();g.placeBomb();var danger=g.danger();double before=danger.impact(1,2);g.updateGame(.1);assertEquals(before-.1,danger.impact(1,2),1e-6);
    }
    @Test void movingBombForecastIncludesItsTravel(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);g.collect(CampaignGame.Upgrade.KICK);g.startGame();g.movePlayer(0,1);g.placeBomb();g.movePlayer(0,-1);g.movePlayer(0,1);assertTrue(Double.isFinite(g.danger().impact(1,6)));
    }
    @Test void hazardsHaveBoundedPopulationAndPauseWithTheGame(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);g.startGame();g.schedule(g.interiorCells(),1,.3,"LASER");assertTrue(g.hazards().size()<=BombermanBalance.MAX_HAZARDS);
        g.pauseGame();var copy=List.copyOf(g.hazards());g.updateGame(5);assertEquals(copy,g.hazards());
    }
    @Test void bossSkullsHaveAFiniteEncounterBudget(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH,3);for(int i=0;i<10;i++)g.deploySkulls(g.interiorCells());assertEquals(3,g.upgrades().size());
    }
    @Test void reflectedProgressionFixtureChecksPersistenceNotCombat() throws Exception {
        var g=new CampaignGame(CampaignGame.Mode.STORY);g.collect(CampaignGame.Upgrade.KICK);g.collect(CampaignGame.Upgrade.EXTRA_BOMB);g.collect(CampaignGame.Upgrade.EXPLOSION_EXPANDER);
        var lives=CampaignGame.class.getDeclaredField("lives");lives.setAccessible(true);lives.setInt(g,2);
        var enemies=CampaignGame.class.getDeclaredField("enemies");enemies.setAccessible(true);
        var health=Boss.class.getDeclaredField("health");health.setAccessible(true);
        for(int stage=1;stage<=12;stage++){
            g.startGame();assertEquals(stage,g.getLevel());assertEquals(2,g.lives());assertEquals(2,g.capacity());assertEquals(2,g.getRange());assertTrue(g.unlocked(CampaignGame.Upgrade.KICK));
            ((List<?>)enemies.get(g)).clear();if(g.boss()!=null)health.setInt(g.boss(),0);
            var exit=ArenaMap.exit();g.getPlayer().setRow(exit.row());g.getPlayer().setColumn(exit.column());g.updateGame(.025);assertEquals(stage==12,g.hasWon());
        }
        assertTrue(g.hasWon());g.resetGame();assertEquals(3,g.lives());assertEquals(1,g.capacity());assertEquals(1,g.getRange());assertEquals(0,g.getScore());
    }
    @Test void firstCrateStopAndChainForecastIncludeClearedTerrain(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);g.startGame();g.collect(CampaignGame.Upgrade.MAXIMUM_EXPLOSION);g.collect(CampaignGame.Upgrade.EXTRA_BOMB);
        g.placeBomb();g.movePlayer(0,1);g.placeBomb();g.arena().tiles()[1][3]=GameMap.BLOCK;g.arena().tiles()[1][4]=GameMap.EMPTY;
        assertTrue(Double.isFinite(g.danger().impact(1,4)),"A chained second bomb can reach beyond a crate cleared by the first");
    }
    @Test void enemyMovementDoesNotStackActors(){
        var g=new CampaignGame(CampaignGame.Mode.STORY,11);g.startGame();for(int i=0;i<200;i++){g.updateGame(.025);assertEquals(g.enemies().size(),g.enemies().stream().map(e->new Boss.Cell(e.row,e.column)).distinct().count());}
    }
    @Test void safeRespawnAvoidsCurrentFlamesAndActors(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);g.startGame();g.hostileBlast(List.of(g.playerCell()));var safe=g.safeRespawn();assertTrue(g.enemyWalkable(safe.row(),safe.column(),null));assertTrue(g.danger().safe(safe.row(),safe.column(),0,2));
    }
    @Test void contactCanCostOnlyOneLifePerProtectionWindow(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);g.startGame();g.updateGame(2.1);g.getPlayer().setRow(g.boss().row()+1);g.getPlayer().setColumn(g.boss().column()+1);g.updateGame(.025);assertEquals(2,g.lives());g.updateGame(.1);assertEquals(2,g.lives());
    }
    @Test void realFlamesBeginningBeforeVulnerabilityCanHitOnce() throws Exception {
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);g.startGame();Boss b=g.boss();
        b.state=Boss.State.RECOVERY;var clock=Boss.class.getDeclaredField("clock");clock.setAccessible(true);clock.setDouble(b,2.1);
        g.getPlayer().setRow(b.row()-1);g.getPlayer().setColumn(b.column());g.placeBomb();g.getPlayer().setRow(1);g.getPlayer().setColumn(1);
        int hp=b.health();g.updateGame(2.025);assertEquals(hp,b.health());g.updateGame(.15);assertEquals(hp-1,b.health());g.updateGame(.15);assertEquals(hp-1,b.health());
    }
    @Test void everyAttackPlansAndExecutesWithinTheArena() throws Exception {
        for(Boss.Attack attack:Boss.Attack.values()){
            var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH,attack.ordinal()<=5?1:attack.ordinal()<=11?2:3);g.startGame();Boss b=g.boss();
            var selected=Boss.class.getDeclaredField("attack");selected.setAccessible(true);selected.set(b,attack);
            var warning=new ArrayList<Boss.Cell>();b.plan(g,warning,0);b.attack(g,warning,0);
            for(var c:warning)assertTrue(g.arena().inside(c.row(),c.column()));
            for(var h:g.hazards()){assertTrue(g.arena().open(h.cell().row(),h.cell().column()));assertTrue(h.at()>=g.elapsed());}
            for(var bomb:g.getBombs())assertTrue(g.arena().open(bomb.getRow(),bomb.getColumn()));
            assertTrue(g.hazards().size()<=BombermanBalance.MAX_HAZARDS);
        }
    }
    @Test void skullCursesCoverAllSevenEffectsWithoutChangingPermanentLevels(){
        var g=new CampaignGame(CampaignGame.Mode.STORY);g.collect(CampaignGame.Upgrade.MAXIMUM_EXPLOSION);g.collect(CampaignGame.Upgrade.ACCELERATOR);
        Set<CampaignGame.Skull> seen=EnumSet.noneOf(CampaignGame.Skull.class);
        for(int i=0;i<200;i++){g.collect(CampaignGame.Upgrade.SKULL);seen.add(g.skull());assertEquals(4,g.permanentRange());assertEquals(1,g.speed());assertEquals(3,g.lives());}
        assertEquals(7,seen.size());
    }
    @Test void remoteTriggerDuringFlightDetonatesSafelyOnLanding(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);g.collect(CampaignGame.Upgrade.REMOTE_CONTROL);g.startGame();g.placeBomb();Bomb b=g.getBombs().getFirst();assertTrue(g.throwBomb(b,0,1));g.detonateRemote();assertEquals(1,g.getBombs().size());g.updateGame(.7);assertTrue(g.getBombs().isEmpty());assertFalse(g.blasts().isEmpty());
    }
    @Test void earlyWorldSupplyDoesNotOfferMaximumEquipment(){
        var g=new CampaignGame(CampaignGame.Mode.STORY);for(int i=0;i<3;i++){g.collect(CampaignGame.Upgrade.EXTRA_BOMB);g.collect(CampaignGame.Upgrade.EXPLOSION_EXPANDER);}for(int i=0;i<2;i++)g.collect(CampaignGame.Upgrade.ACCELERATOR);
        assertFalse(g.upgradeWeights().containsKey(CampaignGame.Upgrade.EXTRA_BOMB));assertFalse(g.upgradeWeights().containsKey(CampaignGame.Upgrade.EXPLOSION_EXPANDER));assertFalse(g.upgradeWeights().containsKey(CampaignGame.Upgrade.ACCELERATOR));assertFalse(g.upgradeWeights().containsKey(CampaignGame.Upgrade.MAXIMUM_EXPLOSION));assertEquals(3,g.lives());
    }
}
