package edu.farmingdale.csc311capstone.Bomberman;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BombermanGameTest {
    @Test
    void wallsAndBombTilesBlockMovement() {
        BombermanGame game = new BombermanGame();
        game.startGame();
        game.movePlayer(-1, 0);
        assertEquals(1, game.getPlayer().getRow());
        game.placeBomb();
        game.movePlayer(0, 1);
        game.movePlayer(0, -1);
        assertEquals(2, game.getPlayer().getColumn());
    }

    @Test
    void pauseFreezesTheFusePatrolAndPlayerInput() {
        BombermanGame game = new BombermanGame();
        game.startGame();
        game.placeBomb();
        game.updateGame(0.5);
        game.pauseGame();
        int enemyRow = game.getEnemyRow();
        game.updateGame(5);
        game.movePlayer(0, 1);
        assertTrue(game.isPaused());
        assertEquals(1.5, game.getBombs().getFirst().getSecondsRemaining(), 0.001);
        assertEquals(enemyRow, game.getEnemyRow());
        assertEquals(1, game.getPlayer().getColumn());
        game.startGame();
        game.updateGame(1.5);
        assertFalse(game.isPaused());
        assertTrue(game.isGameOver());
    }

    @Test
    void blastDestroysTheFirstBlockAndStopsBehindIt() {
        BombermanGame game = new BombermanGame();
        game.startGame();
        int[][] grid = game.getMap().getGrid();
        grid[1][2] = GameMap.BLOCK;
        grid[1][3] = GameMap.BLOCK;
        grid[3][1] = GameMap.EMPTY;
        game.placeBomb();
        game.updateGame(2);
        assertEquals(GameMap.EMPTY, grid[1][2]);
        assertEquals(GameMap.BLOCK, grid[1][3]);
        assertEquals(GameMap.WALL, grid[0][1]);
        assertTrue(game.getExplosionCells().stream().noneMatch(cell -> cell[0] == 0));
        assertEquals(50, game.getScore());
        assertTrue(game.isGameOver());
        game.resetGame();
        assertEquals(0, game.getScore());
        assertTrue(game.getExplosionCells().isEmpty());
        assertFalse(game.isGameOver());
    }

    @Test
    void campaignAdvancesOnlyAfterTheBlastExpiresAndCarriesScore() {
        BombermanGame game = new BombermanGame();
        for (int level = 1; level <= BombermanGame.LEVEL_COUNT; level++) {
            int[][] grid = game.getMap().getGrid();
            assertEquals(level, game.getLevel());
            for (int[] row : grid) {
                for (int column = 0; column < row.length; column++) {
                    if (row[column] == GameMap.BLOCK) row[column] = GameMap.EMPTY;
                }
            }
            grid[3][1] = GameMap.BLOCK;
            game.startGame();
            game.placeBomb();
            game.placeBomb();
            assertEquals(1, game.getBombs().size());
            escapeSpawnBlast(game);
            game.updateGame(2);
            assertFalse(game.isGameOver());
            assertFalse(game.hasWon());
            assertFalse(game.isLevelCleared());
            game.updateGame(0.4);
            assertEquals(level * 50, game.getScore());
            assertFalse(game.isRunning());
            assertEquals(level < BombermanGame.LEVEL_COUNT, game.isLevelCleared());
            assertEquals(level == BombermanGame.LEVEL_COUNT, game.hasWon());
            if (game.isLevelCleared()) game.startGame();
        }
        game.resetGame();
        assertEquals(1, game.getLevel());
        assertEquals(2, game.getRange());
        assertFalse(game.hasShield());
    }

    @Test
    void pickupIsCollectedAfterTheBlastAndExtendsTheNextBomb() {
        BombermanGame game = new BombermanGame();
        game.getMap().getGrid()[1][2] = GameMap.BLOCK;
        game.startGame();
        game.placeBomb();
        game.movePlayer(1, 0);
        game.updateGame(2);
        assertTrue(game.isGameOver(), "The side passage is still on the blast ray");
        game.resetGame();
        game.getMap().getGrid()[1][2] = GameMap.BLOCK;
        game.getMap().getGrid()[3][1] = GameMap.EMPTY;
        game.startGame();
        game.placeBomb();
        game.movePlayer(1, 0);
        game.movePlayer(1, 0);
        game.movePlayer(0, 1);
        game.updateGame(2);
        assertEquals(BombermanGame.Pickup.RANGE, game.pickupAt(1, 2));
        game.updateGame(0.4);
        game.movePlayer(0, -1);
        game.movePlayer(-1, 0);
        game.movePlayer(-1, 0);
        game.movePlayer(0, 1);
        assertEquals(3, game.getRange());
        assertNull(game.pickupAt(1, 2));
        game.placeBomb();
        game.updateGame(2);
        assertTrue(game.getExplosionCells().stream().anyMatch(cell -> cell[0] == 1 && cell[1] == 5));
    }

    @Test
    void shieldAbsorbsOneBlastAndPreventsRepeatDamageDuringThatBlast() {
        BombermanGame game = new BombermanGame();
        int[][] tiles = game.getMap().getGrid();
        tiles[1][2] = GameMap.BLOCK;
        tiles[3][1] = GameMap.EMPTY;
        tiles[3][3] = GameMap.EMPTY;
        tiles[3][4] = GameMap.BLOCK;
        game.startGame();
        game.placeBomb();
        walk(game, List.of(new Square(1, 0), new Square(1, 0), new Square(0, 1)));
        game.updateGame(2);
        walk(game, List.of(new Square(0, 1), new Square(-1, 0), new Square(-1, 0), new Square(0, -1)));
        assertEquals(3, game.getRange());

        walk(game, List.of(new Square(0, 1), new Square(1, 0), new Square(1, 0)));
        game.placeBomb();
        walk(game, List.of(new Square(-1, 0), new Square(-1, 0), new Square(0, -1)));
        game.updateGame(2);
        walk(game, List.of(new Square(0, 1), new Square(1, 0), new Square(1, 0), new Square(0, 1)));
        assertTrue(game.hasShield());

        walk(game, List.of(new Square(0, -1), new Square(0, -1), new Square(0, -1),
                new Square(-1, 0), new Square(-1, 0)));
        assertEquals(new Square(1, 1), position(game));
        game.placeBomb();
        game.updateGame(2);
        assertFalse(game.hasShield());
        assertFalse(game.isGameOver());
        game.movePlayer(0, 1);
        assertFalse(game.isGameOver(), "The active blast that consumed the shield is still visible");
        game.updateGame(0.4);
        game.placeBomb();
        game.updateGame(2);
        assertTrue(game.isGameOver());
    }

    @Test
    void blastKillsPatrolAndAwardsBonus() {
        BombermanGame game = new BombermanGame();
        game.startGame();
        game.updateGame(0.5);
        assertEquals(3, game.getEnemyRow());
        game.getPlayer().setRow(4);
        game.getPlayer().setColumn(9);
        game.placeBomb();
        game.getPlayer().setRow(5);
        game.getPlayer().setColumn(7);
        game.updateGame(2);
        assertFalse(game.isEnemyAlive());
        assertFalse(game.isGameOver());
        assertEquals(150, game.getScore()); // Enemy and the crate south of the bomb.
    }

    @Test
    void shippedCampaignCanBeClearedWithoutEnteringThePatrolLane() {
        BombermanGame game = new BombermanGame();
        game.startGame();
        int score = 0;
        for (int level = 1; level <= BombermanGame.LEVEL_COUNT; level++) {
            assertEquals(level, game.getLevel());
            int initialCrates = game.getMap().countBlocks();
            for (int attempt = 0; attempt < initialCrates && game.isRunning(); attempt++) {
                int before = game.getMap().countBlocks();
                clearOneCrate(game);
                assertFalse(game.isGameOver());
                assertTrue(game.getMap().countBlocks() < before);
            }
            assertEquals(0, game.getMap().countBlocks());
            score += initialCrates * 50;
            assertTrue(game.getScore() >= score);
            if (level < BombermanGame.LEVEL_COUNT) {
                assertTrue(game.isLevelCleared());
                game.startGame();
            }
        }
        assertTrue(game.hasWon());
    }

    private record Square(int row, int column) {
        Square offset(Square direction, int distance) {
            return new Square(row + direction.row * distance, column + direction.column * distance);
        }
    }

    private static final List<Square> DIRECTIONS = List.of(
            new Square(-1, 0), new Square(1, 0), new Square(0, -1), new Square(0, 1));

    private static void clearOneCrate(BombermanGame game) {
        Square current = position(game);
        for (var approach : paths(game.getMap(), current, null).entrySet()) {
            Square target = approach.getKey();
            // Range upgrades collected along the approach can increase this bomb's reach.
            var actualBlast = blast(game.getMap(), target, game.getRange());
            if (actualBlast.stream().noneMatch(square -> tile(game.getMap(), square) == GameMap.BLOCK)) {
                continue;
            }
            var maximumBlast = blast(game.getMap(), target, 3);
            for (var escape : paths(game.getMap(), target, target).entrySet()) {
                if (escape.getValue().size() > 10 || maximumBlast.contains(escape.getKey())) continue;
                walk(game, approach.getValue());
                game.placeBomb();
                assertEquals(1, game.getBombs().size());
                walk(game, escape.getValue());
                game.updateGame(2.4 - 0.15 * escape.getValue().size() + 1e-6);
                return;
            }
        }
        fail("No reachable crate with a safe escape on level " + game.getLevel());
    }

    private static Map<Square, List<Square>> paths(GameMap map, Square start, Square blocked) {
        Map<Square, List<Square>> paths = new LinkedHashMap<>();
        var queue = new ArrayDeque<Square>();
        paths.put(start, List.of());
        queue.add(start);
        while (!queue.isEmpty()) {
            Square current = queue.remove();
            for (Square direction : DIRECTIONS) {
                Square next = current.offset(direction, 1);
                if (next.equals(blocked) || tile(map, next) != GameMap.EMPTY || paths.containsKey(next)
                        || (next.column == 9 && next.row <= 4)) continue;
                var path = new ArrayList<>(paths.get(current));
                path.add(direction);
                paths.put(next, path);
                queue.add(next);
            }
        }
        return paths;
    }

    private static List<Square> blast(GameMap map, Square center, int range) {
        List<Square> cells = new ArrayList<>();
        cells.add(center);
        for (Square direction : DIRECTIONS) {
            for (int distance = 1; distance <= range; distance++) {
                Square next = center.offset(direction, distance);
                int tile = tile(map, next);
                if (tile == GameMap.WALL) break;
                cells.add(next);
                if (tile == GameMap.BLOCK) break;
            }
        }
        return cells;
    }

    private static int tile(GameMap map, Square square) {
        return map.isInside(square.row, square.column)
                ? map.getGrid()[square.row][square.column] : GameMap.WALL;
    }

    private static Square position(BombermanGame game) {
        return new Square(game.getPlayer().getRow(), game.getPlayer().getColumn());
    }

    private static void walk(BombermanGame game, List<Square> path) {
        for (Square direction : path) {
            Square expected = position(game).offset(direction, 1);
            game.movePlayer(direction.row, direction.column);
            assertEquals(expected, position(game));
            game.updateGame(0.15);
        }
    }

    private static void escapeSpawnBlast(BombermanGame game) {
        game.movePlayer(0, 1);
        game.movePlayer(0, 1);
        game.movePlayer(1, 0);
    }
}
