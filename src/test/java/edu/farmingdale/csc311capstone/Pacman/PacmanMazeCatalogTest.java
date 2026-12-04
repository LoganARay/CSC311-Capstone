package edu.farmingdale.csc311capstone.Pacman;

import static edu.farmingdale.csc311capstone.Pacman.PacmanMechanics.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class PacmanMazeCatalogTest {
    @Test
    void allEightBoardsHaveReachableCollectiblesAndFairOpeningPositions() {
        var mazes = PacmanMazeCatalog.mazes();
        assertEquals(8, mazes.size());
        assertEquals(8, mazes.stream().map(PacmanMaze::id).distinct().count());
        assertEquals(8, mazes.stream().map(PacmanMaze::name).distinct().count());
        int[] expectedPellets = {111, 115, 113, 107, 107, 102, 103, 101};

        for (int index = 0; index < mazes.size(); index++) {
            PacmanMaze maze = mazes.get(index);
            char[][] tiles = maze.newTiles();
            assertEquals(13, tiles.length, maze.name());
            int[][] distance = maze.distancesTo(maze.playerStart());
            int pellets = 0, powers = 0;
            for (int row = 0; row < tiles.length; row++) {
                assertEquals(17, tiles[row].length, maze.name());
                for (int col = 0; col < tiles[row].length; col++) {
                    char tile = tiles[row][col];
                    if (tile == WALL) continue;
                    assertNotEquals(Integer.MAX_VALUE, distance[row][col], maze.name() + " at " + row + "," + col);
                    if (tile == PELLET || tile == POWER) pellets++;
                    if (tile == POWER) {
                        powers++;
                        assertTrue(maze.powerPellets().contains(new Cell(row, col)));
                    }
                }
            }
            assertEquals(expectedPellets[index], pellets, maze.name());
            assertEquals(pellets, maze.pelletCount(), maze.name());
            assertEquals(4, powers, maze.name());
            assertEquals(EMPTY, tile(tiles, maze.playerStart()));
            assertEquals(PELLET, tile(tiles, maze.fruit()));
            assertEquals(4, new HashSet<>(maze.ghostStarts()).size(), maze.name());
            assertEquals(4, maze.scatterTargets().size(), maze.name());
            assertTrue(PacmanMaze.DIRECTIONS.stream().filter(d -> maze.neighbor(maze.playerStart(), d) != null)
                    .count() >= 2, maze.name() + " should give the player a choice at spawn");
            for (Cell ghost : maze.ghostStarts()) {
                assertEquals(PELLET, tile(tiles, ghost));
                assertTrue(distance[ghost.row()][ghost.col()] >= 8, maze.name() + " ghost too close to spawn");
            }
            for (Cell target : maze.scatterTargets()) assertNotEquals(WALL, tile(tiles, target));
        }
    }

    @Test
    void catalogBoardsAreDistinctEvenUnderReflectionOrHalfTurns() {
        var layouts = new HashSet<String>();
        for (var maze : PacmanMazeCatalog.mazes()) {
            char[][] tiles = maze.newTiles();
            String canonical = List.of(
                    wallMask(tiles, false, false), wallMask(tiles, true, false),
                    wallMask(tiles, false, true), wallMask(tiles, true, true))
                    .stream().min(String::compareTo).orElseThrow();
            assertTrue(layouts.add(canonical), maze.name() + " repeats the geometry of an earlier board");
        }
        assertSame(PacmanMazeCatalog.forLevel(1), PacmanMazeCatalog.forLevel(9));
        assertSame(PacmanMazeCatalog.forLevel(8), PacmanMazeCatalog.forLevel(16));
    }

    @Test
    void everyDeclaredTunnelPairsOpenEdgesAndOtherRowsRejectWrapping() {
        for (var maze : PacmanMazeCatalog.mazes()) {
            int tunnels = 0;
            for (int row = 0; row < PacmanMaze.ROWS; row++) {
                Cell left = new Cell(row, 0), right = new Cell(row, PacmanMaze.COLUMNS - 1);
                if (maze.isTunnelRow(row)) {
                    tunnels++;
                    assertEquals(right, maze.neighbor(left, Direction.LEFT), maze.name());
                    assertEquals(left, maze.neighbor(right, Direction.RIGHT), maze.name());
                    assertEquals(1, maze.distancesTo(left)[row][right.col()]);
                } else {
                    assertTrue(maze.isWall(row, left.col()));
                    assertTrue(maze.isWall(row, right.col()));
                    assertNull(maze.neighbor(left, Direction.LEFT));
                    assertNull(maze.neighbor(right, Direction.RIGHT));
                }
            }
            assertTrue(tunnels > 0, maze.name());
        }
    }

    @Test
    void malformedDefinitionsFailDuringConstruction() {
        var original = PacmanMazeCatalog.forLevel(1);
        char[][] tiles = original.newTiles();
        mark(tiles, original.playerStart(), 'P');
        mark(tiles, original.fruit(), 'F');
        for (int i = 0; i < 4; i++) mark(tiles, original.ghostStarts().get(i), (char) ('1' + i));
        var rows = new ArrayList<String>();
        for (char[] line : tiles) rows.add(new String(line));
        String layout = String.join("\n", rows);
        var scatter = original.scatterTargets();

        assertThrows(IllegalArgumentException.class,
                () -> new PacmanMaze("short", "Short", layout.substring(1), scatter, Set.of(7)));
        assertThrows(IllegalArgumentException.class,
                () -> new PacmanMaze("fruit", "Fruit", layout.replace('F', '#'), scatter, Set.of(7)));
        assertThrows(IllegalArgumentException.class,
                () -> new PacmanMaze("spawn", "Spawn", layout.replace('1', '#'), scatter, Set.of(7)));
        assertThrows(IllegalArgumentException.class,
                () -> new PacmanMaze("power", "Power", layout.replaceFirst("o", "#"), scatter, Set.of(7)));
        assertThrows(IllegalArgumentException.class,
                () -> new PacmanMaze("tunnel", "Tunnel", layout, scatter, Set.of(6)));
        assertThrows(IllegalArgumentException.class,
                () -> new PacmanMaze("scatter", "Scatter", layout,
                        List.of(new Cell(0, 0), scatter.get(1), scatter.get(2), scatter.get(3)), Set.of(7)));

        for (Cell wall : List.of(new Cell(2, 9), new Cell(3, 8), new Cell(3, 10), new Cell(4, 9)))
            mark(tiles, wall, WALL);
        rows.clear();
        for (char[] line : tiles) rows.add(new String(line));
        var failure = assertThrows(IllegalArgumentException.class,
                () -> new PacmanMaze("island", "Island", String.join("\n", rows), scatter, Set.of(7)));
        assertTrue(failure.getMessage().contains("unreachable"));
    }

    private static String wallMask(char[][] tiles, boolean vertical, boolean horizontal) {
        var mask = new StringBuilder();
        for (int row = 0; row < tiles.length; row++) {
            char[] line = tiles[vertical ? tiles.length - 1 - row : row];
            for (int col = 0; col < line.length; col++)
                mask.append(line[horizontal ? line.length - 1 - col : col] == WALL ? WALL : PELLET);
        }
        return mask.toString();
    }

    private static char tile(char[][] tiles, Cell cell) {
        return tiles[cell.row()][cell.col()];
    }

    private static void mark(char[][] tiles, Cell cell, char value) {
        tiles[cell.row()][cell.col()] = value;
    }
}
