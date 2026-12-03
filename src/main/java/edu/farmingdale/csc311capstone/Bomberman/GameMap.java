package edu.farmingdale.csc311capstone.Bomberman;

public class GameMap {
    public static final int EMPTY = 0;
    public static final int WALL = 1;
    public static final int BLOCK = 2;

    private final int[][] grid = {
            {1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1},
            {1, 0, 0, 0, 0, 2, 0, 2, 0, 0, 1},
            {1, 0, 1, 0, 1, 0, 1, 0, 1, 0, 1},
            {1, 2, 0, 2, 0, 0, 2, 0, 2, 0, 1},
            {1, 0, 1, 0, 1, 0, 1, 0, 1, 0, 1},
            {1, 0, 2, 0, 2, 0, 0, 2, 0, 2, 1},
            {1, 0, 1, 0, 1, 0, 1, 0, 1, 0, 1},
            {1, 0, 0, 2, 0, 2, 0, 0, 2, 0, 1},
            {1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1}
    };

    public GameMap() {
        this(1);
    }

    GameMap(int level) {
        if (level == 2) {
            layout(
                    "###########",
                    "#....x.x..#",
                    "#.#.#.#.#.#",
                    "#.x.x.x...#",
                    "#.#.#.#.#.#",
                    "#xx..x...x#",
                    "#.#.#.#.#.#",
                    "#..x.x.x..#",
                    "###########");
        } else if (level == 3) {
            layout(
                    "###########",
                    "#...x.x.x.#",
                    "#.#.#.#.#.#",
                    "#.x.x.x.x.#",
                    "#.#.#.#.#.#",
                    "#x.x.x.x..#",
                    "#.#.#.#.#.#",
                    "#..x...x..#",
                    "###########");
        }
    }

    private void layout(String... rows) {
        for (int row = 0; row < rows.length; row++) {
            for (int column = 0; column < rows[row].length(); column++) {
                grid[row][column] = switch (rows[row].charAt(column)) {
                    case '#' -> WALL;
                    case 'x' -> BLOCK;
                    default -> EMPTY;
                };
            }
        }
    }

    public boolean isInside(int row, int column) {
        return row >= 0 && row < grid.length
                && column >= 0 && column < grid[row].length;
    }

    public int countBlocks() {
        int count = 0;
        for (int[] row : grid) {
            for (int tile : row) {
                if (tile == BLOCK) {
                    count++;
                }
            }
        }
        return count;
    }

    public int[][] getGrid() {
        return grid;
    }
}
