package edu.farmingdale.csc311capstone.Bomberman;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ActiveBombsTest {
    @Test void multiplePlacementsRespectCapacityAndOccupiedCells() {
        var bombs = new ActiveBombs();
        assertNotNull(bombs.placePlayer(1, 1, 2, 3));
        assertNull(bombs.placePlayer(1, 1, 2, 3));
        assertNotNull(bombs.placePlayer(1, 2, 2, 3));
        assertNull(bombs.placePlayer(1, 3, 2, 3)); assertEquals(2, bombs.bombs().size());
    }
    @Test void everyFuseAdvancesIndependentlyAndExpiredBombsAwaitGameEffects() {
        var bombs = new ActiveBombs(); var first = bombs.placePlayer(1, 1, 2, 2);
        bombs.advance(.5); var second = bombs.placePlayer(1, 2, 2, 4); bombs.advance(1.5);
        assertTrue(first.isReadyToExplode()); assertEquals(.5, second.getSecondsRemaining(), 1e-9);
        assertEquals(2, bombs.bombs().size());
        assertEquals(2, bombs.remove(first).range()); assertFalse(bombs.contains(1, 1));
        assertNotNull(bombs.placePlayer(1, 3, 2, 2));
    }
    @Test void hostileBombsKeepTheirMetadataAndDoNotConsumePlayerCapacity() {
        var bombs = new ActiveBombs(); var enemy = bombs.placeHostile(2, 2, 3);
        assertTrue(bombs.hostile(enemy)); assertNull(bombs.placePlayer(2, 2, 1, 4));
        assertNotNull(bombs.placePlayer(1, 1, 1, 4));
        assertNull(bombs.placePlayer(1, 2, 1, 4));
        var removed = bombs.remove(enemy); assertTrue(removed.hostile()); assertEquals(3, removed.range());
        assertNull(bombs.remove(enemy));
    }
    @Test void clearRemovesAllStageBookkeeping() {
        var bombs = new ActiveBombs(); var enemy = bombs.placeHostile(2, 2, 3);
        bombs.placePlayer(1, 1, 1, 2); bombs.clear();
        assertTrue(bombs.bombs().isEmpty()); assertFalse(bombs.hostile(enemy));
        assertNull(bombs.remove(enemy)); assertNotNull(bombs.placePlayer(1, 1, 1, 2));
    }
}
