package edu.farmingdale.csc311capstone.Bomberman;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class CampaignGameTest {
    @Test void allModesHaveClassicConnectedMapsAndSafeSpawns(){
        for(var mode:CampaignGame.Mode.values())for(int stage=1;stage<=(mode==CampaignGame.Mode.STORY?12:3);stage++){
            var g=new CampaignGame(mode,stage);var map=g.arena();assertEquals(13,map.getGrid().length);assertEquals(15,map.getGrid()[0].length);
            for(int r=0;r<13;r++)for(int c=0;c<15;c++)if(r==0||c==0||r==12||c==14)assertEquals(GameMap.WALL,map.tiles()[r][c]);
            assertTrue(map.open(1,1));assertTrue(map.open(1,2));assertTrue(map.open(2,1));
            assertFalse(GridNavigator.path(g.playerCell(),c->c.equals(ArenaMap.exit()),c->map.tiles()[c.row()][c.column()]!=GameMap.WALL).isEmpty());
            for(var cell:g.interiorCells())if(map.tiles()[cell.row()][cell.column()]!=GameMap.WALL)
                assertFalse(GridNavigator.path(g.playerCell(),cell::equals,c->map.tiles()[c.row()][c.column()]!=GameMap.WALL).isEmpty());
            assertEquals(g.enemies().size(),g.enemies().stream().map(e->new Boss.Cell(e.row,e.column)).distinct().count());
            for(var e:g.enemies()){assertTrue(map.open(e.row,e.column));assertTrue(GridNavigator.distance(g.playerCell(),new Boss.Cell(e.row,e.column))>=7);}
            if(g.boss()!=null)assertTrue(g.boss().fits(g.boss().row(),g.boss().column(),g));
            else for(int r=2;r<12;r+=2)for(int c=2;c<14;c+=2)assertEquals(GameMap.WALL,map.tiles()[r][c]);
        }
    }
    @Test void exactlySevenPickupsAndThreeLifeCaps(){
        var g=new CampaignGame(CampaignGame.Mode.STORY);assertEquals(7,CampaignGame.Upgrade.values().length);
        for(int i=0;i<20;i++)for(var u:CampaignGame.Upgrade.values())g.collect(u);
        assertEquals(3,g.lives());assertEquals(4,g.capacity());assertEquals(4,g.permanentRange());assertEquals(5,g.speed());
        g.resetGame();assertEquals(3,g.lives());assertEquals(1,g.capacity());assertEquals(1,g.getRange());assertEquals(0,g.speed());assertNull(g.skull());
        for(var u:List.of(CampaignGame.Upgrade.KICK,CampaignGame.Upgrade.REMOTE_CONTROL))assertFalse(g.unlocked(u));
    }
    @Test void weightedDistributionIntroducesAllBenefitsAndHidesThem(){
        Set<CampaignGame.Upgrade> seen=EnumSet.noneOf(CampaignGame.Upgrade.class);
        for(int stage:new int[]{1,2,3,5,6,7,9,10,11}){
            var g=new CampaignGame(CampaignGame.Mode.STORY,stage);assertTrue(g.upgrades().isEmpty());
            assertFalse(g.hidden().isEmpty());seen.addAll(g.hidden().values());
            for(var e:g.hidden().entrySet())assertEquals(GameMap.BLOCK,g.arena().tiles()[e.getKey().row()][e.getKey().column()]);
            if(stage<5){assertFalse(g.upgradeWeights().containsKey(CampaignGame.Upgrade.KICK));assertFalse(g.upgradeWeights().containsKey(CampaignGame.Upgrade.REMOTE_CONTROL));}
            if(stage<9)assertFalse(g.upgradeWeights().containsKey(CampaignGame.Upgrade.MAXIMUM_EXPLOSION));
        }
        assertTrue(seen.containsAll(EnumSet.complementOf(EnumSet.of(CampaignGame.Upgrade.SKULL))));
    }
    @Test void cappedAndUnlockedUpgradesAreExcluded(){
        var g=new CampaignGame(CampaignGame.Mode.STORY,11);for(int i=0;i<12;i++)for(var u:CampaignGame.Upgrade.values())if(u!=CampaignGame.Upgrade.SKULL)g.collect(u);
        assertEquals(Map.of(CampaignGame.Upgrade.SKULL,4),g.upgradeWeights());
    }
    @Test void pauseFreezesAllGameplayTimersAndRemoteBombsWait(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);g.collect(CampaignGame.Upgrade.REMOTE_CONTROL);g.startGame();g.placeBomb();g.updateGame(.3);
        double fuse=g.getBombs().getFirst().getSecondsRemaining();g.pauseGame();double elapsed=g.elapsed();g.updateGame(5);assertEquals(elapsed,g.elapsed());assertEquals(fuse,g.getBombs().getFirst().getSecondsRemaining());
        g.startGame();g.movePlayer(0,1);g.movePlayer(0,1);g.updateGame(.2);assertEquals(1,g.getBombs().size());g.detonateRemote();assertTrue(g.getBombs().isEmpty());assertFalse(g.blasts().isEmpty());
    }
    @Test void kickAndStopPreserveBombOwnershipAndRange(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);g.collect(CampaignGame.Upgrade.KICK);g.startGame();g.movePlayer(0,1);g.placeBomb();Bomb b=g.getBombs().getFirst();g.movePlayer(0,-1);g.movePlayer(0,1);
        assertEquals(3,b.getColumn());assertEquals(2,g.getPlayer().getColumn());g.updateGame(.13);assertEquals(4,b.getColumn());
        g.stopBombs();g.updateGame(.13);assertEquals(4,b.getColumn());assertFalse(g.hostile(b));assertEquals(4,g.motion(b).range);
    }
    @Test void bossBombTransportCrossesPillarsAndNeverLandsOutside(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);g.startGame();g.movePlayer(0,1);g.placeBomb();Bomb b=g.getBombs().getFirst();g.movePlayer(0,-1);
        assertTrue(g.throwBomb(b,0,1));assertTrue(g.motion(b).airborne());assertTrue(g.arena().open(b.getRow(),b.getColumn()));assertTrue(b.getColumn()<ArenaMap.COLUMNS-1);
        g.updateGame(.7);assertFalse(g.motion(b).airborne());assertEquals(1,g.getBombs().size());
    }
    @Test void invalidThrowLeavesBombInPlace(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);g.startGame();g.placeBomb();Bomb b=g.getBombs().getFirst();assertFalse(g.throwBomb(b,-1,0));assertEquals(1,b.getRow());assertFalse(g.motion(b).airborne());
    }
    @Test void skullIsTemporaryAndRestoresPermanentStatistics(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);g.collect(CampaignGame.Upgrade.MAXIMUM_EXPLOSION);for(int i=0;i<5;i++)g.collect(CampaignGame.Upgrade.ACCELERATOR);
        g.collect(CampaignGame.Upgrade.SKULL);assertEquals(6000,g.getScore());assertNotNull(g.skull());g.startGame();g.pauseGame();g.updateGame(10);assertEquals(12,g.skullRemaining());
        // Timer semantics in an empty regular fixture; this is not a combat-completion test.
        g.startGame();for(int i=0;i<481&&!g.isGameOver();i++){g.movePlayer(0,i%2==0?1:-1);g.updateGame(.025);}
        assertFalse(g.isGameOver());assertNull(g.skull());assertEquals(4,g.getRange());assertEquals(.125,g.moveInterval());
        assertEquals(4,g.permanentRange());assertEquals(5,g.speed());
    }
    @Test void blastDamageCostsOneLifeAndKeepsEquipment(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);g.collect(CampaignGame.Upgrade.KICK);g.collect(CampaignGame.Upgrade.EXPLOSION_EXPANDER);g.startGame();g.updateGame(2.1);
        g.hostileBlast(List.of(g.playerCell(),g.playerCell()));g.updateGame(.025);assertEquals(2,g.lives());assertTrue(g.hurt());assertTrue(g.unlocked(CampaignGame.Upgrade.KICK));assertEquals(4,g.getRange());
        assertTrue(g.danger().safe(g.getPlayer().getRow(),g.getPlayer().getColumn(),0,1));g.updateGame(.1);assertEquals(2,g.lives());
    }
    @Test void explosionStopsAtFirstCrateAndPreservesChains(){
        var g=new CampaignGame(CampaignGame.Mode.BOSS_RUSH);g.startGame();g.collect(CampaignGame.Upgrade.EXPLOSION_EXPANDER);g.collect(CampaignGame.Upgrade.EXTRA_BOMB);
        g.placeBomb();g.movePlayer(0,1);g.placeBomb();g.movePlayer(0,1);g.movePlayer(0,1);g.arena().tiles()[1][3]=GameMap.BLOCK;g.arena().tiles()[1][4]=GameMap.BLOCK;
        g.getPlayer().setRow(3);g.getPlayer().setColumn(1);g.updateGame(2.01);assertTrue(g.getBombs().isEmpty());assertEquals(GameMap.EMPTY,g.arena().tiles()[1][3]);assertEquals(GameMap.EMPTY,g.arena().tiles()[1][4],"The second chained bomb sees the terrain cleared by the first");
    }
    @Test void timeAttackAndReset(){var g=new CampaignGame(CampaignGame.Mode.TIME_ATTACK);g.startGame();for(int i=0;i<20;i++)g.updateGame(10);assertTrue(g.isGameOver());g.resetGame();assertEquals(180,g.remaining());assertEquals(3,g.lives());}
}
