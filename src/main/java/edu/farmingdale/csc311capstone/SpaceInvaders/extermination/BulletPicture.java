package edu.farmingdale.csc311capstone.SpaceInvaders.extermination;

import static edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Extermination.*;

/**
 * One enemy bullet picture on enemy_bullets.png (from FoX71's shot sheet): its name (saved in levels as
 * pic=), the group it's listed under, and where it is on the sheet (x, y, width, height in px).
 * Pictures point up; in the game they turn to point the way they fly.
 */
public final class BulletPicture {
    public final String name;
    public final String group;
    public final int x, y, width, height;

    BulletPicture(String name, String group, int x, int y, int width, int height) {
        this.name = name;
        this.group = group;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    /** The hitbox radius at the picture's own size: BULLET_HITBOX_SCALE of its thinner side, so grazing its edge is safe. */
    public double getHitRadius() {
        return BULLET_HITBOX_SCALE * Math.min(width, height) / 2;
    }

    /** How much to grow or shrink the picture so its hitbox is the given radius (the pattern's bullet size). */
    public double scaleFor(double hitRadius) {
        return hitRadius / getHitRadius();
    }
}
