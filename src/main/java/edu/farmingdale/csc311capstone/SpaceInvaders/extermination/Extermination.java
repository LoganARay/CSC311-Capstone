package edu.farmingdale.csc311capstone.SpaceInvaders.extermination;

import edu.farmingdale.csc311capstone.SpaceInvaders.classic.Alien;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

import static edu.farmingdale.csc311capstone.SpaceInvaders.SpaceInvadersMechanics.PLAYFIELD_HEIGHT;
import static edu.farmingdale.csc311capstone.SpaceInvaders.SpaceInvadersMechanics.PLAYFIELD_WIDTH;
import static edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Stages.STAGES;

/**
 * Game rules and state for Extermination, the bullet-hell game mode. Its pieces (enemies, bullets,
 * waves, items...) each have their own file in this folder.
 *
 * The player ship flies freely in 8 directions, slows down while focused, and holds fire for a
 * steady stream of shots. In the sandbox, enemies (the Space Invaders aliens) are placed by hand to
 * lay out a level. Each one has:
 * - a flight path: waypoints it flies through in order at its own speed, once or on a loop. Any
 *   point (the start too) can be a stop, where the enemy holds still for a set time before going on
 * - a spawn time: how many seconds into the level it shows up
 * - a count: how many enemies fly that path, one behind the other
 * There are two ways to spawn. An enemy that starts off-screen (placed at the edge) flies in from
 * the side; one that starts on screen appears out of nowhere, fading in before it moves.
 * Each group also has a bullet pattern (aimed, fan, ring, spiral or random), which starts out as the
 * alien type's own shot and can be changed. Enemy bullets that touch the ship's tiny hitbox count as
 * a hit. A shot destroys an enemy, and a reset starts the level over.
 *
 * Enemy groups are organised into waves. The first wave starts with the level; each later wave
 * starts once the wave before it is cleared (every enemy spawned and then shot or flown off) or
 * once it has started, and then waits a few seconds. A group's spawn time counts from the start
 * of its own wave, so waves can be timed without knowing how long the player takes.
 *
 * Levels are saved as text (see {@link #saveLevel()} and {@link #loadLevel(String)}) and kept in
 * {@link Stages#STAGES}, so a level designed in the sandbox can be copied and pasted into Stages.java.
 */
public final class Extermination {

    // Player ship
    public static final double PLAYER_SPEED = 260;             // pixels per second
    public static final double FOCUS_SPEED = 110;              // slower while focused, for dodging
    public static final double PLAYER_WIDTH = 24;              // size of the ship drawing
    public static final double PLAYER_HEIGHT = 28;
    public static final double HITBOX_RADIUS = 3;              // only this small dot can be hit
    public static final double PLAYER_START_Y = PLAYFIELD_HEIGHT - 60;

    // Player shots
    public static final double SHOT_SPEED = 700;
    public static final double SHOT_INTERVAL = 0.12;           // seconds between shots while fire is held
    public static final double SHOT_WIDTH = 4;
    public static final double SHOT_HEIGHT = 14;

    // Enemies
    public static final double PICK_RADIUS = 20;               // how close a click must be to pick an enemy
    public static final double ENEMY_SPEED = 120;              // default flight speed, pixels per second
    public static final double MIN_ENEMY_SPEED = 20;
    public static final double MAX_ENEMY_SPEED = 400;
    public static final double EDGE_SNAP = 25;                 // placed this close to an edge, it starts off-screen
    public static final double FOLLOW_SPACING = 40;            // pixels between enemies sharing one path
    public static final int MAX_COUNT = 20;
    public static final double MIN_SPACING = 10;               // px between enemies of a formation
    public static final double MAX_SPACING = 150;
    public static final double FORMATION_TURN_SPEED = 240;     // degrees per second a facing formation turns
    public static final double ENEMY_TURN_SPEED = 540;         // degrees per second an enemy turns to point along its path
    public static final int MAX_REPEATS = 99;                  // extra batches a group can send down its path
    public static final double MIN_REPEAT_GAP = 0.2;           // seconds between batches
    public static final double MAX_REPEAT_GAP = 60;
    public static final int MAX_HEALTH = 300;                  // shots it takes to destroy the toughest tank
    public static final double HIT_FLASH_TIME = 0.08;          // seconds an enemy flashes white after a hit
    public static final double MAX_SPAWN_TIME = 120;           // seconds after the enemy's wave starts
    public static final double MAX_FIRST_SHOT_TIME = 60;       // seconds on screen before the first shot, at most
    public static final double MAX_STOP_TIME = 30;             // seconds an enemy can hold still at a stop
    public static final double MAX_WAVE_WAIT = 30;             // seconds a wave can wait before starting
    public static final double APPEAR_TIME = 0.4;              // seconds an on-screen spawn takes to fade in

    // Enemy bullets
    public static final double BULLET_RADIUS = 4;
    public static final int MAX_BULLETS_PER_SHOT = 200;
    public static final double MIN_BULLET_SPEED = 40;
    public static final double MAX_BULLET_SPEED = 600;
    public static final double MIN_FIRE_INTERVAL = 0.05;      // seconds between shots
    /** Most enemy bullets on screen at once; past this new shots are skipped, so a huge pattern can't freeze the game. */
    public static final int MAX_ENEMY_BULLETS = 4000;
    public static final double MAX_FIRE_INTERVAL = 5;
    public static final double MAX_BULLET_ACCEL = 1000;        // px/s gained (or lost) per second
    public static final double MAX_BULLET_CURVE = 360;         // degrees a bullet turns per second
    public static final double MAX_STEP_TIME = 10;             // seconds after firing a bullet step can happen
    public static final int MAX_BULLET_STEPS = 8;
    public static final double MAX_WAVE_SIZE = 200;            // px a wavy bullet swings to each side, at most
    public static final double MAX_WAVE_RATE = 10;             // side-to-side swings per second, at most
    public static final double OFFSCREEN_GRACE = 6;            // seconds a bullet fired off the screen has to fly onto it
    public static final double MAX_BULLET_AGE = 20;            // seconds before a bullet is removed anyway (e.g. one stopped for good)
    public static final int MAX_PHASES = 24;                   // patterns an enemy can have, layers included
    public static final double MIN_BULLET_SIZE = 2;
    public static final double MAX_BULLET_SIZE = 16;
    /** Picture size limits (1 = the picture fits the hitbox as usual): it only changes the look, never the hitbox. */
    public static final double MIN_PICTURE_SIZE = 0.25;
    public static final double MAX_PICTURE_SIZE = 3;
    public static final int MAX_BOUNCES = 5;
    public static final int MAX_SPLIT = 36;
    public static final double LASER_WARN_TIME = 0.6;          // seconds a laser shows as a thin warning line
    public static final double LASER_TIME = 0.8;               // seconds the beam then lasts
    public static final double LASER_LENGTH = 900;             // long enough to cross the playfield
    public static final double MAX_BEAM_TIME = 30;             // seconds a laser beam can last (long ones make cages)
    public static final double MAX_SWEEP = 360;                // degrees per second the aim can sweep
    public static final double MAX_WALL_WIDTH = 600;           // px, a bit wider than the playfield
    public static final double MAX_PHASE_TIME = 60;

    // Bosses
    public static final double BOSS_SCALE = 2;                 // a boss is drawn (and hit) this many times bigger
    public static final int MAX_CARD_HEALTH = 2000;            // shots to beat one boss attack
    public static final int CARD_HEALTH = 150;                 // a new boss attack's health
    public static final double CARD_TIME = 30;                 // a new boss attack's time limit, s
    public static final double CARD_BREAK = 1.5;               // s between boss attacks: no shooting, can't be hurt
    public static final double MIN_HOP = 0.5;                  // s between a moving boss's hops, at least
    public static final double MAX_HOP = 10;
    public static final double WANDER_RANGE_X = 110;           // px a moving boss strays left/right of its spot
    public static final double WANDER_RANGE_Y = 45;            // px it strays up/down
    public static final int MAX_VOLLEYS = 99;                  // shots a pattern fires per stop, at most
    public static final int MAX_MOVE_POINTS = 16;              // points in one boss attack's movement path
    public static final double BOSS_LEAVE_SPEED = 220;         // px/s it flies up and away when time runs out

    // ================= RUN SETTINGS: lives, bombs, power, score and items. Change any of these freely. =================

    // Lives
    public static final int STARTING_LIVES = 3;                // lives at the start of a run (the ship you fly counts as one)
    public static final int MAX_LIVES = 8;
    /** Each score here gives one extra life the first time the run's score reaches it. */
    public static final long[] EXTRA_LIFE_SCORES = {50_000, 125_000, 250_000, 400_000, 600_000};
    public static final int CONTINUES = 2;                     // continues a run gets; after the last one, out of lives is game over
    public static final int CONTINUE_LIVES = 2;                // lives after continuing
    public static final int CONTINUE_BOMBS = 2;                // bombs after continuing
    public static final double CONTINUE_TIME = 10;             // s to decide on the CONTINUE? screen before it counts as no
    public static final boolean ENEMIES_KILL_ON_TOUCH = true;  // an enemy (or boss) touching the hitbox costs a life
    public static final double ENEMY_TOUCH_SIZE = 0.7;         // how much of an enemy's drawing counts for touching (1 = all of it)
    public static final double DEATH_POWER_LOSS = 25;          // power lost each time the ship is hit
    public static final double DEATH_INVINCIBLE_TIME = 3;      // s the ship can't be hit after it comes back from losing a life
    public static final double DEATH_FREEZE_TIME = 2;          // s everything stops while the ship explodes after a hit
    public static final boolean DEATH_CLEARS_BULLETS = false;  // true: losing a life wipes the bullets off the screen (off: everything keeps going)
    public static final boolean DEATH_RESPAWNS_AT_START = false; // true: the ship comes back at the bottom middle (off: it stays where it was hit)

    // Power: the meter goes from 0 to MAX_POWER and changes how the ship shoots
    public static final double MAX_POWER = 120;
    public static final double SMALL_POWER_VALUE = 3;          // power from a small power box
    public static final double BIG_POWER_VALUE = 12;           // power from a big power box
    /**
     * How the ship shoots at each amount of power. Each row: {power needed, seconds between shots,
     * bullets per shot, px between side-by-side bullets, degrees they fan out}. The last row the
     * power has reached is used. Add rows, or change bullets and speeds, as you like.
     */
    public static final double[][] POWER_LEVELS = {
            {0,   0.120, 1, 0,  0},
            {50,  0.105, 1, 0,  0},
            {90,  0.090, 1, 0,  0},
            {120, 0.090, 2, 14, 0},
    };
    /** At full power the ship fires rockets. With this on, side-by-side rockets take turns (left, right, left...) instead of firing together. */
    public static final boolean MAX_POWER_ALTERNATES = true;
    /** How many hits one rocket counts as. Rockets fire this many times slower, so the total damage stays the same. */
    public static final int ROCKET_DAMAGE = 3;
    /**
     * Flak: when a rocket kills a small enemy or a tank, it explodes. In that instant the explosion destroys
     * every small enemy and tank inside it, and every enemy bullet. Enemies it destroys don't explode again,
     * and bosses aren't hurt by it.
     */
    public static final double FLAK_RADIUS = 36;               // px from the center the explosion reaches
    public static final double FLAK_TIME = 0.48;               // how long the explosion animation plays (seconds)
    public static final double ENEMY_DEATH_TIME = 0.32;        // how long an enemy's death animation plays (seconds)

    // Score
    public static final long SMALL_KILL_SCORE = 100;           // for shooting down a small enemy
    public static final long TANK_KILL_SCORE = 1_000;          // for a tank (TANK_HEALTH or more)
    public static final long BOSS_ATTACK_SCORE = 5_000;        // for beating one boss attack
    public static final long POINT_VALUE_MAX = 1_000;          // a score box picked up at or above the collect line
    public static final long POINT_VALUE_MIN = 300;            // a score box picked up at the very bottom
    public static final long POWER_ITEM_SCORE = 10;            // every power box also gives this
    public static final long FULL_POWER_ITEM_SCORE = 200;      // a small power box at full power gives this instead (big: 4x)

    // What enemies drop
    public static final int TANK_HEALTH = 10;                  // enemies with this much health or more count as tanks
    public static final double SMALL_POWER_CHANCE = 0.30;      // a small enemy's chance to drop a small power box
    public static final double BIG_POWER_CHANCE = 0.04;        // ...a big power box (a rarer roll, checked first)
    public static final double POINT_CHANCE = 0.30;            // ...a score box
    public static final int TANK_POWER_ITEMS = 5;              // small power boxes a tank bursts into
    public static final int TANK_BIG_POWER_ITEMS = 1;          // big power boxes a tank always drops
    public static final int TANK_POINT_ITEMS = 6;              // score boxes a tank bursts into
    public static final int BOSS_ATTACK_POINT_ITEMS = 20;      // score boxes from each beaten boss attack
    public static final int BOSS_ATTACK_POWER_ITEMS = 0;       // small power boxes from each beaten boss attack
    public static final boolean BOSS_ITEMS_FLY_TO_YOU = true;  // a beaten boss attack's items come to the ship by themselves

    // Items (the falling boxes)
    public static final double COLLECT_LINE = PLAYFIELD_HEIGHT * 0.25; // above this line every item flies to the ship
    public static final double ITEM_SIZE = 10;                 // px, a big power box is drawn bigger
    // Items are picked up when they touch the graze zone (GRAZE_RADIUS around the hitbox); they don't drift to the ship
    public static final double ITEM_POP_SPEED = 130;           // px/s a dropped item first jumps up
    public static final double ITEM_GRAVITY = 260;             // px/s gained falling, per second
    public static final double ITEM_FALL_SPEED = 110;          // px/s, the fastest an item falls
    public static final double ITEM_HOMING_SPEED = 650;        // px/s an item flies to the ship
    public static final double BURST_SPREAD = 32;              // px a burst of items scatters around the enemy

    // Grazing: bullets that pass close to the hitbox without touching it score points
    public static final double GRAZE_RADIUS = 20;              // px from the hitbox's centre: a bullet inside this zone grazes
    public static final long GRAZE_SCORE = 50;                 // points for each bullet grazed (each bullet counts once)
    public static final long LASER_GRAZE_SCORE = 50;           // points for grazing a laser beam (once per beam)

    // The run
    public static final int RUN_LEVELS = 3;                    // how many STAGES a run plays in a row (empty stages are skipped)
    public static final double STAGE_CLEAR_TIME = 3;           // s the "STAGE CLEAR" banner shows before the next level
    public static final int SCOREBOARD_SIZE = 10;              // names kept on the scoreboard

    // Bombs (X)
    public static final int STARTING_BOMBS = 2;
    public static final int MAX_BOMBS = 8;
    public static final double BEAM_TIME = 3;                  // s the big beam lasts (bomb while not focused)
    public static final double BEAM_WIDTH = 420;               // px at its widest (the playfield is 560, so a centred ship leaves ~70 px each side)
    public static final double BEAM_FLARE = 110;               // px above the ship over which the beam widens from thin to full width
    public static final double BEAM_SLOWDOWN = 0.35;           // the ship moves at this fraction of its speed while the beam fires
    public static final double BEAM_BOSS_DAMAGE = 60;          // boss attack health the beam takes away each second
    public static final boolean BEAM_CLEARS_BULLETS = true;    // bullets inside the beam vanish
    public static final double BARRIER_RADIUS = 50;            // px around the ship (bomb while focused)
    public static final double BARRIER_HOLD_TIME = 2;          // s the barrier stays around the ship
    public static final double BARRIER_EXPAND_TIME = 0.6;      // s it then takes to grow over the whole screen
    public static final double BOMB_INVINCIBLE_EXTRA = 1;      // s the ship stays safe after a bomb ends


    /** The game runs in fixed steps of 1/60 s, like ZUN's games, so a pattern plays out the same every time. */
    public static final int TICKS_PER_SECOND = 60;
    public static final double TICK = 1.0 / TICKS_PER_SECOND;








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

    private double playerX = PLAYFIELD_WIDTH / 2;
    private double playerY = PLAYER_START_Y;
    private boolean focused = false;
    private double shotCooldown = 0;
    /** Which side fires next when full-power rockets take turns. */
    private int nextShotSide = 0;
    /** How many times the ship has fired so far (for its sound). */
    private int shotsFired = 0;
    /** How many of those shots were full-power rockets (they have their own sound). */
    private int rocketsFired = 0;
    /** How many bullets the enemies have fired so far (for their sound). */
    private int enemyBulletsFired = 0;
    /** Flak explosions playing: {x, y, seconds so far}. */
    private final List<double[]> flaks = new ArrayList<>();
    /** Enemy death animations playing: {x, y, seconds so far, size}. */
    private final List<double[]> deaths = new ArrayList<>();

    /** Player shots. Each one is {x, y, x speed, y speed, kind, power stage}: kind 0 is a bullet, 1 a full-power rocket; power stage is the POWER_LEVELS row it was fired at (picks its picture). */
    private final List<double[]> shots = new ArrayList<>();
    /** The enemies as they were designed: the level layout. */
    private final List<EnemyDesign> layout = new ArrayList<>();
    /** The enemies flying right now. */
    private final List<Enemy> enemies = new ArrayList<>();
    /** Seconds since the level (re)started. */
    private double levelTime = 0;
    /** The waves' settings, in order. There's always at least one. */
    private final List<Wave> waves = new ArrayList<>(List.of(new Wave()));
    /** The wave this run started from (0 unless playing from a later wave). */
    private int firstWave = 0;
    /** When each wave started and was cleared this run, in level time; -1 for not yet. */
    private final List<Double> waveStartTimes = new ArrayList<>();
    private final List<Double> waveClearTimes = new ArrayList<>();
    /** A wave that mustn't start yet even when its turn comes (the boss waiting for the asteroid to pass), or -1. */
    private int heldWave = -1;
    /** Each time the screen was cleared of tanks this run (all shot down or flown off), in level time. */
    private final List<Double> tanksGoneTimes = new ArrayList<>();
    private boolean tanksOnScreen;
    /** How many of each design's enemies have spawned so far this run. */
    private final Map<EnemyDesign, Integer> spawned = new HashMap<>();
    /** When each group was cleared this run (all spawned, none left flying). */
    private final Map<EnemyDesign, Double> groupClearTimes = new HashMap<>();
    // For groups whose next batch waits until the last one is gone: when that batch was gone, and when the batch being sent began
    private final Map<EnemyDesign, Double> batchGoneTimes = new HashMap<>();
    private final Map<EnemyDesign, Double> batchStartTimes = new HashMap<>();
    // When each batch of such a group began, so groups linked to it can send theirs alongside
    private final Map<EnemyDesign, List<Double>> batchHistory = new HashMap<>();
    /** When the first enemy of each group spawned this run. */
    private final Map<EnemyDesign, Double> groupSpawnTimes = new HashMap<>();
    private final List<EnemyBullet> enemyBullets = new ArrayList<>();
    private final List<Laser> lasers = new ArrayList<>();
    /** How many times the ship has been hit this run. */
    private int hits = 0;
    // The run: carried from one level to the next (see startNextLevel)
    private int lives = STARTING_LIVES;
    private int bombs = STARTING_BOMBS;
    private double power = 0;
    private long score = 0;
    private int extraLivesGiven = 0;
    private int continuesLeft = CONTINUES;
    /** Bullets (and beams) grazed this run. */
    private int grazes = 0;
    private boolean outOfLives = false;
    /** Set while a new level of the same run is loaded, so the run isn't reset. */
    private boolean keepRun = false;
    private final List<Item> items = new ArrayList<>();
    /** Seconds left of the beam bomb, and of the barrier bomb (hold, then grow); 0 when none is on. */
    private double beamTimeLeft = 0;
    private double barrierTime = -1;
    private double barrierRadius = 0;
    private final Random dropRandom = new Random();
    /** Seconds left before the ship can be hit again. */
    private double invincibleTimeLeft = 0;
    /** Seconds left of the stop after a hit, while the ship explodes (0 = playing). */
    private double deathFreezeLeft = 0;
    private final Random random = new Random();

    /** Advances the game by one tick (1/60 s). See {@link #update}. */
    public void tick(int dx, int dy, boolean focusHeld, boolean fireHeld) {
        tick(dx, dy, focusHeld, fireHeld, false);
    }

    /** Advances the game by one tick; bombPressed uses a bomb if there's one and none is going off. */
    public void tick(int dx, int dy, boolean focusHeld, boolean fireHeld, boolean bombPressed) {
        if (bombPressed) {
            useBomb(focusHeld);
        }
        update(TICK, dx, dy, focusHeld, fireHeld);
    }

    /**
     * Advances the game by the given time. dx and dy are -1, 0 or 1 from the arrow keys, focusHeld slows
     * the ship down, and fireHeld fires a stream of shots. The game calls it through tick().
     */
    public void update(double deltaSeconds, int dx, int dy, boolean focusHeld, boolean fireHeld) {
        if (deathFreezeLeft > 0) {
            // The ship was hit: everything stops while it explodes, then it comes back (invincible for a while)
            deathFreezeLeft = Math.max(0, deathFreezeLeft - deltaSeconds);
            flaks.removeIf(flak -> (flak[2] += deltaSeconds) >= FLAK_TIME);
            return;
        }
        levelTime += deltaSeconds;
        focused = focusHeld;
        movePlayer(deltaSeconds, dx, dy);

        shotCooldown = Math.max(0, shotCooldown - deltaSeconds);
        if (fireHeld && shotCooldown == 0) {
            fireShots();
        }
        for (double[] shot : shots) {
            shot[0] += shot[2] * deltaSeconds;
            shot[1] += shot[3] * deltaSeconds;
        }
        shots.removeIf(shot -> shot[1] + SHOT_HEIGHT / 2 < 0 || shot[0] < -SHOT_WIDTH || shot[0] > PLAYFIELD_WIDTH + SHOT_WIDTH);

        updateWaves();
        spawnDueEnemies();
        for (Enemy enemy : enemies) {
            enemy.fly(deltaSeconds);
            for (int layer : enemy.layersReadyToFire(deltaSeconds)) {
                fire(enemy, layer);
            }
            if (enemy.takeAttackEnded()) {
                clearEnemyBullets();
            }
        }
        enemies.removeIf(Enemy::hasLeftScreen);
        shots.removeIf(this::hitEnemy);
        flaks.removeIf(flak -> (flak[2] += deltaSeconds) >= FLAK_TIME);
        deaths.removeIf(death -> (death[2] += deltaSeconds) >= ENEMY_DEATH_TIME);
        boolean tanksNow = enemies.stream().anyMatch(enemy -> !enemy.getDesign().isBoss() && enemy.getDesign().getHealth() >= TANK_HEALTH);
        if (tanksOnScreen && !tanksNow) {
            tanksGoneTimes.add(levelTime);
        }
        tanksOnScreen = tanksNow;
        updateBombs(deltaSeconds);
        moveEnemyBullets(deltaSeconds);
        moveItems(deltaSeconds);
    }

    // ---- The run: power, score, lives, items and bombs

    /**
     * A rocket killed a small enemy or a tank: a flak explosion where it was. In that instant it destroys every
     * small enemy and tank inside FLAK_RADIUS (they play their normal death, no new explosion) and every enemy bullet.
     */
    private void flakExplosion(double x, double y) {
        deaths.remove(deaths.size() - 1); // the explosion shows instead of the killed enemy's own death animation
        flaks.add(new double[]{x, y, 0});
        for (Enemy enemy : new ArrayList<>(enemies)) {
            if (enemy.getDesign().isBoss() || enemy.isAppearing()
                    || Math.hypot(enemy.getX() - x, enemy.getY() - y) > FLAK_RADIUS) {
                continue;
            }
            enemies.remove(enemy);
            enemyDestroyed(enemy);
        }
        enemyBullets.removeIf(b -> Math.hypot(b.getX() - x, b.getY() - y) < FLAK_RADIUS + b.getRadius());
    }

    /** The row of POWER_LEVELS the ship's power has reached. */
    public int getPowerLevel() {
        int level = 0;
        for (int i = 0; i < POWER_LEVELS.length; i++) {
            if (power >= POWER_LEVELS[i][0]) level = i;
        }
        return level;
    }

    /** How many times the ship has fired so far; it goes up by one for each shot (all its bullets together). */
    public int getShotsFired() {
        return shotsFired;
    }

    /** How many of the ship's shots so far were full-power rockets. */
    public int getRocketsFired() {
        return rocketsFired;
    }

    /** How many bullets the enemies have fired so far (pieces from a bullet splitting don't count). */
    public int getEnemyBulletsFired() {
        return enemyBulletsFired;
    }

    /** Fires one shot as the power level says: one or more bullets, side by side and/or fanned out. */
    private void fireShots() {
        double[] level = POWER_LEVELS[getPowerLevel()];
        int count = Math.max(1, (int) level[2]);
        boolean fullPower = power >= MAX_POWER;
        // Full-power rockets can take turns: one side per shot, twice as often, so the damage stays the same
        boolean takeTurns = fullPower && MAX_POWER_ALTERNATES && count > 1;
        for (int i = 0; i < count; i++) {
            if (takeTurns && i != nextShotSide % count) {
                continue;
            }
            double t = count == 1 ? 0 : i / (count - 1.0) - 0.5; // -0.5 .. 0.5 across the bullets
            double x = playerX + t * level[3] * (count - 1);
            double angle = Math.toRadians(-90 + t * level[4]);
            shots.add(new double[]{x, playerY - PLAYER_HEIGHT / 2, Math.cos(angle) * SHOT_SPEED, Math.sin(angle) * SHOT_SPEED,
                    fullPower ? 1 : 0, getPowerLevel()});
        }
        nextShotSide = (nextShotSide + 1) % count;
        shotsFired++;
        if (fullPower) {
            rocketsFired++;
        }
        shotCooldown = (takeTurns ? level[1] / count : level[1]) * (fullPower ? ROCKET_DAMAGE : 1);
    }

    private void addScore(long points) {
        score += points;
        while (extraLivesGiven < EXTRA_LIFE_SCORES.length && score >= EXTRA_LIFE_SCORES[extraLivesGiven]) {
            extraLivesGiven++;
            lives = Math.min(MAX_LIVES, lives + 1);
            outOfLives = false;
        }
    }

    /** The ship was hit: a life and some power are lost, and it gets a moment where it can't be hit. */
    private void loseLife() {
        hits++;
        lives = Math.max(0, lives - 1);
        if (lives == 0) {
            outOfLives = true;
        }
        power = Math.max(0, power - DEATH_POWER_LOSS);
        invincibleTimeLeft = DEATH_INVINCIBLE_TIME; // counts down only once the stop below is over
        deathFreezeLeft = DEATH_FREEZE_TIME;
        flaks.add(new double[]{playerX, playerY, 0}); // the ship explodes (the flak explosion's picture for now)
        if (DEATH_CLEARS_BULLETS) {
            clearEnemyBullets();
        }
        if (DEATH_RESPAWNS_AT_START) {
            playerX = PLAYFIELD_WIDTH / 2;
            playerY = PLAYER_START_Y;
        }
    }

    /** A non-boss enemy was shot down (or caught in the beam): score and its drops. */
    private void enemyDestroyed(Enemy enemy) {
        double x = enemy.getX();
        double y = enemy.getY();
        deaths.add(new double[]{x, y, 0, enemy.getDesign().getScale()});
        if (enemy.getDesign().getHealth() >= TANK_HEALTH) {
            addScore(TANK_KILL_SCORE);
            dropBurst(x, y, ItemType.BIG_POWER, TANK_BIG_POWER_ITEMS, false);
            dropBurst(x, y, ItemType.SMALL_POWER, TANK_POWER_ITEMS, false);
            dropBurst(x, y, ItemType.POINT, TANK_POINT_ITEMS, false);
            return;
        }
        addScore(SMALL_KILL_SCORE);
        double roll = dropRandom.nextDouble();
        if (roll < BIG_POWER_CHANCE) {
            dropBurst(x, y, ItemType.BIG_POWER, 1, false);
        } else if (roll < BIG_POWER_CHANCE + SMALL_POWER_CHANCE) {
            dropBurst(x, y, ItemType.SMALL_POWER, 1, false);
        } else if (roll < BIG_POWER_CHANCE + SMALL_POWER_CHANCE + POINT_CHANCE) {
            dropBurst(x, y, ItemType.POINT, 1, false);
        }
    }

    /** A boss attack was beaten: its score, and a burst of items. */
    private void bossAttackBeaten(Enemy boss) {
        addScore(BOSS_ATTACK_SCORE);
        dropBurst(boss.getX(), boss.getY(), ItemType.POINT, BOSS_ATTACK_POINT_ITEMS, BOSS_ITEMS_FLY_TO_YOU);
        dropBurst(boss.getX(), boss.getY(), ItemType.SMALL_POWER, BOSS_ATTACK_POWER_ITEMS, BOSS_ITEMS_FLY_TO_YOU);
    }

    /** Drops items around a spot; a single one drops right there. At full power, power items drop as point items. */
    private void dropBurst(double x, double y, ItemType type, int count, boolean flyToShip) {
        if (power >= MAX_POWER && (type == ItemType.SMALL_POWER || type == ItemType.BIG_POWER)) {
            type = ItemType.POINT;
        }
        for (int i = 0; i < count; i++) {
            double ix = x, iy = y;
            if (count > 1 || type == ItemType.BIG_POWER && flyToShip) {
                ix += (dropRandom.nextDouble() * 2 - 1) * BURST_SPREAD;
                iy += (dropRandom.nextDouble() * 2 - 1) * BURST_SPREAD;
            }
            Item item = new Item(type, Math.max(5, Math.min(PLAYFIELD_WIDTH - 5, ix)), Math.max(5, iy));
            item.vy = -ITEM_POP_SPEED * (count > 1 ? 0.6 + dropRandom.nextDouble() * 0.8 : 1);
            item.homing = flyToShip;
            item.fullValue = flyToShip; // sent to the ship: worth as much as if caught at the top
            items.add(item);
        }
    }

    /** Drops a bomb from the top of the screen (a wave set to give one was cleared). */
    private void dropBombFromTop() {
        Item bomb = new Item(ItemType.BOMB, PLAYFIELD_WIDTH / 2, -ITEM_SIZE);
        bomb.vy = ITEM_FALL_SPEED;
        items.add(bomb);
    }

    /** Moves the items: they hop up and fall, and fly to the ship only above the collect line or when a boss sends them. */
    private void moveItems(double deltaSeconds) {
        boolean collectAll = playerY < COLLECT_LINE;
        for (Item item : items) {
            double dx = playerX - item.x;
            double dy = playerY - item.y;
            double distance = Math.hypot(dx, dy);
            if (collectAll && !item.homing) {
                item.homing = true;
                item.fullValue = true; // collected at the top: score boxes are worth the most
            }
            if (item.homing) {
                double step = Math.min(distance, ITEM_HOMING_SPEED * deltaSeconds);
                if (distance > 0) {
                    item.x += dx / distance * step;
                    item.y += dy / distance * step;
                }
            } else {
                item.vy = Math.min(ITEM_FALL_SPEED, item.vy + ITEM_GRAVITY * deltaSeconds);
                item.y += item.vy * deltaSeconds;
            }
        }
        items.removeIf(item -> {
            if (Math.hypot(playerX - item.x, playerY - item.y) < GRAZE_RADIUS + ITEM_SIZE / 2) {
                collect(item);
                return true;
            }
            return !item.homing && item.y > PLAYFIELD_HEIGHT + ITEM_SIZE * 2;
        });
    }

    private void collect(Item item) {
        switch (item.type) {
            case SMALL_POWER, BIG_POWER -> {
                boolean big = item.type == ItemType.BIG_POWER;
                if (power >= MAX_POWER) {
                    addScore(FULL_POWER_ITEM_SCORE * (big ? 4 : 1));
                } else {
                    power = Math.min(MAX_POWER, power + (big ? BIG_POWER_VALUE : SMALL_POWER_VALUE));
                    addScore(POWER_ITEM_SCORE);
                }
            }
            case POINT -> {
                // Worth the most at the top of the screen, less the lower it's caught
                double height = item.fullValue ? 1
                        : Math.max(0, Math.min(1, (PLAYFIELD_HEIGHT - item.y) / (PLAYFIELD_HEIGHT - COLLECT_LINE)));
                addScore(Math.round(POINT_VALUE_MIN + (POINT_VALUE_MAX - POINT_VALUE_MIN) * height));
            }
            case BOMB -> bombs = Math.min(MAX_BOMBS, bombs + 1);
        }
    }

    /**
     * Uses a bomb if there's one left and none is going off. Not focused: a wide beam straight up
     * that destroys every enemy in it and hurts bosses. Focused: a barrier around the ship that
     * then grows over the whole screen, wiping out every bullet (enemies are left alone).
     */
    private void useBomb(boolean focusedNow) {
        if (bombs <= 0 || isBombGoingOff()) {
            return;
        }
        bombs--;
        if (focusedNow) {
            barrierTime = 0;
            barrierRadius = BARRIER_RADIUS;
            invincibleTimeLeft = Math.max(invincibleTimeLeft, BARRIER_HOLD_TIME + BARRIER_EXPAND_TIME + BOMB_INVINCIBLE_EXTRA);
        } else {
            beamTimeLeft = BEAM_TIME;
            invincibleTimeLeft = Math.max(invincibleTimeLeft, BEAM_TIME + BOMB_INVINCIBLE_EXTRA);
        }
    }

    private void updateBombs(double deltaSeconds) {
        if (beamTimeLeft > 0) {
            beamTimeLeft = Math.max(0, beamTimeLeft - deltaSeconds);
            for (Enemy enemy : new ArrayList<>(enemies)) {
                double scale = enemy.getDesign().getScale();
                boolean inBeam = !enemy.isAppearing() && enemy.getY() < playerY
                        && enemy.getY() > -Alien.HEIGHT * scale / 2
                        && Math.abs(enemy.getX() - playerX) < beamHalfWidth(enemy.getY()) + Alien.WIDTH * scale / 2;
                if (!inBeam) continue;
                if (enemy.getDesign().isBoss()) {
                    enemy.beamDamageOwed += BEAM_BOSS_DAMAGE * deltaSeconds;
                    int whole = (int) enemy.beamDamageOwed;
                    if (whole > 0) {
                        enemy.beamDamageOwed -= whole;
                        boolean destroyed = enemy.takeHit(whole);
                        afterBossHit(enemy, destroyed);
                    }
                } else {
                    enemies.remove(enemy);
                    enemyDestroyed(enemy);
                }
            }
            if (BEAM_CLEARS_BULLETS) {
                enemyBullets.removeIf(b -> b.getY() < playerY + 10 && Math.abs(b.getX() - playerX) < beamHalfWidth(b.getY()) + b.getRadius());
            }
        }
        if (barrierTime >= 0) {
            barrierTime += deltaSeconds;
            if (barrierTime <= BARRIER_HOLD_TIME) {
                barrierRadius = BARRIER_RADIUS;
            } else {
                double grow = Math.min(1, (barrierTime - BARRIER_HOLD_TIME) / BARRIER_EXPAND_TIME);
                double screen = Math.hypot(PLAYFIELD_WIDTH, PLAYFIELD_HEIGHT);
                barrierRadius = BARRIER_RADIUS + (screen - BARRIER_RADIUS) * grow;
            }
            double r = barrierRadius;
            enemyBullets.removeIf(b -> Math.hypot(b.getX() - playerX, b.getY() - playerY) < r + b.getRadius());
            if (barrierTime >= BARRIER_HOLD_TIME + BARRIER_EXPAND_TIME) {
                clearEnemyBullets(); // it has covered the whole screen: lasers go too
                barrierTime = -1;
                barrierRadius = 0;
            }
        }
    }

    /** After a boss takes damage: its beaten attack's items, the bullets cleared, and removed if destroyed. */
    private void afterBossHit(Enemy boss, boolean destroyed) {
        if (boss.takeAttackBeaten()) {
            bossAttackBeaten(boss);
        }
        if (destroyed) {
            enemies.remove(boss);
        }
        if (boss.takeAttackEnded()) {
            clearEnemyBullets();
        }
    }

    /**
     * Half the beam's width at a height on the screen: thin at the ship, flaring out like a bell over
     * BEAM_FLARE px, then BEAM_WIDTH wide all the way up. 0 below the ship.
     */
    public double beamHalfWidth(double y) {
        double above = playerY - y;
        if (above < 0) {
            return 0;
        }
        double t = Math.min(1, above / BEAM_FLARE);
        double bell = 1 - (1 - t) * (1 - t); // eases out: widens fast, then levels off
        return (12 + (BEAM_WIDTH / 2 - 12) * bell);
    }

    /** True while a bomb (the beam or the barrier) is going off. */
    public boolean isBombGoingOff() {
        return beamTimeLeft > 0 || barrierTime >= 0;
    }

    /** Seconds left of the beam bomb, or 0. */
    public double getBeamTimeLeft() {
        return beamTimeLeft;
    }

    /** The barrier bomb's radius right now, or 0 when there's none. */
    public double getBarrierRadius() {
        return barrierTime >= 0 ? barrierRadius : 0;
    }

    public List<Item> getItems() {
        return items;
    }

    public int getLives() {
        return lives;
    }

    public int getBombs() {
        return bombs;
    }

    public double getPower() {
        return power;
    }

    /** Sets the power meter (0 to MAX_POWER). For testing in the sandbox. */
    public void setPower(double value) {
        power = Math.max(0, Math.min(MAX_POWER, value));
    }

    public long getScore() {
        return score;
    }

    public int getContinuesLeft() {
        return continuesLeft;
    }

    /**
     * Uses a continue after the last life is lost: the ship comes back with CONTINUE_LIVES lives and
     * CONTINUE_BOMBS bombs, and the score is kept. False when there are none left.
     */
    public boolean useContinue() {
        if (continuesLeft <= 0) {
            return false;
        }
        continuesLeft--;
        lives = CONTINUE_LIVES;
        bombs = CONTINUE_BOMBS;
        outOfLives = false;
        invincibleTimeLeft = DEATH_INVINCIBLE_TIME;
        clearEnemyBullets();
        return true;
    }

    /** Bullets grazed this run. */
    public int getGrazes() {
        return grazes;
    }

    /** The levels a run plays, in order: the first RUN_LEVELS STAGES, skipping empty ones. */
    public static List<String> runLevels() {
        List<String> levels = new ArrayList<>();
        for (int i = 0; i < Math.min(RUN_LEVELS, STAGES.length); i++) {
            if (!STAGES[i].isBlank()) {
                levels.add(STAGES[i]);
            }
        }
        return levels;
    }

    /** True once the last life is lost. (In the sandbox the game just keeps going.) */
    public boolean isOutOfLives() {
        return outOfLives;
    }

    /** Starts a new run: lives, bombs, power and score back to how a run begins. */
    public void resetRun() {
        lives = STARTING_LIVES;
        bombs = STARTING_BOMBS;
        power = 0;
        score = 0;
        extraLivesGiven = 0;
        continuesLeft = CONTINUES;
        grazes = 0;
        outOfLives = false;
        items.clear();
        beamTimeLeft = 0;
        barrierTime = -1;
        barrierRadius = 0;
    }

    /** Loads the next level of a run, keeping the lives, bombs, power and score. */
    public void startNextLevel(String text) {
        keepRun = true;
        try {
            loadLevel(text);
        } finally {
            keepRun = false;
        }
        playerX = PLAYFIELD_WIDTH / 2;
        playerY = PLAYER_START_Y;
    }




    /** Fires one shot of one of the enemy's patterns (its phase at that index) from where it is. */
    private void fire(Enemy enemy, int layer) {
        ShotPhase design = enemy.getDesign().getPhases().get(layer);
        int count = design.getBulletCount();
        double speed = design.getBulletSpeed();
        double spread = Math.toRadians(design.getSpread());
        // Bullets come from the enemy, or from the pattern's own spot on the screen
        double fromX = design.hasFromSpot() ? design.getFromX() : enemy.getX();
        double fromY = design.hasFromSpot() ? design.getFromY() : enemy.getY();
        double aim = aimAngle(enemy, design, layer, fromX, fromY);
        switch (design.getPattern()) {
            case AIMED -> {
                // A line of bullets: same direction, each a little faster than the one before
                for (int i = 0; i < count; i++) {
                    addEnemyBullet(fromX, fromY, design, aim, speed * (1 + 0.15 * i));
                }
            }
            case FAN -> {
                for (int i = 0; i < count; i++) {
                    double offset = count == 1 ? 0 : -spread / 2 + spread * i / (count - 1);
                    addEnemyBullet(fromX, fromY, design, aim + offset, speed);
                }
            }
            case RING, SPIRAL -> {
                // Starts at the aim (straight down unless changed); a spiral's start turns a bit more after every shot
                double start = aim + Math.toRadians(enemy.getSpinAngle(layer));
                for (int i = 0; i < count; i++) {
                    addEnemyBullet(fromX, fromY, design, start + 2 * Math.PI * i / count, speed);
                }
                if (design.getPattern() == Pattern.SPIRAL) {
                    enemy.addSpin(layer, design.getSpin());
                }
            }
            case RANDOM -> {
                for (int i = 0; i < count; i++) {
                    double offset = (random.nextDouble() - 0.5) * spread;
                    addEnemyBullet(fromX, fromY, design, aim + offset, speed * (0.7 + random.nextDouble() * 0.6));
                }
            }
            case LASER -> {
                // The beams keep following the sweep, so they drag across the screen as they last
                double sweepNow = Math.toRadians(design.sweepAngle(enemy.getPhaseTime()));
                boolean allAround = spread >= 2 * Math.PI - 1e-9;
                for (int i = 0; i < count; i++) {
                    double offset = count == 1 ? 0
                            : allAround ? 2 * Math.PI * i / count
                            : -spread / 2 + spread * i / (count - 1);
                    lasers.add(new Laser(enemy, aim - sweepNow + offset, design, enemy.getPhaseTime()));
                }
            }
            case WALL -> {
                // A line across the direction it flies, centred on the enemy
                double width = design.getWallWidth();
                double acrossX = -Math.sin(aim);
                double acrossY = Math.cos(aim);
                for (int i = 0; i < count; i++) {
                    double along = count == 1 ? 0 : -width / 2 + width * i / (count - 1);
                    addEnemyBullet(fromX + acrossX * along, fromY + acrossY * along, aim, speed, design);
                    if (design.getWave() > 0 && !enemyBullets.isEmpty()) {
                        // A wavy wall bends like a snake: each bullet a little further along the wave
                        enemyBullets.get(enemyBullets.size() - 1).wavePhase = 2 * Math.PI * i / count;
                    }
                }
            }
            case NONE -> { }
        }
    }

    private void addEnemyBullet(double x, double y, ShotPhase phase, double angle, double speed) {
        addEnemyBullet(x, y, angle, speed, phase);
    }

    private void addEnemyBullet(double x, double y, double angle, double speed, ShotPhase phase) {
        if (enemyBullets.size() >= MAX_ENEMY_BULLETS) {
            return;
        }
        enemyBullets.add(new EnemyBullet(x, y, speed, angle, phase));
        enemyBulletsFired++;
    }

    /** The direction the enemy shoots in right now, in radians: its phase's aim, turned by the sweep. */
    private double aimAngle(Enemy enemy, ShotPhase phase, int layer, double fromX, double fromY) {
        double base = switch (phase.getAim()) {
            case PLAYER -> Math.atan2(playerY - fromY, playerX - fromX);
            case ONCE -> enemy.lockAim(layer, Math.atan2(playerY - fromY, playerX - fromX));
            case FIXED -> Math.toRadians(phase.getDirection());
        };
        return base + Math.toRadians(phase.sweepAngle(enemy.getPhaseTime()));
    }

    /** Moves the enemy bullets, drops the ones that left the screen, and checks them against the hitbox. */
    private void moveEnemyBullets(double deltaSeconds) {
        invincibleTimeLeft = Math.max(0, invincibleTimeLeft - deltaSeconds);
        List<EnemyBullet> splits = new ArrayList<>();
        for (EnemyBullet bullet : enemyBullets) {
            bullet.move(deltaSeconds, playerX, playerY, splits);
        }
        for (EnemyBullet piece : splits) {
            if (enemyBullets.size() < MAX_ENEMY_BULLETS) {
                enemyBullets.add(piece);
            }
        }
        for (Laser laser : lasers) {
            laser.update(deltaSeconds);
        }
        lasers.removeIf(Laser::isOver);
        // A bullet that curves can come back, so it gets a margin before it counts as gone
        double margin = BULLET_RADIUS + 40;
        for (EnemyBullet b : enemyBullets) {
            if (b.getX() >= -margin && b.getX() <= PLAYFIELD_WIDTH + margin && b.getY() >= -margin && b.getY() <= PLAYFIELD_HEIGHT + margin) {
                b.entered = true;
            }
        }
        // One fired from off the screen (like the end of a wall fired from an edge) gets a few seconds to fly in
        enemyBullets.removeIf(b -> (b.entered || b.getAge() > OFFSCREEN_GRACE)
                && (b.getX() < -margin || b.getX() > PLAYFIELD_WIDTH + margin
                || b.getY() < -margin || b.getY() > PLAYFIELD_HEIGHT + margin) || b.getAge() > MAX_BULLET_AGE);
        if (invincibleTimeLeft > 0) {
            return;
        }
        // Grazing: the first time a bullet comes inside the graze zone it scores (each one once)
        for (EnemyBullet bullet : enemyBullets) {
            if (!bullet.grazed && Math.hypot(bullet.getX() - playerX, bullet.getY() - playerY) < bullet.getRadius() + GRAZE_RADIUS) {
                bullet.grazed = true;
                grazes++;
                addScore(GRAZE_SCORE);
            }
        }
        for (Laser laser : lasers) {
            if (!laser.grazed && laser.touches(playerX, playerY, GRAZE_RADIUS)) {
                laser.grazed = true;
                grazes++;
                addScore(LASER_GRAZE_SCORE);
            }
        }
        for (EnemyBullet bullet : enemyBullets) {
            // Only the tiny hitbox counts, so bullets can graze the ship drawing
            if (Math.hypot(bullet.getX() - playerX, bullet.getY() - playerY) < bullet.getRadius() + HITBOX_RADIUS) {
                enemyBullets.remove(bullet);
                loseLife();
                return;
            }
        }
        for (Laser laser : lasers) {
            if (laser.touches(playerX, playerY, HITBOX_RADIUS)) {
                loseLife();
                return;
            }
        }
        if (ENEMIES_KILL_ON_TOUCH) {
            // Flying into an enemy's body is a hit too (not while it's still fading in)
            for (Enemy enemy : enemies) {
                double scale = enemy.getDesign().getScale();
                if (!enemy.isAppearing()
                        && Math.abs(enemy.getX() - playerX) < Alien.WIDTH * scale * ENEMY_TOUCH_SIZE / 2 + HITBOX_RADIUS
                        && Math.abs(enemy.getY() - playerY) < Alien.HEIGHT * scale * ENEMY_TOUCH_SIZE / 2 + HITBOX_RADIUS) {
                    loseLife();
                    return;
                }
            }
        }
    }

    /**
     * Marks waves that have been cleared, and starts the next wave once its rule allows: the first
     * wave of the run after its wait, and every other wave after the previous one is cleared (or
     * has started) plus its wait. Waves start in order.
     */
    private void updateWaves() {
        while (waveStartTimes.size() < waves.size()) {
            waveStartTimes.add(-1.0);
            waveClearTimes.add(-1.0);
        }
        for (int k = firstWave; k < waves.size(); k++) {
            if (isWaveStarted(k) && waveClearTimes.get(k) < 0 && isWaveDone(k)) {
                waveClearTimes.set(k, levelTime);
                if (waves.get(k).isDropsBomb()) {
                    dropBombFromTop();
                }
            }
        }
        for (int k = firstWave; k < waves.size(); k++) {
            if (isWaveStarted(k)) {
                continue;
            }
            if (k == heldWave) {
                break; // held back for now; it starts as soon as it's let go
            }
            Wave wave = waves.get(k);
            double readyAt;
            if (k == firstWave) {
                readyAt = k == 0 ? wave.getWait() : 0; // playing from a later wave starts it right away
            } else if (wave.isAfterCleared()) {
                readyAt = waveClearTimes.get(k - 1) < 0 ? -1 : waveClearTimes.get(k - 1) + wave.getWait();
            } else {
                readyAt = waveStartTimes.get(k - 1) < 0 ? -1 : waveStartTimes.get(k - 1) + wave.getWait();
            }
            if (readyAt >= 0 && levelTime >= readyAt) {
                waveStartTimes.set(k, levelTime);
            } else {
                break; // later waves wait for this one
            }
        }
    }

    /** True when every enemy of the wave has spawned and none of them is still flying. */
    private boolean isWaveDone(int wave) {
        for (EnemyDesign design : layout) {
            if (design.getWave() == wave && spawned.getOrDefault(design, 0) < totalToSend(design)) {
                return false;
            }
        }
        for (Enemy enemy : enemies) {
            if (enemy.getDesign().getWave() == wave) {
                return false;
            }
        }
        return true;
    }

    /**
     * Spawns every enemy whose time has come. A group's spawn time counts from the start of its wave,
     * or, for a group that follows another, from the moment that group was cleared.
     */
    private void spawnDueEnemies() {
        for (EnemyDesign design : layout) {
            int wave = design.getWave();
            if (!isWaveStarted(wave) || groupClearTimes.containsKey(design)) {
                continue;
            }
            if (spawned.getOrDefault(design, 0) >= totalToSend(design)
                    && enemies.stream().noneMatch(enemy -> enemy.getDesign() == design)) {
                groupClearTimes.put(design, levelTime);
            }
        }
        for (EnemyDesign design : layout) {
            int wave = design.getWave();
            if (!isWaveStarted(wave)) {
                continue;
            }
            double startTime = waveStartTimes.get(wave);
            EnemyDesign leader = design.getFollows();
            if (leader != null) {
                // It counts from when the group it waits for is cleared, or (if set) when it first spawns
                Map<EnemyDesign, Double> times = design.isFollowsSpawn() ? groupSpawnTimes : groupClearTimes;
                if (!times.containsKey(leader)) {
                    continue; // still waiting for the group it follows
                }
                startTime = times.get(leader);
            }
            double timeInWave = levelTime - startTime;
            int count = spawned.getOrDefault(design, 0);
            int total = totalToSend(design);
            boolean timed = !design.isRepeatAfterGone() && design.getUntil() == null;
            while (count < total) {
                if (timed) {
                    // Every batch on the wave's timer
                    if (timeInWave < design.spawnTimeOf(count)) {
                        break;
                    }
                } else {
                    int perBatch = design.getCount();
                    int first = count / perBatch * perBatch; // the first enemy of this batch
                    if (count > 0 && !batchStartTimes.containsKey(design)) {
                        // Switched to this while the run was going: carry on from where its timer had the last batch
                        int lastFirst = (count - 1) / perBatch * perBatch;
                        batchStartTimes.put(design, startTime + design.spawnTimeOf(lastFirst));
                    }
                    if (count == first) {
                        if (count == 0) {
                            if (timeInWave < design.spawnTimeOf(0)) {
                                break;
                            }
                            batchStartTimes.put(design, startTime + design.spawnTimeOf(0));
                            batchHistory.computeIfAbsent(design, d -> new ArrayList<>()).add(startTime + design.spawnTimeOf(0));
                        } else {
                            double sinceLast = levelTime - batchStartTimes.get(design);
                            EnemyDesign pairedWith = linkedLeader(design);
                            if (pairedWith != null) {
                                // Linked to the group it follows: each batch comes when that group's batch does
                                List<Double> leaderBatches = batchHistory.getOrDefault(pairedWith, List.of());
                                int batch = count / perBatch;
                                if (leaderBatches.size() <= batch || levelTime < leaderBatches.get(batch) + design.spawnTimeOf(0)) {
                                    break;
                                }
                            } else if (design.isRepeatAfterGone()) {
                                // The next batch waits until the last one (and any group linked to it) is shot down or has flown off, then the gap
                                List<EnemyDesign> linked = linkedGroups(design);
                                if (enemies.stream().anyMatch(enemy -> linked.contains(enemy.getDesign()))) {
                                    batchGoneTimes.remove(design);
                                    break;
                                }
                                batchGoneTimes.putIfAbsent(design, levelTime);
                                if (levelTime < batchGoneTimes.get(design) + design.getRepeatGap()) {
                                    break;
                                }
                            } else if (sinceLast < design.spawnTimeOf(first) - design.spawnTimeOf(first - perBatch)) {
                                break; // on the timer, a gap after the batch before
                            }
                            batchGoneTimes.remove(design);
                            batchStartTimes.put(design, levelTime);
                            batchHistory.computeIfAbsent(design, d -> new ArrayList<>()).add(levelTime);
                        }
                    } else if (levelTime < batchStartTimes.get(design) + design.spawnTimeOf(count) - design.spawnTimeOf(first)) {
                        break; // the rest of a line follow on
                    }
                }
                groupSpawnTimes.putIfAbsent(design, levelTime);
                enemies.add(new Enemy(design, count % design.getCount())); // its place within its batch
                count++;
            }
            spawned.put(design, count);
        }
    }

    /**
     * The group this one is linked to: both send their next batch only when both are gone. That's
     * a group set to "when gone" that follows another "when gone" group from when it spawns.
     */
    private static EnemyDesign linkedLeader(EnemyDesign design) {
        EnemyDesign leader = design.getFollows();
        if (leader != null && design.isFollowsSpawn() && design.isRepeatAfterGone() && leader.isRepeatAfterGone()) {
            return leader;
        }
        return null;
    }

    /** The first group of a chain of linked groups (see {@link #linkedLeader}). */
    private static EnemyDesign linkedRoot(EnemyDesign design) {
        for (int i = 0; i < 100 && linkedLeader(design) != null; i++) {
            design = linkedLeader(design);
        }
        return design;
    }

    /** The group and every group linked to it, directly or through others. */
    private List<EnemyDesign> linkedGroups(EnemyDesign root) {
        List<EnemyDesign> groups = new ArrayList<>(List.of(root));
        for (int i = 0; i < groups.size(); i++) {
            for (EnemyDesign d : layout) {
                if (linkedLeader(d) == groups.get(i) && !groups.contains(d)) {
                    groups.add(d);
                }
            }
        }
        return groups;
    }

    /**
     * How many enemies the group sends this run. One that keeps coming until another group is gone
     * sends batch after batch until then, and finishes the batch it's on.
     */
    private int totalToSend(EnemyDesign design) {
        EnemyDesign until = design.getUntil();
        if (until == null) {
            return design.getTotalCount();
        }
        for (EnemyDesign group : linkedGroups(linkedRoot(until))) {
            if (!groupClearTimes.containsKey(group)) {
                return Integer.MAX_VALUE; // that group, or one linked to it, is still going
            }
        }
        int sent = spawned.getOrDefault(design, 0);
        int perBatch = design.getCount();
        return (sent + perBatch - 1) / perBatch * perBatch;
    }

    public boolean isWaveStarted(int wave) {
        return wave < waveStartTimes.size() && waveStartTimes.get(wave) >= 0;
    }

    public boolean isWaveCleared(int wave) {
        return wave < waveClearTimes.size() && waveClearTimes.get(wave) >= 0;
    }

    /** The level time when the wave started this run, or -1 if it hasn't. */
    public double getWaveStartTime(int wave) {
        return isWaveStarted(wave) ? waveStartTimes.get(wave) : -1;
    }

    /** The level time when the wave was cleared this run, or -1 if it hasn't been. */
    public double getWaveClearTime(int wave) {
        return isWaveCleared(wave) ? waveClearTimes.get(wave) : -1;
    }

    /** Each time the screen was cleared of tanks this run (all shot down or flown off), in level time, in order. */
    public List<Double> getTanksGoneTimes() {
        return tanksGoneTimes;
    }

    /** Keeps a wave from starting until this is set back to -1 (or to another wave). */
    public void setHeldWave(int wave) {
        heldWave = wave;
    }

    /** The latest wave that has started this run, or -1 before the first one starts. */
    public int getRunningWave() {
        int running = -1;
        for (int k = firstWave; k < waves.size(); k++) {
            if (isWaveStarted(k)) running = k;
        }
        return running;
    }

    /** Seconds since the given wave started, or 0 if it hasn't. */
    public double getTimeInWave(int wave) {
        return isWaveStarted(wave) ? levelTime - waveStartTimes.get(wave) : 0;
    }

    /** True once every wave of the run has been cleared. */
    public boolean isLevelClear() {
        for (int k = firstWave; k < waves.size(); k++) {
            if (!isWaveCleared(k)) return false;
        }
        return true;
    }

    public List<Wave> getWaves() {
        return waves;
    }

    /** Adds an empty wave at the end and returns its index. */
    public int addWave() {
        waves.add(new Wave());
        return waves.size() - 1;
    }

    private void movePlayer(double deltaSeconds, int dx, int dy) {
        double speed = focused ? FOCUS_SPEED : PLAYER_SPEED;
        if (beamTimeLeft > 0) {
            speed *= BEAM_SLOWDOWN; // firing the beam holds the ship back
        }
        // Diagonals move at the same speed as straight lines
        double length = Math.sqrt(dx * dx + dy * dy);
        if (length > 0) {
            playerX += dx / length * speed * deltaSeconds;
            playerY += dy / length * speed * deltaSeconds;
        }
        playerX = Math.max(PLAYER_WIDTH / 2, Math.min(PLAYFIELD_WIDTH - PLAYER_WIDTH / 2, playerX));
        playerY = Math.max(PLAYER_HEIGHT / 2, Math.min(PLAYFIELD_HEIGHT - PLAYER_HEIGHT / 2, playerY));
    }

    /** Destroys the first enemy the shot touches. Returns true when it hit one, so the shot goes away. */
    /** Every enemy bullet and laser on screen vanishes, as when a boss attack ends. */
    public void clearEnemyBullets() {
        enemyBullets.clear();
        lasers.clear();
    }

    /** The boss flying now (the first one, if there are several), or null. */
    public Enemy getBoss() {
        for (Enemy enemy : enemies) {
            if (enemy.getDesign().isBoss()) {
                return enemy;
            }
        }
        return null;
    }

    private boolean hitEnemy(double[] shot) {
        for (Enemy enemy : enemies) {
            double scale = enemy.getDesign().getScale();
            if (!enemy.isAppearing()
                    && Math.abs(shot[0] - enemy.getX()) < (Alien.WIDTH * scale + SHOT_WIDTH) / 2
                    && Math.abs(shot[1] - enemy.getY()) < (Alien.HEIGHT * scale + SHOT_HEIGHT) / 2) {
                // A tank takes several hits; it flashes on each one and is destroyed when its health runs out
                boolean rocket = shot.length > 4 && shot[4] == 1;
                boolean destroyed = enemy.takeHit(rocket ? ROCKET_DAMAGE : 1);
                if (enemy.getDesign().isBoss()) {
                    afterBossHit(enemy, destroyed); // a beaten attack drops its items and clears the bullets
                } else if (destroyed) {
                    enemies.remove(enemy);
                    enemyDestroyed(enemy);
                    if (rocket) {
                        flakExplosion(enemy.getX(), enemy.getY());
                    }
                }
                return true;
            }
        }
        return false;
    }

    /**
     * Ready-made shot patterns to start from: a name, then the shot settings as level text. Picked
     * in the editor, they replace the selected pattern's shot (see {@link ShotPhase#applyPattern}).
     */
    public static final String[][] QUICK_PATTERNS = {
            {"Water droplets: flung up, hang, then fall at you",
                    "shot=RANDOM bullets=14 spread=220 aim=FIXED direction=270 bulletSpeed=260 every=0.70 size=6 color=BLUE accel=-300 steps=0.85/0/0/0/0/no/0;1.25/150/0/0/0/aim/0"},
            {"Splash ring: slows down, then speeds up",
                    "shot=RING bullets=20 aim=PLAYER bulletSpeed=170 every=1.00 size=5 color=WHITE accel=-200 steps=0.70/50/120/0/0/no/0"},
            {"Squiggly stream, sweeping",
                    "shot=AIMED bullets=1 aim=FIXED direction=90 sweep=110 swing=150 bulletSpeed=180 every=0.06 size=4 color=BLUE curve=130 steps=0.15/180/0/-130/0/no/0;0.45/180/0/130/0/no/0;0.75/180/0/-130/0/no/0;1.05/180/0/130/0/no/0;1.35/180/0/-130/0/no/0;1.65/180/0/130/0/no/0;1.95/180/0/-130/0/no/0;2.25/180/0/130/0/no/0"},
            {"Squiggly stream, sweeping the other way",
                    "shot=AIMED bullets=1 aim=FIXED direction=90 sweep=-110 swing=150 bulletSpeed=180 every=0.06 size=4 color=PURPLE curve=-130 steps=0.15/180/0/130/0/no/0;0.45/180/0/-130/0/no/0;0.75/180/0/130/0/no/0;1.05/180/0/-130/0/no/0;1.35/180/0/130/0/no/0;1.65/180/0/-130/0/no/0;1.95/180/0/130/0/no/0;2.25/180/0/-130/0/no/0"},
            {"Wiper stream (straight bullets)",
                    "shot=AIMED bullets=1 aim=FIXED direction=90 sweep=90 swing=140 bulletSpeed=200 every=0.06 size=4 color=WHITE"},
            {"Ring pulse at you",
                    "shot=RING bullets=16 aim=PLAYER bulletSpeed=130 every=1.00 size=4 color=BLUE"},
            {"Spiral",
                    "shot=SPIRAL bullets=4 aim=FIXED direction=90 bulletSpeed=120 every=0.10 spin=11 size=4 color=BLUE"},
            {"Aimed burst (3 in a row)",
                    "shot=AIMED bullets=3 aim=PLAYER bulletSpeed=200 every=0.80 size=4 color=RED"},
            {"Rain from above",
                    "shot=RANDOM bullets=3 spread=150 aim=FIXED direction=90 bulletSpeed=120 every=0.15 size=3 color=BLUE"},
            {"Sweeping wall",
                    "shot=WALL bullets=13 width=260 aim=FIXED direction=90 sweep=50 swing=80 bulletSpeed=90 every=1.20 size=4 color=PURPLE"},
            {"Bouncing ring",
                    "shot=RING bullets=20 aim=FIXED direction=90 bulletSpeed=150 every=1.50 size=4 color=WHITE bounces=1"},
    };

    /**
     * Ready-made groups to start a wave from: a name, then enemy lines in the level text format.
     * Picked in the editor, they're added to the wave being edited and can then be changed.
     */
    public static final String[][] QUICK_WAVES = {
            {"Line from the left",
                    "SQUID start=-28,80 speed=160 count=5 spawn=0 first=0.5 path=200,80 360,200 588,200"},
            {"Line from the right",
                    "SQUID start=588,80 speed=160 count=5 spawn=0 first=0.5 path=360,80 200,200 -28,200"},
            {"Pincer (both sides at once)",
                    "SQUID start=-28,80 speed=160 count=5 spawn=0 first=0.5 path=200,80 360,200 588,200\n"
                    + "SQUID start=588,80 speed=160 count=5 spawn=0 first=0.5 path=360,80 200,200 -28,200"},
            {"Drop in, stop and shoot",
                    "CRAB start=140,-28 speed=140 count=1 spawn=0 first=0.2 fire=stopped path=140,110@3 140,-28\n"
                    + "CRAB start=280,-28 speed=140 count=1 spawn=0.4 first=0.2 fire=stopped path=280,110@3 280,-28\n"
                    + "CRAB start=420,-28 speed=140 count=1 spawn=0.8 first=0.2 fire=stopped path=420,110@3 420,-28"},
            {"Water midboss (example): droplets left and right, squiggly sweeps in the middle",
                    "OCTOPUS start=280,-40 speed=150 boss=yes spawn=0 first=0 lasts=30 cardhp=250 move=PATH movespeed=170 moveloop=bounce movepath=100,100@1.8;280,120@3.6;460,100@1.8 "
                    + QUICK_PATTERNS[0][1] + " atpoint=1,3 volleys=2 path=280,110\n"
                    + "  PHASE together=yes " + QUICK_PATTERNS[1][1] + " atpoint=1,3 volleys=2 every=0.70\n"
                    + "  PHASE together=yes " + QUICK_PATTERNS[2][1] + " atpoint=2\n"
                    + "  PHASE together=yes " + QUICK_PATTERNS[3][1] + " atpoint=2\n"
                    + "  PHASE together=yes " + QUICK_PATTERNS[5][1] + " atpoint=2 volleys=3"},
            {"Undulating waves (boss example): wavy walls sweep in from every side while the boss fires rings",
                    "OCTOPUS start=280,-40 speed=150 boss=yes spawn=0 first=0 lasts=30 cardhp=300 move=STAY name=Undulating_Waves "
                    + "shot=RING bullets=14 aim=PLAYER bulletSpeed=110 every=1.60 size=5 color=PINK path=280,100\n"
                    + "  PHASE together=yes shot=WALL bullets=13 width=460 aim=FIXED direction=0 bulletSpeed=80 every=4.00 size=5 color=BLUE wave=26 waverate=0.6 from=0,280\n"
                    + "  PHASE together=yes delay=1.0 shot=WALL bullets=13 width=460 aim=FIXED direction=90 bulletSpeed=80 every=4.00 size=5 color=BLUE wave=26 waverate=0.6 from=280,0\n"
                    + "  PHASE together=yes delay=2.0 shot=WALL bullets=13 width=460 aim=FIXED direction=180 bulletSpeed=80 every=4.00 size=5 color=BLUE wave=26 waverate=0.6 from=560,280\n"
                    + "  PHASE together=yes delay=3.0 shot=WALL bullets=13 width=460 aim=FIXED direction=270 bulletSpeed=80 every=4.00 size=5 color=BLUE wave=26 waverate=0.6 from=280,560"},
            {"V formation",
                    "SQUID start=160,-28 speed=150 count=1 spawn=0 first=0.3 fire=stopped path=160,80@2.5 -28,80\n"
                    + "SQUID start=220,-28 speed=150 count=1 spawn=0 first=0.3 fire=stopped path=220,110@2.5 -28,110\n"
                    + "SQUID start=280,-28 speed=150 count=1 spawn=0 first=0.3 fire=stopped path=280,140@2.5 280,-28\n"
                    + "SQUID start=340,-28 speed=150 count=1 spawn=0 first=0.3 fire=stopped path=340,110@2.5 588,110\n"
                    + "SQUID start=400,-28 speed=150 count=1 spawn=0 first=0.3 fire=stopped path=400,80@2.5 588,80"},
            {"Row moving down the screen",
                    "SQUID start=280,-28 speed=60 count=7 formation=ROW spacing=55 spawn=0 first=1 path=280,588"},
            {"Block sliding across",
                    "CRAB start=-60,120 speed=70 count=9 formation=GRID spacing=36 spawn=0 first=1 path=620,120"},
            {"Big one in the middle",
                    "OCTOPUS start=280,110@8 speed=120 count=1 spawn=0 first=0.5 path=280,-28"},
    };

    /**
     * Adds quick wave number index (see {@link #QUICK_WAVES}) to the given wave and returns its
     * groups. If the wave already has groups, it spawns 2 s after the last of them, so it doesn't land on top.
     */
    public List<EnemyDesign> addQuickWave(int index, int wave) {
        double later = 0;
        boolean waveHasGroups = false;
        for (EnemyDesign d : layout) {
            if (d.getWave() == wave) {
                waveHasGroups = true;
                later = Math.max(later, d.getSpawnTime() + 2);
            }
        }
        List<EnemyDesign> added = new ArrayList<>();
        for (String line : QUICK_WAVES[index][1].split("\n")) {
            if (line.strip().toUpperCase().startsWith("PHASE")) {
                // The next pattern (or layer) of the group above
                ShotPhase phase = added.get(added.size() - 1).addPhase();
                parsePhaseSettings(readSettings(line.strip().substring("PHASE".length()).strip()), phase);
                continue;
            }
            EnemyDesign design = parseEnemyLine(line);
            design.setWave(wave);
            if (waveHasGroups) {
                design.setSpawnTime(design.getSpawnTime() + later);
            }
            layout.add(design);
            added.add(design);
        }
        return added;
    }

    /**
     * Adds a copy of a group (path, shots, phases and all) right after it, spawning 2 s later, so
     * a second batch flies the same path. Returns the copy.
     */
    public EnemyDesign duplicateGroup(EnemyDesign design) {
        EnemyDesign copy = copyGroup(design, false);
        copy.setSpawnTime(design.getSpawnTime() + 2);
        return copy;
    }

    /**
     * Adds a copy of a group flipped left to right, right after it and spawning at the same time:
     * its path, fixed directions, sweeps, spins and curves all turn the other way. Returns the copy.
     */
    public EnemyDesign mirrorGroup(EnemyDesign design) {
        EnemyDesign copy = copyGroup(design, true);
        // The leaning shapes lean the other way
        if (copy.getFormation() == Formation.DIAGONAL_DOWN) {
            copy.setFormation(Formation.DIAGONAL_UP);
        } else if (copy.getFormation() == Formation.DIAGONAL_UP) {
            copy.setFormation(Formation.DIAGONAL_DOWN);
        }
        for (ShotPhase phase : copy.getPhases()) {
            phase.setDirection(180 - phase.getDirection());
            phase.setSweep(-phase.getSweep());
            phase.setSpin(-phase.getSpin());
            phase.setCurve(-phase.getCurve());
            for (double[] point : phase.getMovePath()) {
                point[0] = PLAYFIELD_WIDTH - point[0];
            }
            for (BulletStep step : phase.getSteps()) {
                step.setTurn(-step.getTurn());
                step.setCurve(-step.getCurve());
            }
        }
        return copy;
    }

    /** Copies a group through its level text (mirrored or not) and puts the copy right after it. */
    private EnemyDesign copyGroup(EnemyDesign design, boolean mirrored) {
        StringBuilder text = new StringBuilder();
        appendEnemyLine(text, design, mirrored);
        String[] lines = text.toString().split("\n");
        EnemyDesign copy = parseEnemyLine(lines[0]);
        for (int i = 1; i < lines.length; i++) {
            ShotPhase phase = copy.addPhase();
            parsePhaseSettings(readSettings(lines[i].strip().substring("PHASE".length()).strip()), phase);
        }
        copy.setWave(design.getWave());
        if (design.getFollows() != null && copy.canFollow(design.getFollows())) {
            copy.setFollows(design.getFollows());
        }
        if (design.getUntil() != null && copy.canKeepComingUntil(design.getUntil())) {
            copy.setUntil(design.getUntil());
        }
        layout.add(layout.indexOf(design) + 1, copy);
        return copy;
    }

    /**
     * Adds an enemy to the level layout at (x, y). A spot within EDGE_SNAP of an edge is moved just
     * off that edge, so the enemy flies in from the side. It joins the given wave and spawns on
     * schedule once that wave has started.
     */
    public EnemyDesign placeEnemy(Alien.Type type, double x, double y, int wave) {
        EnemyDesign design = new EnemyDesign(type, snapX(x), snapY(y));
        design.setWave(wave);
        layout.add(design);
        return design;
    }

    /** Moves an x within EDGE_SNAP of the left or right edge to just off that edge. */
    static double snapX(double x) {
        if (x < EDGE_SNAP) return -Alien.WIDTH;
        if (x > PLAYFIELD_WIDTH - EDGE_SNAP) return PLAYFIELD_WIDTH + Alien.WIDTH;
        return x;
    }

    /** Moves a y within EDGE_SNAP of the top or bottom edge to just off that edge. */
    static double snapY(double y) {
        if (y < EDGE_SNAP) return -Alien.HEIGHT;
        if (y > PLAYFIELD_HEIGHT - EDGE_SNAP) return PLAYFIELD_HEIGHT + Alien.HEIGHT;
        return y;
    }

    /**
     * The placed enemy of the given wave whose start marker is nearest to (x, y), or null if none is
     * within PICK_RADIUS.
     */
    public EnemyDesign findEnemyNear(double x, double y, int wave) {
        EnemyDesign nearest = null;
        double best = PICK_RADIUS;
        for (EnemyDesign design : layout) {
            if (design.getWave() != wave) {
                continue;
            }
            double distance = Math.hypot(design.getMarkerX() - x, design.getMarkerY() - y);
            if (distance <= best) {
                best = distance;
                nearest = design;
            }
        }
        return nearest;
    }

    /**
     * Every placed enemy of the given wave whose start marker is within PICK_RADIUS of (x, y),
     * nearest first (groups at the same spot, like a duplicate, stay in level order).
     */
    public List<EnemyDesign> findEnemiesNear(double x, double y, int wave) {
        List<EnemyDesign> near = new ArrayList<>();
        for (EnemyDesign design : layout) {
            if (design.getWave() == wave
                    && Math.hypot(design.getMarkerX() - x, design.getMarkerY() - y) <= PICK_RADIUS) {
                near.add(design);
            }
        }
        near.sort(java.util.Comparator.comparingDouble(d -> Math.hypot(d.getMarkerX() - x, d.getMarkerY() - y)));
        return near;
    }

    /** Removes the wave's placed enemy nearest to (x, y). Returns the one removed, or null if none was close enough. */
    public EnemyDesign removeEnemyNear(double x, double y, int wave) {
        EnemyDesign removed = findEnemyNear(x, y, wave);
        if (removed != null) {
            removeEnemy(removed);
        }
        return removed;
    }

    /** Removes one placed enemy from the layout, along with any of its enemies flying right now. */
    public void removeEnemy(EnemyDesign design) {
        layout.remove(design);
        for (EnemyDesign other : layout) {
            if (other.getFollows() == design) {
                other.setFollows(null); // goes back to counting from the wave's start
            }
            if (other.getUntil() == design) {
                other.setUntil(null);
            }
        }
        spawned.remove(design);
        enemies.removeIf(enemy -> enemy.getDesign() == design);
    }

    /**
     * The level layout as text, one line per enemy group, in the format described at {@link Stages#STAGES}.
     * Paste it into STAGES to keep it.
     */
    public String saveLevel() {
        StringBuilder text = new StringBuilder();
        for (int k = 0; k < waves.size(); k++) {
            Wave wave = waves.get(k);
            text.append(String.format(Locale.ROOT, "WAVE %d after=%s wait=%.1f%s%n", k + 1,
                    wave.isAfterCleared() ? "cleared" : "started", wave.getWait(), wave.isDropsBomb() ? " bomb=yes" : ""));
            for (EnemyDesign d : layout) {
                if (d.getWave() == k) {
                    appendEnemyLine(text, d);
                }
            }
        }
        return text.toString();
    }

    /**
     * Adds a copied level's waves after this level's last wave that has enemies (an empty wave at
     * the end, like one just made with + New wave, is filled by the first pasted wave). Pasted
     * wave 1 becomes the next wave, and so on. Text with no WAVE line counts as one wave.
     * Throws IllegalArgumentException if the text can't be read; the level is left as it was.
     */
    public void addLevelAtEnd(String text) {
        int used = 0;
        for (EnemyDesign d : layout) {
            used = Math.max(used, d.getWave() + 1);
        }
        StringBuilder all = new StringBuilder();
        for (String line : saveLevel().split("\\R")) {
            String[] words = line.strip().split("\\s+");
            if (words[0].equalsIgnoreCase("WAVE") && words.length > 1 && Integer.parseInt(words[1]) > used) {
                break;
            }
            all.append(line).append('\n');
        }
        boolean inWave = false;
        for (String raw : text.split("\\R")) {
            String line = raw.strip();
            if (line.toUpperCase().startsWith("WAVE")) {
                String[] words = line.split("\\s+", 3);
                if (words.length < 2) {
                    throw new IllegalArgumentException("WAVE needs a number, like WAVE 2");
                }
                line = "WAVE " + (Integer.parseInt(words[1]) + used) + (words.length > 2 ? " " + words[2] : "");
                inWave = true;
            } else if (!inWave && !line.isEmpty() && !line.startsWith("#")) {
                all.append("WAVE ").append(used + 1).append('\n');
                inWave = true;
            }
            all.append(line).append('\n');
        }
        if (!inWave) {
            throw new IllegalArgumentException("there are no enemies in the pasted text");
        }
        loadLevel(all.toString());
    }

    /** The group's number in its wave, counting the wave's groups in order from 1. */
    public static int groupNumber(List<EnemyDesign> layout, EnemyDesign group) {
        int number = 0;
        for (EnemyDesign d : layout) {
            if (d.getWave() == group.getWave()) {
                number++;
                if (d == group) {
                    return number;
                }
            }
        }
        return -1;
    }

    /** The group's number in its wave (see {@link #groupNumber(List, EnemyDesign)}). */
    public int groupNumber(EnemyDesign group) {
        return groupNumber(layout, group);
    }

    private void appendEnemyLine(StringBuilder text, EnemyDesign d) {
        appendEnemyLine(text, d, false);
    }

    /** The enemy's line (and PHASE lines) as level text; mirrored swaps left and right. */
    private void appendEnemyLine(StringBuilder text, EnemyDesign d, boolean mirrored) {
            text.append(String.format(Locale.ROOT, "%s start=%s speed=%d count=%d repeats=%d gap=%.1f hp=%d formation=%s spacing=%d face=%s spawn=%.1f loop=%s first=%.1f fire=%s ",
                    d.getType(), pointText(mirrored ? PLAYFIELD_WIDTH - d.getStartX() : d.getStartX(), d.getStartY(), d.getStopTime(0)), Math.round(d.getSpeed()),
                    d.getCount(), d.getRepeats(), d.getRepeatGap(), d.getHealth(), d.getFormation(), Math.round(d.getSpacing()), d.isFacesMovement() ? "yes" : "no", d.getSpawnTime(), d.isLoop() ? "yes" : "no", d.getFirstShotDelay(),
                    d.isFireOnlyWhenStopped() ? "stopped" : "always"));
            if (d.getPointing() != Pointing.UPRIGHT) {
                text.append("point=").append(d.getPointing() == Pointing.HEAD_FIRST ? "head" : "feet").append(' ');
            }
            if (d.getFollows() != null) {
                text.append("follows=").append(groupNumber(layout, d.getFollows()))
                        .append(d.isFollowsSpawn() ? " when=spawned " : " when=cleared ");
            }
            if (d.isRepeatAfterGone()) {
                text.append("next=gone ");
            }
            if (d.getUntil() != null) {
                text.append("until=").append(groupNumber(layout, d.getUntil())).append(' ');
            }
            if (d.isBoss()) {
                text.append("boss=yes ");
            }
            text.append(phaseText(d.getPhases().get(0), d.isBoss())).append(" path=");
            List<String> points = new ArrayList<>();
            for (int i = 1; i <= d.getWaypoints().size(); i++) {
                double[] point = d.getWaypoints().get(i - 1);
                points.add(pointText(mirrored ? PLAYFIELD_WIDTH - point[0] : point[0], point[1], d.getStopTime(i)));
            }
            text.append(String.join(" ", points)).append("\n");
            for (int i = 1; i < d.getPhases().size(); i++) {
                text.append("  PHASE ").append(phaseText(d.getPhases().get(i), d.isBoss())).append("\n");
            }
    }

    /** A shot phase's settings as level text, with its boss attack settings too when it's a boss's. */
    private static String phaseText(ShotPhase p, boolean boss) {
        String shots = phaseText(p);
        if (p.getShape() != BulletShape.ORB) {
            shots += " shape=" + p.getShape();
        }
        if (p.getPicture() != null) {
            shots += " pic=" + p.getPicture().name;
            if (p.getPictureSize() != 1) {
                shots += " picsize=" + Math.round(p.getPictureSize() * 100);
            }
        }
        if (p.getWave() > 0) {
            shots += String.format(Locale.ROOT, " wave=%d waverate=%.1f", Math.round(p.getWave()), p.getWaveRate());
        }
        if (p.hasFromSpot()) {
            shots += String.format(Locale.ROOT, " from=%d,%d", Math.round(p.getFromX()), Math.round(p.getFromY()));
        }
        if (p.isTogether()) {
            shots += " together=yes";
        }
        if (p.getDelay() > 0) {
            shots += String.format(Locale.ROOT, " delay=%.1f", p.getDelay());
        }
        if (!p.getAtPoints().isEmpty()) {
            List<String> places = new ArrayList<>();
            for (int point : p.getAtPoints()) {
                places.add(String.valueOf(point));
            }
            shots += " atpoint=" + String.join(",", places);
        }
        if (p.getVolleys() > 0) {
            shots += " volleys=" + p.getVolleys();
        }
        if (!boss) {
            return shots;
        }
        String card = String.format(Locale.ROOT, " cardhp=%d move=%s hop=%.1f", p.getCardHealth(), p.getMove(), p.getHop());
        if (!p.getMovePath().isEmpty()) {
            List<String> points = new ArrayList<>();
            for (double[] point : p.getMovePath()) {
                points.add(pointText(point[0], point[1], point[2]));
            }
            card += String.format(Locale.ROOT, " movespeed=%d moveloop=%s movepath=%s",
                    Math.round(p.getMoveSpeed()), p.isMoveBounce() ? "bounce" : p.isMoveLoop() ? "yes" : "no", String.join(";", points));
        }
        return p.getCardName().isEmpty() ? shots + card : shots + card + " name=" + p.getCardName().replace(' ', '_');
    }

    /**
     * One attack (shot phase) as a PHASE line of level text, so it can be copied and pasted into
     * another enemy or boss, or kept in a text file to reuse.
     */
    public static String attackText(ShotPhase p) {
        return "PHASE " + phaseText(p, true);
    }

    /**
     * Adds an attack copied with {@link #attackText} to the end of an enemy's phases and returns it.
     * Throws IllegalArgumentException if the text isn't an attack or the enemy is full.
     */
    public static ShotPhase pasteAttack(EnemyDesign design, String text) {
        String line = text == null ? "" : text.strip();
        if (line.toUpperCase().startsWith("PHASE")) {
            line = line.substring("PHASE".length()).strip();
        }
        if (line.isEmpty() || line.contains("\n") || !line.contains("shot=")) {
            throw new IllegalArgumentException("that isn't a copied attack");
        }
        if (design.getPhases().size() >= MAX_PHASES) {
            throw new IllegalArgumentException("it already has " + MAX_PHASES + " phases");
        }
        Map<String, String> settings = readSettings(line);
        ShotPhase phase = design.addPhase();
        try {
            parsePhaseSettings(settings, phase);
        } catch (RuntimeException e) {
            design.getPhases().remove(phase);
            throw new IllegalArgumentException("that isn't a copied attack (" + e.getMessage() + ")", e);
        }
        return phase;
    }

    /** A shot phase's shot settings as level text. */
    private static String phaseText(ShotPhase p) {
        List<String> steps = new ArrayList<>();
        for (BulletStep step : p.getSteps()) {
            steps.add(String.format(Locale.ROOT, "%.2f/%d/%d/%d/%d/%s/%d", step.getTime(), Math.round(step.getSpeed()),
                    Math.round(step.getAccel()), Math.round(step.getCurve()), Math.round(step.getTurn()),
                    step.isAim() ? "aim" : "no", step.getSplit()));
        }
        return String.format(Locale.ROOT,
                "lasts=%.1f shot=%s bullets=%d spread=%d bulletSpeed=%d every=%.2f spin=%d size=%.0f color=%s bounces=%d"
                        + " aim=%s direction=%d sweep=%d swing=%d beam=%.1f width=%d accel=%d curve=%d steps=%s",
                p.getDuration(), p.getPattern(), p.getBulletCount(), Math.round(p.getSpread()),
                Math.round(p.getBulletSpeed()), p.getFireInterval(), Math.round(p.getSpin()), p.getBulletSize(),
                p.getColor(), p.getBounces(), p.getAim(), Math.round(p.getDirection()), Math.round(p.getSweep()),
                Math.round(p.getSwing()), p.getBeamTime(), Math.round(p.getWallWidth()),
                Math.round(p.getAccel()), Math.round(p.getCurve()), String.join(";", steps));
    }

    /** A point as level text: "x,y", or "x,y@seconds" when it's a stop. */
    private static String pointText(double x, double y, double stopTime) {
        String point = Math.round(x) + "," + Math.round(y);
        return stopTime > 0 ? point + String.format(Locale.ROOT, "@%.1f", stopTime) : point;
    }

    /**
     * Replaces the layout with the level in the text (the format described at {@link Stages#STAGES}) and
     * starts it from time 0. Enemy lines belong to the WAVE line above them (wave 1 if there is
     * none). Settings left out of a line keep the alien type's or wave's defaults.
     * Throws IllegalArgumentException, naming the line, if the text can't be read; the layout is
     * left as it was.
     */
    public void loadLevel(String text) {
        List<EnemyDesign> loaded = new ArrayList<>();
        List<Wave> loadedWaves = new ArrayList<>(List.of(new Wave()));
        // follows=N is looked up once every line is read, since group N can come after it
        Map<EnemyDesign, Integer> followNumbers = new HashMap<>();
        Map<EnemyDesign, Integer> followLines = new HashMap<>();
        Map<EnemyDesign, Integer> untilNumbers = new HashMap<>();
        int currentWave = 0;
        String[] lines = text.split("\\R");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            try {
                if (line.toUpperCase().startsWith("WAVE")) {
                    currentWave = parseWaveLine(line, loadedWaves);
                } else if (line.toUpperCase().startsWith("PHASE")) {
                    if (loaded.isEmpty()) {
                        throw new IllegalArgumentException("a PHASE line has to come after an enemy line");
                    }
                    EnemyDesign design = loaded.get(loaded.size() - 1);
                    if (design.getPhases().size() >= MAX_PHASES) {
                        throw new IllegalArgumentException("an enemy can have at most " + MAX_PHASES + " phases");
                    }
                    ShotPhase phase = design.addPhase();
                    parsePhaseSettings(readSettings(line.substring("PHASE".length()).strip()), phase);
                } else {
                    EnemyDesign design = parseEnemyLine(line);
                    design.setWave(currentWave);
                    loaded.add(design);
                    int pathAt = pathStart(line);
                    String settings = pathAt >= 0 ? line.substring(0, pathAt) : line;
                    String[] typeAndSettings = settings.strip().split("\\s+", 2);
                    Map<String, String> keys = readSettings(typeAndSettings.length > 1 ? typeAndSettings[1] : "");
                    String follows = keys.get("follows");
                    if (follows != null) {
                        followNumbers.put(design, Integer.parseInt(follows));
                        followLines.put(design, i + 1);
                    }
                    if (keys.get("until") != null) {
                        untilNumbers.put(design, Integer.parseInt(keys.get("until")));
                        followLines.put(design, i + 1);
                    }
                }
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Line " + (i + 1) + ": expected a number but found "
                        + e.getMessage().replace("For input string: ", ""), e);
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Line " + (i + 1) + ": " + e.getMessage(), e);
            }
        }
        for (Map.Entry<EnemyDesign, Integer> entry : followNumbers.entrySet()) {
            EnemyDesign design = entry.getKey();
            EnemyDesign leader = null;
            int number = 0;
            for (EnemyDesign d : loaded) {
                if (d.getWave() == design.getWave() && ++number == entry.getValue()) {
                    leader = d;
                }
            }
            if (leader == null || !design.canFollow(leader)) {
                throw new IllegalArgumentException("Line " + followLines.get(design) + ": follows=" + entry.getValue()
                        + " doesn't name another group of the same wave (or the groups would wait for each other)");
            }
            design.setFollows(leader);
        }
        for (Map.Entry<EnemyDesign, Integer> entry : untilNumbers.entrySet()) {
            EnemyDesign design = entry.getKey();
            EnemyDesign other = null;
            int number = 0;
            for (EnemyDesign d : loaded) {
                if (d.getWave() == design.getWave() && ++number == entry.getValue()) {
                    other = d;
                }
            }
            if (other == null || !design.canKeepComingUntil(other)) {
                throw new IllegalArgumentException("Line " + followLines.get(design) + ": until=" + entry.getValue()
                        + " doesn't name another group of the same wave (or that group waits for this one)");
            }
            design.setUntil(other);
        }
        layout.clear();
        layout.addAll(loaded);
        waves.clear();
        waves.addAll(loadedWaves);
        resetEnemies();
    }

    /**
     * Reads a "WAVE number after=cleared/started wait=seconds" line, adding waves up to that number,
     * and returns the wave's index.
     */
    private static int parseWaveLine(String line, List<Wave> waves) {
        String[] words = line.split("\\s+");
        if (words.length < 2) {
            throw new IllegalArgumentException("WAVE needs a number, like WAVE 2");
        }
        int number = Integer.parseInt(words[1]);
        if (number < 1) {
            throw new IllegalArgumentException("wave numbers start at 1");
        }
        while (waves.size() < number) {
            waves.add(new Wave());
        }
        Wave wave = waves.get(number - 1);
        for (int i = 2; i < words.length; i++) {
            String[] keyValue = words[i].split("=", 2);
            if (keyValue.length != 2) {
                throw new IllegalArgumentException("expected key=value but found \"" + words[i] + "\"");
            }
            switch (keyValue[0]) {
                case "after" -> wave.setAfterCleared(!keyValue[1].equalsIgnoreCase("started"));
                case "wait" -> wave.setWait(Double.parseDouble(keyValue[1]));
                case "bomb" -> wave.setDropsBomb(keyValue[1].equalsIgnoreCase("yes"));
                default -> throw new IllegalArgumentException("unknown wave setting \"" + keyValue[0] + "\"");
            }
        }
        return number - 1;
    }

    /** Reads one line of level text into an enemy design. */
    private static EnemyDesign parseEnemyLine(String line) {
        // Everything after "path=" is the list of points; the rest is the type and key=value settings
        String path = "";
        int pathStart = pathStart(line);
        if (pathStart >= 0) {
            path = line.substring(pathStart + "path=".length()).strip();
            line = line.substring(0, pathStart).strip();
        }
        String[] words = line.split("\\s+", 2);
        Alien.Type type = Alien.Type.valueOf(words[0].toUpperCase());
        Map<String, String> settings = readSettings(words.length > 1 ? words[1] : "");
        if (!settings.containsKey("start")) {
            throw new IllegalArgumentException("missing start=x,y");
        }
        double[] start = parsePoint(settings.get("start"));
        EnemyDesign design = new EnemyDesign(type, start[0], start[1]);
        design.setStopTime(0, start[2]);
        if (settings.containsKey("speed")) design.setSpeed(Double.parseDouble(settings.get("speed")));
        if (settings.containsKey("count")) design.setCount(Integer.parseInt(settings.get("count")));
        if (settings.containsKey("when")) design.setFollowsSpawn(settings.get("when").equalsIgnoreCase("spawned"));
        if (settings.containsKey("repeats")) design.setRepeats(Integer.parseInt(settings.get("repeats")));
        if (settings.containsKey("gap")) design.setRepeatGap(Double.parseDouble(settings.get("gap")));
        if (settings.containsKey("next")) design.setRepeatAfterGone(settings.get("next").equalsIgnoreCase("gone"));
        if (settings.containsKey("hp")) design.setHealth(Integer.parseInt(settings.get("hp")));
        if (settings.containsKey("formation")) design.setFormation(Formation.valueOf(settings.get("formation").toUpperCase()));
        if (settings.containsKey("spacing")) design.setSpacing(Double.parseDouble(settings.get("spacing")));
        if (settings.containsKey("face")) design.setFacesMovement(settings.get("face").equalsIgnoreCase("yes"));
        if (settings.containsKey("point")) {
            String point = settings.get("point").toLowerCase();
            design.setPointing(point.equals("head") ? Pointing.HEAD_FIRST : point.equals("feet") ? Pointing.FEET_FIRST : Pointing.UPRIGHT);
        }
        if (settings.containsKey("spawn")) design.setSpawnTime(Double.parseDouble(settings.get("spawn")));
        if (settings.containsKey("loop")) design.setLoop(settings.get("loop").equalsIgnoreCase("yes"));
        if (settings.containsKey("boss")) design.setBoss(settings.get("boss").equalsIgnoreCase("yes"));
        parsePhaseSettings(settings, design.getPhases().get(0));
        // Levels saved before first= existed fire their first shot after half an interval, as they did then
        design.setFirstShotDelay(settings.containsKey("first")
                ? Double.parseDouble(settings.get("first")) : design.getPhases().get(0).getFireInterval() / 2);
        if (settings.containsKey("fire")) design.setFireOnlyWhenStopped(settings.get("fire").equalsIgnoreCase("stopped"));
        if (!path.isEmpty()) {
            for (String point : path.split("\\s+")) {
                double[] xy = parsePoint(point);
                design.startStroke();
                design.addWaypoint(xy[0], xy[1]);
                design.setStopTime(design.getWaypoints().size(), xy[2]);
            }
        }
        return design;
    }

    /**
     * Where the enemy's own "path=" starts in a line, or -1. It has to start a word, so a boss
     * attack's "movepath=" isn't taken for it.
     */
    private static int pathStart(String line) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(^|\\s)path=").matcher(line);
        return m.find() ? m.start() + m.group(1).length() : -1;
    }

    /** Reads "key=value key=value ..." into a map. */
    static Map<String, String> readSettings(String text) {
        Map<String, String> settings = new HashMap<>();
        if (text.isBlank()) {
            return settings;
        }
        for (String word : text.strip().split("\\s+")) {
            String[] keyValue = word.split("=", 2);
            if (keyValue.length != 2) {
                throw new IllegalArgumentException("expected key=value but found \"" + word + "\"");
            }
            settings.put(keyValue[0], keyValue[1]);
        }
        return settings;
    }

    /** Applies the shot settings found in the map to a phase; the ones left out keep their values. */
    static void parsePhaseSettings(Map<String, String> settings, ShotPhase phase) {
        if (settings.containsKey("lasts")) phase.setDuration(Double.parseDouble(settings.get("lasts")));
        if (settings.containsKey("shot")) phase.setPattern(Pattern.valueOf(settings.get("shot").toUpperCase()));
        if (settings.containsKey("bullets")) phase.setBulletCount(Integer.parseInt(settings.get("bullets")));
        if (settings.containsKey("spread")) phase.setSpread(Double.parseDouble(settings.get("spread")));
        if (settings.containsKey("bulletSpeed")) phase.setBulletSpeed(Double.parseDouble(settings.get("bulletSpeed")));
        if (settings.containsKey("every")) phase.setFireInterval(Double.parseDouble(settings.get("every")));
        if (settings.containsKey("spin")) phase.setSpin(Double.parseDouble(settings.get("spin")));
        if (settings.containsKey("accel")) phase.setAccel(Double.parseDouble(settings.get("accel")));
        if (settings.containsKey("curve")) phase.setCurve(Double.parseDouble(settings.get("curve")));
        if (settings.containsKey("size")) phase.setBulletSize(Double.parseDouble(settings.get("size")));
        if (settings.containsKey("color")) phase.setColor(BulletColor.valueOf(settings.get("color").toUpperCase()));
        if (settings.containsKey("bounces")) phase.setBounces(Integer.parseInt(settings.get("bounces")));
        // shot= above already gave the pattern's usual aim, so levels from before aim= play the same
        if (settings.containsKey("aim")) phase.setAim(Aim.valueOf(settings.get("aim").toUpperCase()));
        if (settings.containsKey("direction")) phase.setDirection(Double.parseDouble(settings.get("direction")));
        if (settings.containsKey("sweep")) phase.setSweep(Double.parseDouble(settings.get("sweep")));
        if (settings.containsKey("swing")) phase.setSwing(Double.parseDouble(settings.get("swing")));
        if (settings.containsKey("beam")) phase.setBeamTime(Double.parseDouble(settings.get("beam")));
        if (settings.containsKey("width")) phase.setWallWidth(Double.parseDouble(settings.get("width")));
        if (settings.containsKey("shape")) phase.setShape(BulletShape.valueOf(settings.get("shape").toUpperCase()));
        if (settings.containsKey("pic")) phase.setPicture(bulletPicture(settings.get("pic")));
        if (settings.containsKey("picsize")) phase.setPictureSize(Double.parseDouble(settings.get("picsize")) / 100);
        if (settings.containsKey("wave")) phase.setWave(Double.parseDouble(settings.get("wave")));
        if (settings.containsKey("waverate")) phase.setWaveRate(Double.parseDouble(settings.get("waverate")));
        if (settings.containsKey("from")) {
            double[] spot = parsePoint(settings.get("from"));
            phase.setFromSpot(spot[0], spot[1]);
        }
        if (settings.containsKey("together")) phase.setTogether(settings.get("together").equalsIgnoreCase("yes"));
        if (settings.containsKey("atpoint")) {
            phase.clearAtPoints();
            for (String point : settings.get("atpoint").split(",")) {
                if (!point.isBlank() && !phase.getAtPoints().contains(Integer.parseInt(point.strip()))) {
                    phase.toggleAtPoint(Integer.parseInt(point.strip()));
                }
            }
        }
        if (settings.containsKey("volleys")) phase.setVolleys(Integer.parseInt(settings.get("volleys")));
        if (settings.containsKey("delay")) phase.setDelay(Double.parseDouble(settings.get("delay")));
        if (settings.containsKey("cardhp")) phase.setCardHealth(Integer.parseInt(settings.get("cardhp")));
        if (settings.containsKey("move")) phase.setMove(BossMove.valueOf(settings.get("move").toUpperCase()));
        if (settings.containsKey("movespeed")) phase.setMoveSpeed(Double.parseDouble(settings.get("movespeed")));
        if (settings.containsKey("moveloop")) {
            phase.setMoveLoop(!settings.get("moveloop").equalsIgnoreCase("no"));
            phase.setMoveBounce(settings.get("moveloop").equalsIgnoreCase("bounce"));
        }
        if (settings.containsKey("movepath") && !settings.get("movepath").isBlank()) {
            phase.getMovePath().clear();
            for (String point : settings.get("movepath").split(";")) {
                double[] xy = parsePoint(point);
                int index = phase.addMovePoint(xy[0], xy[1]);
                phase.setMoveStop(index, xy[2]);
            }
        }
        if (settings.containsKey("hop")) phase.setHop(Double.parseDouble(settings.get("hop")));
        if (settings.containsKey("name")) phase.setCardName(settings.get("name").replace('_', ' '));
        if (settings.containsKey("steps") && !settings.get("steps").isBlank()) {
            phase.getSteps().clear();
            for (String stepText : settings.get("steps").split(";")) {
                String[] f = stepText.split("/");
                if (f.length != 6 && f.length != 7) {
                    throw new IllegalArgumentException("a bullet step needs at/speed/accel/curve/turn/aim/split but found \"" + stepText + "\"");
                }
                BulletStep step = phase.addStep();
                step.setTime(Double.parseDouble(f[0]));
                step.setSpeed(Double.parseDouble(f[1]));
                step.setAccel(Double.parseDouble(f[2]));
                step.setCurve(Double.parseDouble(f[3]));
                step.setTurn(Double.parseDouble(f[4]));
                step.setAim(f[5].equalsIgnoreCase("aim"));
                if (f.length == 7) step.setSplit(Integer.parseInt(f[6]));
            }
        }
    }

    /** Reads "x,y" or "x,y@seconds" into {x, y, seconds}; seconds is 0 when there's no stop. */
    private static double[] parsePoint(String text) {
        String[] pointAndStop = text.split("@", 2);
        String[] parts = pointAndStop[0].split(",");
        if (parts.length != 2) {
            throw new IllegalArgumentException("expected a point like 120,80 or 120,80@2 but found \"" + text + "\"");
        }
        double stop = pointAndStop.length == 2 ? Double.parseDouble(pointAndStop[1]) : 0;
        return new double[]{Double.parseDouble(parts[0]), Double.parseDouble(parts[1]), stop};
    }

    /** Removes every placed enemy and wave, leaving an empty level with one wave. */
    public void clearLayout() {
        layout.clear();
        waves.clear();
        waves.add(new Wave());
        resetEnemies();
    }

    /** Starts the level over from time 0: the enemies spawn again on schedule and the shots are cleared. */
    public void resetEnemies() {
        playFromWave(0);
    }

    /**
     * Starts the run over from the given wave, which begins straight away; the waves before it are
     * skipped. Handy for testing one wave without playing the whole level.
     */
    public void playFromWave(int wave) {
        firstWave = Math.max(0, Math.min(wave, waves.size() - 1));
        waveStartTimes.clear();
        tanksGoneTimes.clear();
        tanksOnScreen = false;
        waveClearTimes.clear();
        levelTime = 0;
        enemies.clear();
        spawned.clear();
        groupClearTimes.clear();
        groupSpawnTimes.clear();
        batchGoneTimes.clear();
        batchStartTimes.clear();
        batchHistory.clear();
        shots.clear();
        flaks.clear();
        deaths.clear();
        enemyBullets.clear();
        lasers.clear();
        hits = 0;
        invincibleTimeLeft = 0;
        deathFreezeLeft = 0;
        items.clear();
        beamTimeLeft = 0;
        barrierTime = -1;
        barrierRadius = 0;
        if (!keepRun) {
            resetRun(); // a restart in the sandbox starts the run over too
        }
    }

    public double getPlayerX() {
        return playerX;
    }

    public double getPlayerY() {
        return playerY;
    }

    public boolean isFocused() {
        return focused;
    }

    /** Each shot is its center as {x, y}. */
    public List<double[]> getShots() {
        return shots;
    }

    /** Flak explosions on screen, each {x, y, how far along it is from 0 to 1}. */
    public List<double[]> getFlaks() {
        List<double[]> list = new ArrayList<>();
        for (double[] flak : flaks) {
            list.add(new double[]{flak[0], flak[1], flak[2] / FLAK_TIME});
        }
        return list;
    }

    /** Enemy death animations: {x, y, how far along 0..1, size}. */
    public List<double[]> getDeaths() {
        List<double[]> list = new ArrayList<>();
        for (double[] death : deaths) {
            list.add(new double[]{death[0], death[1], death[2] / ENEMY_DEATH_TIME, death[3]});
        }
        return list;
    }

    public List<Enemy> getEnemies() {
        return enemies;
    }

    public List<EnemyDesign> getLayout() {
        return layout;
    }

    public double getLevelTime() {
        return levelTime;
    }

    public List<Laser> getLasers() {
        return lasers;
    }

    public List<EnemyBullet> getEnemyBullets() {
        return enemyBullets;
    }

    public int getHits() {
        return hits;
    }

    /** True for a moment after the ship is hit, while it can't be hit again. */
    /** True during the stop after a hit, while the ship is exploding (it isn't drawn). */
    public boolean isShipExploding() {
        return deathFreezeLeft > 0;
    }

    public boolean isInvincible() {
        return invincibleTimeLeft > 0;
    }







}
