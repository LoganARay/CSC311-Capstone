package edu.farmingdale.csc311capstone.Bomberman;

/** Run-scoped life count and damage immunity, independent of collision detection. */
final class PlayerLives {
    private int remaining = 3;
    private double immunity;

    int remaining() { return remaining; }
    boolean exhausted() { return remaining == 0; }
    boolean hurt() { return immunity > 0; }
    void reset() { remaining = 3; immunity = 0; }
    void addLife() { remaining = Math.min(9, remaining + 1); }
    void exhaust() { remaining = 0; }
    void protect(double seconds) { immunity = seconds; }
    void advance(double seconds) { immunity = Math.max(0, immunity - seconds); }

    boolean damage(Player player) {
        if (exhausted() || hurt()) return false;
        remaining--;
        immunity = 2.5;
        player.setRow(1);
        player.setColumn(1);
        return true;
    }
}
