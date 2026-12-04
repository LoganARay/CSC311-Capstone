package edu.farmingdale.csc311capstone.SpaceInvaders.extermination;

import static edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Extermination.*;

/** A falling box an enemy dropped: power, score, or a bomb. */
public final class Item {
    final ItemType type;
    double x;
    double y;
    double vy;
    /** True once it's flying to the ship. */
    boolean homing = false;
    /** True when it's collected from above the collect line, so a score box is worth the most. */
    boolean fullValue = false;

    Item(ItemType type, double x, double y) {
        this.type = type;
        this.x = x;
        this.y = y;
    }

    public ItemType getType() {
        return type;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }
}
