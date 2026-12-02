package edu.farmingdale.csc311capstone.Bomberman;

public final class ArenaEnemy {
    interface World {
        Player getPlayer();
        boolean walkable(int row, int column);
    }
    public enum Type { BALLOON, BEETLE, FIRE_GHOST }
    public final Type type;
    public int row, column;
    private int direction;
    private double cooldown;
    private int steps;
    private static final int[][] DIRECTIONS = {{0,1},{1,0},{0,-1},{-1,0}};

    public ArenaEnemy(Type type, int row, int column) {
        this.type = type;
        this.row = row;
        this.column = column;
        cooldown = interval();
    }

    private double interval() { return switch(type) { case BALLOON -> 0.65; case BEETLE -> 0.4; case FIRE_GHOST -> 0.3; }; }

    void update(double dt, World game) {
        cooldown -= dt;
        if (cooldown > 0) return;
        cooldown += interval();
        steps++;
        if (type != Type.BALLOON && steps % 3 == 0) {
            int dr = game.getPlayer().getRow() - row;
            int dc = game.getPlayer().getColumn() - column;
            direction = Math.abs(dc) > Math.abs(dr) ? (dc > 0 ? 0 : 2) : (dr > 0 ? 1 : 3);
        }
        for (int attempt = 0; attempt < 4; attempt++) {
            int[] d = DIRECTIONS[direction];
            if (game.walkable(row + d[0], column + d[1])) {
                row += d[0]; column += d[1];
                return;
            }
            direction = (direction + 1) % 4;
        }
    }
}
