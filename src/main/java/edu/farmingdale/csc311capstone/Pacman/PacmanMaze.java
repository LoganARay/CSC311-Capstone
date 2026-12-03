package edu.farmingdale.csc311capstone.Pacman;

import static edu.farmingdale.csc311capstone.Pacman.PacmanMechanics.*;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** Immutable maze geometry and starting positions; each run gets its own copy of the tiles. */
final class PacmanMaze {
    static final int ROWS = 13, COLUMNS = 17;
    static final List<Direction> DIRECTIONS = List.of(Direction.UP, Direction.LEFT, Direction.DOWN, Direction.RIGHT);

    private final String id, name;
    private final List<String> tiles;
    private final Cell playerStart, fruit;
    private final List<Cell> ghostStarts, powerPellets, scatterTargets;
    private final Set<Integer> tunnelRows;
    private final int pelletCount;

    /**
     * P starts the player on an empty tile. Ghosts 1–4 and F mark normal pellet tiles.
     * Scatter targets use the same Blinky, Pinky, Inky, Clyde order as 1–4.
     */
    PacmanMaze(String id, String name, String layout, List<Cell> scatterTargets, Set<Integer> tunnelRows) {
        this.id = id;
        this.name = name;
        require(id != null && !id.isBlank() && name != null && !name.isBlank(), "missing maze id or name");
        this.scatterTargets = List.copyOf(scatterTargets);
        this.tunnelRows = Set.copyOf(tunnelRows);

        List<String> rows = layout.lines().toList();
        require(rows.size() == ROWS, "expected " + ROWS + " rows");
        List<String> normalized = new ArrayList<>(ROWS);
        Cell start = null;
        Cell fruitTile = null;
        Cell[] ghosts = new Cell[Personality.values().length];
        List<Cell> powers = new ArrayList<>(4);
        int pellets = 0;
        for (int row = 0; row < ROWS; row++) {
            char[] line = rows.get(row).toCharArray();
            require(line.length == COLUMNS, "expected " + COLUMNS + " columns in row " + row);
            for (int col = 0; col < COLUMNS; col++) {
                char tile = line[col];
                if (tile == 'P') {
                    require(start == null, "duplicate player start");
                    start = new Cell(row, col);
                    line[col] = EMPTY;
                } else if (tile == 'F') {
                    require(fruitTile == null, "duplicate fruit spawn");
                    fruitTile = new Cell(row, col);
                    line[col] = PELLET;
                } else if (tile >= '1' && tile <= '4') {
                    int ghost = tile - '1';
                    require(ghosts[ghost] == null, "duplicate ghost " + tile);
                    ghosts[ghost] = new Cell(row, col);
                    line[col] = PELLET;
                } else if (tile == POWER) {
                    powers.add(new Cell(row, col));
                } else {
                    require(tile == WALL || tile == PELLET || tile == EMPTY, "unknown tile " + tile);
                }
                if (line[col] == PELLET || line[col] == POWER) pellets++;
            }
            normalized.add(new String(line));
        }

        require(start != null && fruitTile != null, "missing player or fruit spawn");
        require(Arrays.stream(ghosts).allMatch(cell -> cell != null), "missing ghost spawn");
        require(powers.size() == 4, "expected four power pellets");
        this.tiles = List.copyOf(normalized);
        this.playerStart = start;
        this.fruit = fruitTile;
        this.ghostStarts = List.of(ghosts);
        this.powerPellets = List.copyOf(powers);
        this.pelletCount = pellets;
        validate();
    }

    private void validate() {
        require(scatterTargets.size() == ghostStarts.size(), "expected one scatter target per ghost");
        for (Cell cell : scatterTargets)
            require(!isWall(cell.row(), cell.col()), "scatter target in a wall or outside the board");
        for (int row : tunnelRows)
            require(row > 0 && row < ROWS - 1, "tunnel must be on an interior row");
        for (int row = 0; row < ROWS; row++) {
            boolean tunnel = isTunnelRow(row);
            boolean leftOpen = !isWall(row, 0), rightOpen = !isWall(row, COLUMNS - 1);
            require(leftOpen == tunnel && rightOpen == tunnel, "unpaired or undeclared tunnel in row " + row);
            if (tunnel)
                require(!isWall(row, 1) && !isWall(row, COLUMNS - 2), "blocked tunnel entrance");
        }
        for (int col = 0; col < COLUMNS; col++)
            require(isWall(0, col) && isWall(ROWS - 1, col), "open top or bottom edge");

        int[][] distance = distancesTo(playerStart);
        for (int row = 0; row < ROWS; row++)
            for (int col = 0; col < COLUMNS; col++)
                if (!isWall(row, col))
                    require(distance[row][col] != Integer.MAX_VALUE, "unreachable tile at " + new Cell(row, col));
    }

    private void require(boolean condition, String message) {
        if (!condition) throw new IllegalArgumentException(id + ": " + message);
    }

    String id() { return id; }
    String name() { return name; }
    Cell playerStart() { return playerStart; }
    Cell fruit() { return fruit; }
    List<Cell> ghostStarts() { return ghostStarts; }
    List<Cell> powerPellets() { return powerPellets; }
    List<Cell> scatterTargets() { return scatterTargets; }
    int pelletCount() { return pelletCount; }
    boolean isTunnelRow(int row) { return tunnelRows.contains(row); }

    char[][] newTiles() {
        return tiles.stream().map(String::toCharArray).toArray(char[][]::new);
    }

    boolean isWall(int row, int col) {
        return row < 0 || row >= ROWS || col < 0 || col >= COLUMNS || tiles.get(row).charAt(col) == WALL;
    }

    Cell neighbor(Cell cell, Direction direction) {
        if (direction == Direction.NONE) return null;
        int row = cell.row() + direction.row, col = cell.col() + direction.col;
        if ((col == -1 || col == COLUMNS) && direction.col != 0 && isTunnelRow(row))
            col = Math.floorMod(col, COLUMNS);
        return isWall(row, col) ? null : new Cell(row, col);
    }

    int[][] distancesTo(Cell target) {
        int[][] distances = new int[ROWS][COLUMNS];
        for (int[] row : distances) Arrays.fill(row, Integer.MAX_VALUE);
        var pending = new ArrayDeque<Cell>();
        distances[target.row()][target.col()] = 0;
        pending.add(target);
        while (!pending.isEmpty()) {
            Cell current = pending.remove();
            for (Direction direction : DIRECTIONS) {
                Cell next = neighbor(current, direction);
                if (next != null && distances[next.row()][next.col()] == Integer.MAX_VALUE) {
                    distances[next.row()][next.col()] = distances[current.row()][current.col()] + 1;
                    pending.add(next);
                }
            }
        }
        return distances;
    }
}
