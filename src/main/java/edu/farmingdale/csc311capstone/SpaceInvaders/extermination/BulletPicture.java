package edu.farmingdale.csc311capstone.SpaceInvaders.extermination;

import java.util.List;

/**
 * One enemy bullet picture on enemy_bullets.png (from FoX71's shot sheet): its name (saved in levels as
 * pic=), the group it's listed under, and where it is on the sheet (x, y, width, height in px).
 * Pictures point up; in the game they turn to point the way they fly.
 */
public final class BulletPicture {
    /** How big a picture bullet's hitbox is next to the picture (0.6 = 60% of its thinner side). */
    public static final double BULLET_HITBOX_SCALE = 0.6;

    /** Every bullet picture, grouped by shape, each group in the same color order. */
    public static final List<BulletPicture> BULLET_PICTURES = List.of(
            new BulletPicture("tiny_orb_red", "Tiny orb", 1, 1, 8, 8),
            new BulletPicture("tiny_orb_orange", "Tiny orb", 13, 1, 8, 8),
            new BulletPicture("tiny_orb_yellow", "Tiny orb", 25, 1, 8, 8),
            new BulletPicture("tiny_orb_green", "Tiny orb", 37, 1, 8, 8),
            new BulletPicture("tiny_orb_cyan", "Tiny orb", 49, 1, 8, 8),
            new BulletPicture("tiny_orb_blue", "Tiny orb", 61, 1, 8, 8),
            new BulletPicture("tiny_orb_pink", "Tiny orb", 73, 1, 8, 8),
            new BulletPicture("tiny_orb_white", "Tiny orb", 85, 1, 8, 8),
            new BulletPicture("tiny_orb_plain", "Tiny orb", 97, 1, 10, 10),
            new BulletPicture("orb_red", "Orb", 1, 13, 16, 16),
            new BulletPicture("orb_orange", "Orb", 19, 13, 16, 16),
            new BulletPicture("orb_yellow", "Orb", 37, 13, 16, 16),
            new BulletPicture("orb_green", "Orb", 55, 13, 16, 16),
            new BulletPicture("orb_cyan", "Orb", 73, 13, 16, 16),
            new BulletPicture("orb_blue", "Orb", 91, 13, 16, 16),
            new BulletPicture("orb_pink", "Orb", 109, 13, 16, 16),
            new BulletPicture("orb_white", "Orb", 127, 13, 16, 16),
            new BulletPicture("ringed_orb_red", "Ringed orb", 1, 31, 16, 16),
            new BulletPicture("ringed_orb_orange", "Ringed orb", 19, 31, 16, 16),
            new BulletPicture("ringed_orb_yellow", "Ringed orb", 37, 31, 16, 16),
            new BulletPicture("ringed_orb_green", "Ringed orb", 55, 31, 16, 16),
            new BulletPicture("ringed_orb_cyan", "Ringed orb", 73, 31, 16, 16),
            new BulletPicture("ringed_orb_blue", "Ringed orb", 91, 31, 16, 16),
            new BulletPicture("ringed_orb_pink", "Ringed orb", 109, 31, 16, 16),
            new BulletPicture("ringed_orb_white", "Ringed orb", 127, 31, 16, 16),
            new BulletPicture("big_orb_red", "Big orb", 1, 49, 32, 32),
            new BulletPicture("big_orb_orange", "Big orb", 35, 49, 32, 32),
            new BulletPicture("big_orb_yellow", "Big orb", 69, 49, 32, 32),
            new BulletPicture("big_orb_green", "Big orb", 103, 49, 32, 32),
            new BulletPicture("big_orb_cyan", "Big orb", 137, 49, 32, 32),
            new BulletPicture("big_orb_blue", "Big orb", 171, 49, 32, 32),
            new BulletPicture("big_orb_pink", "Big orb", 205, 49, 32, 32),
            new BulletPicture("big_orb_white", "Big orb", 239, 49, 32, 32),
            new BulletPicture("big_orb_plain", "Big orb", 273, 49, 30, 30),
            new BulletPicture("giant_orb_red", "Giant orb", 1, 83, 64, 64),
            new BulletPicture("giant_orb_orange", "Giant orb", 67, 83, 64, 64),
            new BulletPicture("giant_orb_yellow", "Giant orb", 133, 83, 64, 64),
            new BulletPicture("giant_orb_green", "Giant orb", 199, 83, 64, 64),
            new BulletPicture("giant_orb_cyan", "Giant orb", 265, 83, 64, 64),
            new BulletPicture("giant_orb_blue", "Giant orb", 331, 83, 64, 64),
            new BulletPicture("giant_orb_pink", "Giant orb", 397, 83, 64, 64),
            new BulletPicture("giant_orb_white", "Giant orb", 463, 83, 64, 64),
            new BulletPicture("pellet_red", "Pellet", 1, 149, 5, 9),
            new BulletPicture("pellet_orange", "Pellet", 8, 149, 5, 9),
            new BulletPicture("pellet_yellow", "Pellet", 15, 149, 5, 9),
            new BulletPicture("pellet_green", "Pellet", 22, 149, 5, 9),
            new BulletPicture("pellet_cyan", "Pellet", 29, 149, 5, 9),
            new BulletPicture("pellet_blue", "Pellet", 36, 149, 5, 9),
            new BulletPicture("pellet_pink", "Pellet", 43, 149, 5, 9),
            new BulletPicture("pellet_white", "Pellet", 50, 149, 5, 9),
            new BulletPicture("rice_red", "Rice", 1, 160, 5, 12),
            new BulletPicture("rice_orange", "Rice", 8, 160, 5, 12),
            new BulletPicture("rice_yellow", "Rice", 15, 160, 5, 12),
            new BulletPicture("rice_green", "Rice", 22, 160, 5, 12),
            new BulletPicture("rice_cyan", "Rice", 29, 160, 5, 12),
            new BulletPicture("rice_blue", "Rice", 36, 160, 5, 12),
            new BulletPicture("rice_pink", "Rice", 43, 160, 5, 12),
            new BulletPicture("rice_white", "Rice", 50, 160, 5, 12),
            new BulletPicture("bar_red", "Bar", 1, 174, 12, 16),
            new BulletPicture("bar_orange", "Bar", 15, 174, 12, 16),
            new BulletPicture("bar_yellow", "Bar", 29, 174, 12, 16),
            new BulletPicture("bar_green", "Bar", 43, 174, 12, 16),
            new BulletPicture("bar_cyan", "Bar", 57, 174, 12, 16),
            new BulletPicture("bar_blue", "Bar", 71, 174, 12, 16),
            new BulletPicture("bar_pink", "Bar", 85, 174, 12, 16),
            new BulletPicture("bar_white", "Bar", 99, 174, 12, 16),
            new BulletPicture("bar_rainbow", "Bar", 113, 174, 12, 16),
            new BulletPicture("arrowhead_red", "Arrowhead", 1, 192, 7, 12),
            new BulletPicture("arrowhead_orange", "Arrowhead", 10, 192, 7, 12),
            new BulletPicture("arrowhead_yellow", "Arrowhead", 19, 192, 7, 12),
            new BulletPicture("arrowhead_green", "Arrowhead", 28, 192, 7, 12),
            new BulletPicture("arrowhead_cyan", "Arrowhead", 37, 192, 7, 12),
            new BulletPicture("arrowhead_blue", "Arrowhead", 46, 192, 7, 12),
            new BulletPicture("arrowhead_pink", "Arrowhead", 55, 192, 7, 12),
            new BulletPicture("arrowhead_white", "Arrowhead", 64, 192, 7, 12),
            new BulletPicture("dart_red", "Dart", 1, 206, 13, 14),
            new BulletPicture("dart_orange", "Dart", 16, 206, 13, 14),
            new BulletPicture("dart_yellow", "Dart", 31, 206, 13, 14),
            new BulletPicture("dart_green", "Dart", 46, 206, 13, 14),
            new BulletPicture("dart_cyan", "Dart", 61, 206, 13, 14),
            new BulletPicture("dart_blue", "Dart", 76, 206, 13, 14),
            new BulletPicture("dart_pink", "Dart", 91, 206, 13, 14),
            new BulletPicture("dart_white", "Dart", 106, 206, 13, 14),
            new BulletPicture("crystal_red", "Crystal", 1, 222, 11, 17),
            new BulletPicture("crystal_orange", "Crystal", 14, 222, 11, 17),
            new BulletPicture("crystal_yellow", "Crystal", 27, 222, 11, 17),
            new BulletPicture("crystal_green", "Crystal", 40, 222, 11, 17),
            new BulletPicture("crystal_cyan", "Crystal", 53, 222, 11, 17),
            new BulletPicture("crystal_blue", "Crystal", 66, 222, 11, 17),
            new BulletPicture("crystal_pink", "Crystal", 79, 222, 11, 17),
            new BulletPicture("crystal_white", "Crystal", 92, 222, 11, 17),
            new BulletPicture("star_red", "Star", 1, 241, 15, 15),
            new BulletPicture("star_orange", "Star", 18, 241, 15, 15),
            new BulletPicture("star_yellow", "Star", 35, 241, 15, 15),
            new BulletPicture("star_green", "Star", 52, 241, 15, 15),
            new BulletPicture("star_cyan", "Star", 69, 241, 15, 15),
            new BulletPicture("star_blue", "Star", 86, 241, 15, 15),
            new BulletPicture("star_pink", "Star", 103, 241, 15, 15),
            new BulletPicture("star_white", "Star", 120, 241, 15, 15),
            new BulletPicture("flame_red", "Flame", 1, 258, 9, 16),
            new BulletPicture("flame_orange", "Flame", 12, 258, 9, 16),
            new BulletPicture("flame_yellow", "Flame", 23, 258, 9, 16),
            new BulletPicture("flame_green", "Flame", 34, 258, 9, 16),
            new BulletPicture("flame_cyan", "Flame", 45, 258, 9, 16),
            new BulletPicture("flame_blue", "Flame", 56, 258, 9, 16),
            new BulletPicture("flame_pink", "Flame", 67, 258, 9, 16),
            new BulletPicture("flame_white", "Flame", 78, 258, 9, 16),
            new BulletPicture("trail_red", "Trail", 1, 276, 11, 30),
            new BulletPicture("trail_orange", "Trail", 14, 276, 11, 30),
            new BulletPicture("trail_yellow", "Trail", 27, 276, 11, 30),
            new BulletPicture("trail_green", "Trail", 40, 276, 11, 30),
            new BulletPicture("trail_cyan", "Trail", 53, 276, 11, 30),
            new BulletPicture("trail_blue", "Trail", 66, 276, 11, 30),
            new BulletPicture("trail_pink", "Trail", 79, 276, 11, 30),
            new BulletPicture("trail_white", "Trail", 92, 276, 11, 30));

    /** The bullet picture with this name, or null if there isn't one. */
    public static BulletPicture bulletPicture(String name) {
        for (BulletPicture picture : BULLET_PICTURES) {
            if (picture.name.equals(name)) {
                return picture;
            }
        }
        return null;
    }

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
