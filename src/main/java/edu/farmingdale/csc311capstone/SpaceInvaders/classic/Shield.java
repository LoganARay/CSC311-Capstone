package edu.farmingdale.csc311capstone.SpaceInvaders.classic;

/**
 * A bunker the player hides behind, built from a grid of small blocks
 * that get knocked out one at a time.
 */
public class Shield {
    public static final int COLUMNS = 11;
    public static final int ROWS = 8;
    public static final double BLOCK_SIZE = 5;
    public static final double WIDTH = COLUMNS * BLOCK_SIZE;
    public static final double HEIGHT = ROWS * BLOCK_SIZE;

    private final double left;
    private final double top;
    private final boolean[][] blocks = new boolean[ROWS][COLUMNS];

    public Shield(double left, double top) {
        this.left = left;
        this.top = top;
        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLUMNS; col++) {
                boolean cornerCut = row == 0 && (col == 0 || col == COLUMNS - 1);
                boolean archCut = row >= ROWS - 3 && col >= 3 && col <= COLUMNS - 4;
                blocks[row][col] = !cornerCut && !archCut;
            }
        }
    }

    /**
     * Knocks out the first block the rectangle overlaps, if any. Returns true if a block was hit,
     * so a bullet knows to disappear.
     */
    public boolean hit(double rectLeft, double rectTop, double rectWidth, double rectHeight) {
        int firstCol = (int) Math.floor((rectLeft - left) / BLOCK_SIZE);
        int lastCol = (int) Math.floor((rectLeft + rectWidth - left) / BLOCK_SIZE);
        int firstRow = (int) Math.floor((rectTop - top) / BLOCK_SIZE);
        int lastRow = (int) Math.floor((rectTop + rectHeight - top) / BLOCK_SIZE);
        // Check from the bottom up so the player's shot chips the shield from underneath
        for (int row = Math.min(ROWS - 1, lastRow); row >= Math.max(0, firstRow); row--) {
            for (int col = Math.max(0, firstCol); col <= Math.min(COLUMNS - 1, lastCol); col++) {
                if (blocks[row][col]) {
                    blocks[row][col] = false;
                    return true;
                }
            }
        }
        return false;
    }

    /** Knocks out every block the rectangle overlaps (used when aliens march through). */
    public void erase(double rectLeft, double rectTop, double rectWidth, double rectHeight) {
        while (hit(rectLeft, rectTop, rectWidth, rectHeight)) {
            // keep clearing until nothing under the rectangle is left
        }
    }

    public boolean isBlock(int row, int col) {
        return blocks[row][col];
    }

    public int countBlocks() {
        int count = 0;
        for (boolean[] row : blocks) {
            for (boolean block : row) {
                if (block) count++;
            }
        }
        return count;
    }

    public double getLeft() {
        return left;
    }

    public double getTop() {
        return top;
    }
}
