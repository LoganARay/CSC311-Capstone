package edu.farmingdale.csc311capstone.SpaceInvaders.extermination;

import static edu.farmingdale.csc311capstone.SpaceInvaders.SpaceInvadersMechanics.PLAYFIELD_HEIGHT;

/**
 * Extermination's numbers: the ship, enemies, bullets and bosses, and the run settings (lives, bombs, power,
 * score and items). Change any of the run settings freely; the rest are limits the level editor keeps to.
 */
public final class GameSettings {
    private GameSettings() {
    }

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
    public static final int RUN_LEVELS = 1;                    // how many STAGES a run plays in a row (empty stages are skipped)
    public static final boolean DEMO_LEVEL = false;            // true: every run is the short demo (it's also on the menu after F12)
    public static final int[] DEMO_WAVES = {1, 5, 6, 7, 8};    // Stage 1 waves the demo plays: the first wave, the tanks (once each, the asteroid comes in), then the boss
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
}
