package edu.farmingdale.csc311capstone.Bomberman;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ArenaEnemyTest {
    private static class World implements ArenaEnemy.World {
        final Player player = new Player(5, 10);
        java.util.function.BiPredicate<Integer,Integer> open = (r,c) -> true;
        public Player getPlayer() { return player; }
        public boolean walkable(int r, int c) { return open.test(r,c); }
    }
    @Test void typesKeepTheirMovementIntervals() {
        var types = ArenaEnemy.Type.values(); double[] intervals = {.65, .4, .3};
        for (int i = 0; i < types.length; i++) {
            var enemy = new ArenaEnemy(types[i], 5, 5); var world = new World();
            enemy.update(intervals[i] - .01, world); assertEquals(5, enemy.column);
            enemy.update(.02, world); assertEquals(6, enemy.column);
        }
    }
    @Test void blockedPatrolTurnsToTheNextOpenDirection() {
        var enemy = new ArenaEnemy(ArenaEnemy.Type.BALLOON, 5, 5); var world = new World();
        world.open = (r,c) -> r == 6 && c == 5;
        enemy.update(.66, world); assertEquals(6, enemy.row); assertEquals(5, enemy.column);
    }
    @Test void completelyBlockedEnemyStaysInPlace() {
        var enemy = new ArenaEnemy(ArenaEnemy.Type.BEETLE, 5, 5); var world = new World();
        world.open = (r,c) -> false;
        for (int i = 0; i < 10; i++) enemy.update(.41, world);
        assertEquals(5, enemy.row); assertEquals(5, enemy.column);
    }
    @Test void huntersRetargetEveryThirdStepWhileBalloonKeepsPatrolling() {
        for (var type : ArenaEnemy.Type.values()) {
            var enemy = new ArenaEnemy(type, 5, 5); var world = new World();
            world.player.setRow(10); world.player.setColumn(5);
            for (int i = 0; i < 3; i++) enemy.update(.66, world);
            if (type == ArenaEnemy.Type.BALLOON) {
                assertEquals(5, enemy.row); assertEquals(8, enemy.column);
            } else { assertEquals(6, enemy.row); assertEquals(7, enemy.column); }
        }
    }
}
