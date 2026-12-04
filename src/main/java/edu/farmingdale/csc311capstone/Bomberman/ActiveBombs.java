package edu.farmingdale.csc311capstone.Bomberman;

import java.util.*;

/** Placement, capacity and fuse bookkeeping; blast effects belong to the game. */
final class ActiveBombs {
    record Removed(boolean hostile, int range) {}
    private final List<Bomb> bombs = new ArrayList<>();
    private final Set<Bomb> hostile = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Map<Bomb, Integer> ranges = new IdentityHashMap<>();

    List<Bomb> bombs() { return bombs; }
    boolean hostile(Bomb bomb) { return hostile.contains(bomb); }
    boolean contains(int row, int column) {
        return bombs.stream().anyMatch(b -> b.getRow() == row && b.getColumn() == column);
    }
    Bomb placePlayer(int row, int column, int capacity, int range) {
        if (contains(row, column) || bombs.stream().filter(b -> !hostile(b)).count() >= capacity) return null;
        return add(row, column, false, range);
    }
    Bomb placeHostile(int row, int column, int range) {
        return contains(row, column) ? null : add(row, column, true, range);
    }
    private Bomb add(int row, int column, boolean enemy, int range) {
        Bomb bomb = new Bomb(row, column);
        bombs.add(bomb); ranges.put(bomb, range);
        if (enemy) hostile.add(bomb);
        return bomb;
    }
    void advance(double seconds) { for (Bomb bomb : bombs) bomb.update(seconds); }
    Removed remove(Bomb bomb) {
        if (!bombs.remove(bomb)) return null;
        return new Removed(hostile.remove(bomb), ranges.remove(bomb));
    }
    void clear() { bombs.clear(); hostile.clear(); ranges.clear(); }
}
