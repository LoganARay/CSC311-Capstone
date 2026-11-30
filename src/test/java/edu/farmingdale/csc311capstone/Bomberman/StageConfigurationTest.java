package edu.farmingdale.csc311capstone.Bomberman;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class StageConfigurationTest {
    @Test void storyRetainsWorldBoundariesAndBossSchedule() {
        for (int stage = 1; stage <= 12; stage++) {
            var c = StageConfiguration.forStage(StageConfiguration.Mode.STORY, stage);
            assertEquals((stage - 1) / 4, c.world()); assertEquals(stage, c.arenaStage());
            assertEquals(stage % 4 == 0, c.bossStage());
        }
        assertEquals(12, StageConfiguration.totalStages(StageConfiguration.Mode.STORY));
    }
    @Test void modesKeepDistinctStartingEquipmentAndArenaDifficulty() {
        var timed = StageConfiguration.forStage(StageConfiguration.Mode.TIME_ATTACK, 3);
        assertEquals(9, timed.arenaStage()); assertEquals(140, timed.timeLimit());
        assertEquals(8, timed.enemyCount()); assertFalse(timed.bossStage());
        var rush = StageConfiguration.forStage(StageConfiguration.Mode.BOSS_RUSH, 1);
        assertTrue(rush.bossStage()); assertEquals(4, rush.startingRange());
        assertEquals(3, rush.startingCapacity()); assertEquals(1, rush.startingSpeed());
        assertEquals(3, StageConfiguration.totalStages(StageConfiguration.Mode.BOSS_RUSH));
    }
    @Test void arenaGenerationInputsRemainStable() {
        assertEquals(17, StageConfiguration.ROWS); assertEquals(25, StageConfiguration.COLUMNS);
        assertEquals(32, StageConfiguration.TILE); assertEquals(408, StageConfiguration.arenaSeed(1));
        assertEquals(.186, StageConfiguration.crateChance(1), 1e-12);
        assertTrue(StageConfiguration.crateChance(12) > StageConfiguration.crateChance(1));
    }
}
