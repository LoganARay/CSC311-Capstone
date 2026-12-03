package edu.farmingdale.csc311capstone.Bomberman;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ArenaEnemyTest {
    private static class World {
        final CampaignGame game = new CampaignGame(CampaignGame.Mode.STORY);
        final Player player = game.getPlayer();
        World() {
            player.setRow(5); player.setColumn(10);
            for (ArenaEnemy enemy : game.enemies()) { enemy.row = 1; enemy.column = 1; }
        }
        java.util.function.BiPredicate<Integer,Integer> open = (r,c) -> true;
        void update(ArenaEnemy enemy, double elapsed) {
            for (int r = 0; r < ArenaMap.ROWS; r++) for (int c = 0; c < ArenaMap.COLUMNS; c++) {
                boolean interior = r > 0 && c > 0 && r < ArenaMap.ROWS - 1 && c < ArenaMap.COLUMNS - 1;
                game.arena().tiles()[r][c] = interior && open.test(r,c) ? GameMap.EMPTY : GameMap.WALL;
            }
            game.invalidateDanger();
            enemy.update(elapsed, game);
        }
    }
    @Test void typesKeepTheirMovementIntervals() {
        var types = ArenaEnemy.Type.values(); double[] intervals = {.76, .58, .46};
        for (int i = 0; i < types.length; i++) {
            var enemy = new ArenaEnemy(types[i], 5, 5); var world = new World();
            world.update(enemy, intervals[i] - .01); assertEquals(5, enemy.column);
            world.update(enemy, .02); assertEquals(types[i] == ArenaEnemy.Type.BALLOON ? 5 : 6, enemy.column);
        }
    }
    @Test void blockedPatrolTurnsToTheNextOpenDirection() {
        var enemy = new ArenaEnemy(ArenaEnemy.Type.BALLOON, 5, 5); var world = new World();
        world.open = (r,c) -> r == 6 && c == 5;
        world.update(enemy, .77); assertEquals(6, enemy.row); assertEquals(5, enemy.column);
    }
    @Test void completelyBlockedEnemyStaysInPlace() {
        var enemy = new ArenaEnemy(ArenaEnemy.Type.BEETLE, 5, 5); var world = new World();
        world.open = (r,c) -> false;
        for (int i = 0; i < 10; i++) world.update(enemy, .59);
        assertEquals(5, enemy.row); assertEquals(5, enemy.column);
    }
    @Test void huntersPursueWhileBalloonKeepsPatrolling() {
        for (var type : ArenaEnemy.Type.values()) {
            var enemy = new ArenaEnemy(type, 5, 5); var world = new World();
            world.player.setRow(10); world.player.setColumn(5);
            for (int i = 0; i < 3; i++) world.update(enemy, .77);
            if (type == ArenaEnemy.Type.BALLOON) {
                assertEquals(2, enemy.row); assertEquals(5, enemy.column);
            } else { assertEquals(8, enemy.row); assertEquals(5, enemy.column); }
        }
    }
}
