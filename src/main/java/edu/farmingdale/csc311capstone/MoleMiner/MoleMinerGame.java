package edu.farmingdale.csc311capstone.MoleMiner;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The rules of Mole Miner, with no drawing. The field is a grid of 16x16 cells (in "field pixels"; the screen
 * shows each one 2x). The top two rows are sky (the miner can walk along the surface row), the rest is dirt in
 * four layers. The miner digs tunnels as he moves, pumps critters up until they pop, and drops rocks on them.
 * Everything moves in fixed ticks of 1/60 s (see tick()).
 */
public class MoleMinerGame {

    // ---- The field ----
    public static final int CELL = 16;                 // field pixels per cell
    public static final int COLUMNS = 14;
    public static final int ROWS = 15;                 // 2 sky rows + 13 dirt rows
    public static final int SKY_ROWS = 2;
    public static final int WIDTH = COLUMNS * CELL;    // 224
    public static final int HEIGHT = ROWS * CELL;      // 240
    public static final int DIRT_TOP = SKY_ROWS * CELL; // 32: where the dirt starts
    public static final int SURFACE_Y = DIRT_TOP - CELL; // 16: the miner's y when he's walking on the surface
    /** The dug map is kept for every field pixel, so tunnels follow the miner smoothly. */
    public static final int BLOCK = 1;
    /**
     * Tunnels are a little narrower than a cell: this many pixels of dirt are left along each side. So two
     * tunnels dug side by side keep a thin line of dirt between them, which only goes away when the miner digs
     * across it.
     */
    public static final int TUNNEL_SIDE = 1;
    /** How round the tunnel ends are (the radius, in field pixels, of the digging box's corners). */
    public static final int TUNNEL_ROUNDING = 4;
    /** How far in from each side of a cell boxDug looks (past the side lines). */
    private static final int INNER = 2;
    /** The first dirt row of each of the four layers (deeper layers score more). */
    public static final int[] LAYER_START_ROWS = {2, 5, 8, 12};

    // ---- Speeds and timings (ticks are 1/60 s) ----
    public static final double MINER_SPEED = 0.5;      // field pixels per tick (he steps 1 pixel every other tick)
    public static final double CRITTER_SPEED = 0.4;
    public static final double CRITTER_SPEED_PER_ROUND = 0.025;
    public static final double DRIFT_SPEED = 0.3;      // through dirt, toward the miner
    public static final int PUMP_REACH = 40;           // how far the pump line reaches (2.5 cells)
    public static final double PUMP_LINE_SPEED = 4;    // field pixels per tick as it shoots out
    public static final int PUMPS_TO_POP = 4;
    public static final int HOLD_PUMP_TICKS = 14;      // holding Space pumps again this often
    public static final int DEFLATE_TICKS = 40;        // an inflated critter shrinks a step this often
    public static final int ROCK_WOBBLE_TICKS = 40;
    public static final double ROCK_FALL_SPEED = 2;
    public static final int ROCK_BREAK_TICKS = 30;
    public static final int POP_TICKS = 25;            // the poof cloud
    public static final int DEATH_TICKS = 90;          // the miner's death animation before the round goes on
    public static final int ROUND_CLEAR_TICKS = 120;
    public static final int BONUS_TICKS = 600;         // how long the radish stays
    public static final int START_LIVES = 3;

    // ---- Points ----
    public static final int[] POP_POINTS = {200, 300, 400, 500}; // by layer
    public static final int GHOST_EXTRA_POINTS = 100;
    public static final int[] ROCK_POINTS = {1000, 2500, 4000, 6000, 8000, 10000, 12000, 15000};
    public static final int DIG_POINTS = 10;           // for each cell's worth of new tunnel

    public enum Dir {
        UP(0, -1), DOWN(0, 1), LEFT(-1, 0), RIGHT(1, 0);
        public final int dx, dy;
        Dir(int dx, int dy) { this.dx = dx; this.dy = dy; }
        boolean horizontal() { return dx != 0; }
        Dir opposite() {
            return switch (this) { case UP -> DOWN; case DOWN -> UP; case LEFT -> RIGHT; case RIGHT -> LEFT; };
        }
    }

    public enum CritterType { MOLE, GHOST }

    public enum CritterState { WALK, DRIFT, INFLATED, POPPED, CRUSHED }

    /** A mole or a ghost. Its x, y is the top-left of its 16x16 box, in field pixels. */
    public static class Critter {
        public final CritterType type;
        public double x, y;
        public final double startX, startY;
        public Dir dir = Dir.LEFT;
        public CritterState state = CritterState.WALK;
        public int inflate;            // 0 = normal, 1..PUMPS_TO_POP-1 = blown up that much
        int deflateTimer;
        int walkTimer;                 // ticks of walking left before it starts drifting through dirt
        int driftTicks;                // ticks it has been drifting
        public int stateTicks;         // ticks since it popped or was crushed (for the animation)
        public int animTicks;
        public double prevX, prevY;
        Rock crushedBy;

        Critter(CritterType type, double x, double y) {
            this.type = type;
            this.x = this.startX = this.prevX = x;
            this.y = this.startY = this.prevY = y;
        }

        public boolean alive() { return state != CritterState.POPPED && state != CritterState.CRUSHED; }
        /** Only a walking critter can catch the miner (drifting through dirt, it can't). */
        public boolean dangerous() { return state == CritterState.WALK; }
        /** While drifting: the tunnel cell it is settling into, once it has found one. */
        double settleX = -1, settleY = -1;
    }

    public enum RockState { SOLID, WOBBLE, FALL, BREAK, GONE }

    public static class Rock {
        public double x, y;
        public RockState state = RockState.SOLID;
        public int timer;
        public double prevY;
        int crushed;              // critters it has squashed
        boolean waitForMiner;     // the dirt under it was dug while the miner was right below
        Rock(double x, double y) { this.x = x; this.y = this.prevY = y; }
    }

    // ---- State ----
    private final Random random = new Random();
    /** true where the dirt has been dug out. */
    final boolean[][] dug = new boolean[HEIGHT / BLOCK][WIDTH / BLOCK];
    public double minerX, minerY;
    public Dir facing = Dir.RIGHT;
    private Dir lastVertical = Dir.DOWN, lastHorizontal = Dir.RIGHT;
    public boolean minerMoving;
    public boolean minerDigging;      // moving through dirt that wasn't dug yet
    public int minerAnimTicks;
    public final List<Critter> critters = new ArrayList<>();
    public final List<Rock> rocks = new ArrayList<>();

    // The pump line
    public boolean pumpOut;           // the line is out (shooting, or stuck in a critter)
    public double pumpLength;
    private boolean pumpRetracting;
    public Critter pumped;            // the critter it's stuck in, or null
    public int pumpAnimTicks;         // counts down after each pump, for the miner's swing
    private int holdPumpTimer;
    private boolean pumpWasDown;

    public int score;
    public int lives = START_LIVES;
    public int round = 1;
    public boolean dying;
    public int deathTicks;
    public boolean roundClear;
    public int roundClearTicks;
    public boolean gameOver;
    public int ticks;
    /** Ticks since the round (or the miner's next life) started; nothing moves for READY_TICKS. */
    public int readyTicks;
    public static final int READY_TICKS = 90;
    /** At the start of a round the miner digs down from the surface to this row while everyone waits. */
    public static final int START_ROW = 8;
    public boolean walkingIn;
    private double minerStepOwed;
    /** Where things were at the start of the last tick, so the screen can draw smoothly between ticks. */
    public double prevMinerX, prevMinerY;
    private int dugBlocksSincePoints;
    private int rocksDropped;
    public boolean bonusShowing;
    /** How many radishes have been picked up this game (for the pickup sound). */
    public int bonusesTaken;
    /** How many pumps this game (for the pump sound). */
    public int pumpCount;
    /** How many times the pump line has been shot out this game (for its sound). */
    public int pumpShots;
    /** How many critters have been popped this game (for the pop sound). */
    public int popCount;
    /** How many rocks have started falling this game (for the falling sound). */
    public int rockFalls;
    /** How many rocks have hit the ground this game (for the landing sound). */
    public int rocksLanded;
    /** How many critters have been flattened by rocks this game (for the squash sound). */
    public int squashCount;
    public int bonusTicks;
    public double bonusX, bonusY;
    private boolean bonusGivenThisRound;
    /** Points that just scored, shown for a moment where they happened. */
    public final List<double[]> popups = new ArrayList<>(); // {x, y, points, ticksLeft}

    public MoleMinerGame() {
        startRound();
    }

    // ---------------------------------------------------------------- round setup

    private void startRound() {
        for (boolean[] row : dug) {
            java.util.Arrays.fill(row, false);
        }
        critters.clear();
        rocks.clear();
        popups.clear();
        rocksDropped = 0;
        bonusShowing = false;
        bonusGivenThisRound = false;
        roundClear = false;
        readyTicks = 0;

        // The shaft from the surface down to the middle, where the miner starts
        int shaftCol = COLUMNS / 2 - 1;
        int middleRow = 8;
        // The miner walks in from the surface, digging his way down to the middle (see tick)
        placeMinerAtStart();
        minerY = prevMinerY = SURFACE_Y;
        facing = Dir.DOWN;
        walkingIn = true;

        // Critters in short tunnels of their own, away from the miner
        int count = Math.min(8, 3 + round);
        int ghosts = Math.min(count / 2, 1 + (round - 1) / 2);
        boolean[][] used = new boolean[ROWS][COLUMNS];
        for (int r = SKY_ROWS; r <= middleRow; r++) {
            used[r][shaftCol] = true;
        }
        for (int i = 0; i < count; i++) {
            for (int tries = 0; tries < 200; tries++) {
                boolean across = random.nextBoolean();
                int length = 3 + random.nextInt(2);
                int col = random.nextInt(COLUMNS - (across ? length : 0));
                int row = SKY_ROWS + 1 + random.nextInt(ROWS - SKY_ROWS - 1 - (across ? 0 : length));
                int endCol = across ? col + length - 1 : col;
                int endRow = across ? row : row + length - 1;
                if (!areaFree(used, col - 1, row - 1, endCol + 1, endRow + 1)
                        || Math.abs(col - shaftCol) + Math.abs(row - middleRow) < 5) {
                    continue;
                }
                for (int r = row; r <= endRow; r++) {
                    for (int c = col; c <= endCol; c++) {
                        used[r][c] = true;
                    }
                }
                digCells(col, row, endCol, endRow);
                CritterType type = i < ghosts ? CritterType.GHOST : CritterType.MOLE;
                int sc = across ? col + length / 2 : col;
                int sr = across ? row : row + length / 2;
                Critter c = new Critter(type, sc * CELL, sr * CELL);
                c.dir = across ? (random.nextBoolean() ? Dir.LEFT : Dir.RIGHT) : (random.nextBoolean() ? Dir.UP : Dir.DOWN);
                c.walkTimer = walkTime();
                critters.add(c);
                break;
            }
        }

        // Rocks in solid dirt, never right above a tunnel
        int rockCount = Math.min(6, 3 + (round - 1) / 2);
        for (int i = 0; i < rockCount; i++) {
            for (int tries = 0; tries < 200; tries++) {
                int col = random.nextInt(COLUMNS);
                int row = SKY_ROWS + 1 + random.nextInt(ROWS - SKY_ROWS - 3);
                if (used[row][col] || used[row + 1][col] || row > 0 && used[row - 1][col]
                        || col == shaftCol) {
                    continue;
                }
                used[row][col] = true;
                rocks.add(new Rock(col * CELL, row * CELL));
                break;
            }
        }
        dugBlocksSincePoints = 0;
    }

    private void placeMinerAtStart() {
        minerX = (COLUMNS / 2 - 1) * CELL;
        minerY = START_ROW * CELL;
        prevMinerX = minerX;
        prevMinerY = minerY;
        minerStepOwed = 0;
        facing = Dir.RIGHT;
        lastVertical = Dir.DOWN;
        lastHorizontal = Dir.RIGHT;
        releasePump();
    }

    private static boolean areaFree(boolean[][] used, int c1, int r1, int c2, int r2) {
        for (int r = Math.max(0, r1); r <= Math.min(ROWS - 1, r2); r++) {
            for (int c = Math.max(0, c1); c <= Math.min(COLUMNS - 1, c2); c++) {
                if (used[r][c]) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Digs a straight tunnel from one cell to another (same row or column), the way the miner would. */
    private void digCells(int c1, int r1, int c2, int r2) {
        Dir along = r1 == r2 ? Dir.RIGHT : Dir.DOWN;
        int steps = Math.max(Math.abs(c2 - c1), Math.abs(r2 - r1)) * CELL;
        for (int i = 0; i <= steps; i++) {
            double t = steps == 0 ? 0 : (double) i / steps;
            digBox((c1 + (c2 - c1) * t) * CELL, (r1 + (r2 - r1) * t) * CELL, along);
        }
    }

    /**
     * Digs out the 16x16 box at (x, y) for something moving along the given direction: the full length that
     * way, but TUNNEL_SIDE pixels short on each side across it. Returns how many pixels were newly dug.
     */
    private int digBox(double x, double y, Dir along) {
        int newly = 0;
        int x0 = (int) Math.round(x), y0 = (int) Math.round(y);
        int sideX = along.horizontal() ? 0 : TUNNEL_SIDE;
        int sideY = along.horizontal() ? TUNNEL_SIDE : 0;
        int left = x0 + sideX, right = x0 + CELL - sideX - 1, top = y0 + sideY, bottom = y0 + CELL - sideY - 1;
        double r = TUNNEL_ROUNDING;
        for (int py = Math.max(DIRT_TOP, top); py <= Math.min(HEIGHT - 1, bottom); py++) {
            for (int px = Math.max(0, left); px <= Math.min(WIDTH - 1, right); px++) {
                // Round off the box's corners, so tunnel ends (and turns) are rounded
                double cx = px - left < r ? r - (px - left) - 0.5 : right - px < r ? r - (right - px) - 0.5 : 0;
                double cy = py - top < r ? r - (py - top) - 0.5 : bottom - py < r ? r - (bottom - py) - 0.5 : 0;
                if (cx > 0 && cy > 0 && cx * cx + cy * cy > r * r) {
                    continue;
                }
                if (!dug[py][px]) {
                    dug[py][px] = true;
                    newly++;
                }
            }
        }
        return newly;
    }
    /** Digs out a whole box with square corners (the hole a fallen rock leaves). */
    private void digSquare(double x, double y) {
        for (int py = (int) y; py < y + CELL && py < HEIGHT; py++) {
            for (int px = (int) x; px < x + CELL && px < WIDTH; px++) {
                if (py >= DIRT_TOP && px >= 0) {
                    dug[py][px] = true;
                }
            }
        }
    }

    private int walkTime() {
        int base = Math.max(180, 600 - round * 40);
        return base + random.nextInt(base);
    }

    // ---------------------------------------------------------------- map questions

    public boolean isDug(int bx, int by) {
        return by >= 0 && by < dug.length && bx >= 0 && bx < dug[0].length && dug[by][bx];
    }

    /**
     * True if the middle of the 16x16 box at (x, y) is dug out (everything but INNER pixels around the edge,
     * so the thin side lines don't count). Sky doesn't count.
     */
    private boolean boxDug(double x, double y) {
        if (x < 0 || y < DIRT_TOP || x + CELL > WIDTH || y + CELL > HEIGHT) {
            return false;
        }
        int x0 = (int) Math.round(x), y0 = (int) Math.round(y);
        for (int j = INNER; j < CELL - INNER; j++) {
            for (int i = INNER; i < CELL - INNER; i++) {
                if (!dug[y0 + j][x0 + i]) {
                    return false;
                }
            }
        }
        return true;
    }

    /** True if a critter can walk from the cell at (x, y) one cell in direction d: no dirt line in between. */
    private boolean canWalk(double x, double y, Dir d) {
        double nx = x + d.dx * CELL, ny = y + d.dy * CELL;
        return boxDug(nx, ny) && boxDug(x + d.dx * CELL / 2.0, y + d.dy * CELL / 2.0) && rockAt(nx, ny, null) == null;
    }

    private boolean pointDug(double x, double y) {
        if (y < DIRT_TOP) {
            return y >= SURFACE_Y; // the surface row is open air
        }
        return isDug((int) (x / BLOCK), (int) (y / BLOCK));
    }

    private Rock rockAt(double x, double y, Rock except) {
        for (Rock r : rocks) {
            if (r != except && (r.state == RockState.SOLID || r.state == RockState.WOBBLE || r.state == RockState.FALL)
                    && overlap(x, y, r.x, r.y, 0)) {
                return r;
            }
        }
        return null;
    }

    static boolean overlap(double x1, double y1, double x2, double y2, double margin) {
        return Math.abs(x1 - x2) < CELL - margin && Math.abs(y1 - y2) < CELL - margin;
    }

    /** Which of the four layers a y position is in (0 = top, 3 = deepest). */
    public static int layerOf(double y) {
        int row = (int) ((y + CELL / 2.0) / CELL);
        int layer = 0;
        for (int i = 0; i < LAYER_START_ROWS.length; i++) {
            if (row >= LAYER_START_ROWS[i]) {
                layer = i;
            }
        }
        return layer;
    }

    // ---------------------------------------------------------------- the tick

    /**
     * One 1/60 s step. dir is the arrow held (null for none), pump is whether Space is held.
     */
    public void tick(Dir dir, boolean pump) {
        ticks++;
        prevMinerX = minerX;
        prevMinerY = minerY;
        for (Critter c : critters) {
            c.prevX = c.x;
            c.prevY = c.y;
        }
        for (Rock r : rocks) {
            r.prevY = r.y;
        }
        popups.removeIf(p -> --p[3] <= 0);
        if (gameOver) {
            return;
        }
        if (roundClear) {
            if (++roundClearTicks >= ROUND_CLEAR_TICKS) {
                round++;
                startRound();
            }
            return;
        }
        if (dying) {
            if (++deathTicks >= DEATH_TICKS) {
                dying = false;
                lives--;
                if (lives <= 0) {
                    gameOver = true;
                } else {
                    restartAfterDeath();
                }
            }
            updateRocks(); // a falling rock still lands
            return;
        }
        if (walkingIn) {
            // The round's opening: he digs straight down from the surface while everyone waits
            updateMiner(Dir.DOWN, false);
            if (minerY >= START_ROW * CELL) {
                minerY = START_ROW * CELL;
                walkingIn = false;
                readyTicks = READY_TICKS - 30; // a moment's pause, then go
            }
            return;
        }
        if (readyTicks < READY_TICKS) {
            readyTicks++;
            return; // "ROUND n" / "READY!" while everyone waits
        }
        updateMiner(dir, pump);
        updateCritters();
        updateRocks();
        updateBonus();
        if (critters.stream().noneMatch(Critter::alive)
                && critters.stream().allMatch(c -> c.stateTicks > POP_TICKS)
                && rocks.stream().noneMatch(r -> r.state == RockState.FALL)) {
            roundClear = true;
            roundClearTicks = 0;
            releasePump();
        }
    }

    private void restartAfterDeath() {
        placeMinerAtStart();
        readyTicks = 0;
        for (Critter c : critters) {
            if (c.alive()) {
                c.x = c.prevX = c.startX;
                c.y = c.prevY = c.startY;
                c.state = CritterState.WALK;
                c.inflate = 0;
                c.settleX = c.settleY = -1;
                c.walkTimer = walkTime();
            }
        }
    }

    // ---------------------------------------------------------------- the miner

    private void updateMiner(Dir dir, boolean pumpHeld) {
        boolean pumpPressed = pumpHeld && !pumpWasDown;
        pumpWasDown = pumpHeld;
        if (pumpAnimTicks > 0) {
            pumpAnimTicks--;
        }
        minerMoving = false;
        minerDigging = false;

        // Moving lets go of the pump
        if (dir != null && pumpOut && (pumped != null || pumpRetracting)) {
            releasePump();
        }

        if (pumpOut) {
            updatePump(pumpHeld, pumpPressed);
            return;
        }
        if (pumpPressed) {
            pumpOut = true;
            pumpShots++;
            pumpRetracting = false;
            pumpLength = 0;
            pumped = null;
            pumpAnimTicks = 10;
            return;
        }
        if (dir == null) {
            return;
        }
        // Turns only happen on the grid: he keeps going the way he was until the next grid line, then turns
        Dir move = dir;
        if (dir.horizontal() && minerY % CELL != 0) {
            move = keepGoing(lastVertical);
        } else if (!dir.horizontal() && minerX % CELL != 0) {
            move = keepGoing(lastHorizontal);
        }
        // He steps one pixel at a time, every other tick (MINER_SPEED), like the arcade
        minerStepOwed += MINER_SPEED;
        boolean stepNow = minerStepOwed >= 1;
        if (stepNow) {
            minerStepOwed -= 1;
        }
        double nx = minerX + (stepNow ? move.dx : 0);
        double ny = minerY + (stepNow ? move.dy : 0);
        if (stepNow && (minerX + move.dx < 0 || minerX + move.dx > WIDTH - CELL
                || minerY + move.dy < SURFACE_Y || minerY + move.dy > HEIGHT - CELL)) {
            facing = dir;
            return;
        }
        if (nx < 0 || nx > WIDTH - CELL || ny < SURFACE_Y || ny > HEIGHT - CELL) {
            facing = dir;
            return;
        }
        if (rockAt(minerX + move.dx, minerY + move.dy, null) != null) {
            facing = move;
            return;
        }
        boolean wasDug = boxDug(minerX + move.dx, minerY + move.dy) || minerY + move.dy < DIRT_TOP;
        minerX = nx;
        minerY = ny;
        facing = move;
        if (move.horizontal()) {
            lastHorizontal = move;
        } else {
            lastVertical = move;
        }
        minerMoving = true;
        minerDigging = !wasDug;
        minerAnimTicks++;
        int newly = digBox(minerX, minerY, move);
        dugBlocksSincePoints += newly;
        int perCell = (CELL / BLOCK) * (CELL / BLOCK);
        while (dugBlocksSincePoints >= perCell) {
            dugBlocksSincePoints -= perCell;
            score += DIG_POINTS;
        }
        // Picking up the radish
        if (bonusShowing && overlap(minerX, minerY, bonusX, bonusY, 4)) {
            bonusShowing = false;
            bonusesTaken++;
            int points = 400 + 200 * Math.min(round - 1, 8);
            addPoints(points, bonusX, bonusY);
        }
    }

    /** The way he was going, to reach the next grid line before turning (back the other way if a rock blocks it). */
    private Dir keepGoing(Dir way) {
        return rockAt(minerX + way.dx, minerY + way.dy, null) != null ? way.opposite() : way;
    }

    private void updatePump(boolean held, boolean pressed) {
        double cx = minerX + CELL / 2.0, cy = minerY + CELL / 2.0;
        if (pumped == null) {
            if (pumpRetracting) {
                // Missed: the line pulls back in
                pumpLength -= PUMP_LINE_SPEED * 2;
                if (pumpLength <= 0) {
                    releasePump();
                }
                return;
            }
            // The line moves a few pixels a tick; each pixel is checked so it can't skip over thin dirt
            for (int step = 0; step < PUMP_LINE_SPEED; step++) {
                double next = pumpLength + 1;
                if (next > PUMP_REACH) {
                    pumpRetracting = true;
                    return;
                }
                double tipX = cx + facing.dx * (CELL / 2.0 + next);
                double tipY = cy + facing.dy * (CELL / 2.0 + next);
                // It stops at dirt and rocks (checked first, so it can't reach a critter through them)
                Rock rock = rockAt(tipX - CELL / 2.0, tipY - CELL / 2.0, null);
                if (!pointDug(tipX, tipY) || tipX < 0 || tipX >= WIDTH
                        || rock != null && rock.state != RockState.FALL && contains(rock, tipX, tipY)) {
                    pumpRetracting = true; // hit dirt or a rock: pulls back
                    return;
                }
                // Did it reach a critter?
                for (Critter c : critters) {
                    if ((c.state == CritterState.WALK || c.state == CritterState.INFLATED)
                            && tipX >= c.x && tipX <= c.x + CELL && tipY >= c.y && tipY <= c.y + CELL) {
                        pumped = c;
                        pumpLength = next;
                        c.state = CritterState.INFLATED;
                        pumpCritter();
                        return;
                    }
                }
                pumpLength = next;
            }
            return;
        }
        // Stuck in a critter: each press (or holding) pumps it up
        if (!pumped.alive() || pumped.state != CritterState.INFLATED) {
            releasePump();
            return;
        }
        if (pressed) {
            holdPumpTimer = HOLD_PUMP_TICKS;
            pumpCritter();
        } else if (held && --holdPumpTimer <= 0) {
            holdPumpTimer = HOLD_PUMP_TICKS;
            pumpCritter();
        }
    }

    private static boolean contains(Rock r, double x, double y) {
        return x >= r.x && x <= r.x + CELL && y >= r.y && y <= r.y + CELL;
    }

    private void pumpCritter() {
        Critter c = pumped;
        pumpAnimTicks = 10;
        pumpCount++;
        c.inflate++;
        c.deflateTimer = DEFLATE_TICKS;
        if (c.inflate >= PUMPS_TO_POP) {
            c.state = CritterState.POPPED;
            c.stateTicks = 0;
            popCount++;
            int points = POP_POINTS[layerOf(c.y)] + (c.type == CritterType.GHOST ? GHOST_EXTRA_POINTS : 0);
            addPoints(points, c.x, c.y);
            releasePump();
        }
    }

    private void releasePump() {
        pumpOut = false;
        pumpRetracting = false;
        pumpLength = 0;
        pumped = null;
    }

    private void addPoints(int points, double x, double y) {
        score += points;
        popups.add(new double[]{x, y, points, 60});
    }

    private void killMiner() {
        if (dying) {
            return;
        }
        dying = true;
        deathTicks = 0;
        releasePump();
    }

    // ---------------------------------------------------------------- critters

    private void updateCritters() {
        double speed = CRITTER_SPEED + CRITTER_SPEED_PER_ROUND * (round - 1);
        for (Critter c : critters) {
            c.animTicks++;
            switch (c.state) {
                case POPPED, CRUSHED -> {
                    c.stateTicks++;
                    if (c.state == CritterState.CRUSHED && c.crushedBy != null
                            && c.crushedBy.state == RockState.FALL) {
                        c.y = c.crushedBy.y + 4; // carried down under the rock
                    }
                }
                case INFLATED -> {
                    if (pumped != c && --c.deflateTimer <= 0) {
                        c.inflate--;
                        c.deflateTimer = DEFLATE_TICKS;
                        if (c.inflate <= 0) {
                            c.inflate = 0;
                            c.state = CritterState.WALK;
                        }
                    } else if (pumped == c && --c.deflateTimer <= 0) {
                        c.inflate--;
                        c.deflateTimer = DEFLATE_TICKS;
                        if (c.inflate <= 0) {
                            c.inflate = 0;
                            c.state = CritterState.WALK;
                            releasePump();
                        }
                    }
                }
                case WALK -> walk(c, speed);
                case DRIFT -> drift(c, speed);
            }
            if (c.dangerous() && overlap(c.x, c.y, minerX, minerY, 5)) {
                killMiner();
            }
        }
    }

    private void walk(Critter c, double speed) {
        if (--c.walkTimer <= 0) {
            c.state = CritterState.DRIFT;
            c.driftTicks = 0;
            return;
        }
        boolean onGrid = Math.abs(c.x - Math.round(c.x / CELL) * CELL) < 0.01
                && Math.abs(c.y - Math.round(c.y / CELL) * CELL) < 0.01;
        if (onGrid) {
            c.x = Math.round(c.x / CELL) * CELL;
            c.y = Math.round(c.y / CELL) * CELL;
            c.dir = chooseDir(c);
            if (c.dir == null) {
                c.dir = Dir.LEFT;
                return; // boxed in: waits (it will drift out later)
            }
        }
        double nx = c.x + c.dir.dx * speed, ny = c.y + c.dir.dy * speed;
        // Never step past the next grid line in one go
        if (c.dir.horizontal()) {
            double line = c.dir.dx > 0 ? Math.floor(c.x / CELL) * CELL + CELL : Math.ceil(c.x / CELL) * CELL - CELL;
            if ((c.dir.dx > 0 && nx > line) || (c.dir.dx < 0 && nx < line)) {
                nx = line;
            }
        } else {
            double line = c.dir.dy > 0 ? Math.floor(c.y / CELL) * CELL + CELL : Math.ceil(c.y / CELL) * CELL - CELL;
            if ((c.dir.dy > 0 && ny > line) || (c.dir.dy < 0 && ny < line)) {
                ny = line;
            }
        }
        c.x = nx;
        c.y = ny;
    }

    /** At a grid point: which way to go next through the tunnels (null if there's nowhere). */
    private Dir chooseDir(Critter c) {
        List<Dir> open = new ArrayList<>();
        for (Dir d : Dir.values()) {
            double nx = c.x + d.dx * CELL, ny = c.y + d.dy * CELL;
            if (canWalk(c.x, c.y, d)) {
                open.add(d);
            }
        }
        if (open.isEmpty()) {
            return null;
        }
        if (open.size() > 1) {
            open.remove(c.dir.opposite()); // no turning back unless it's a dead end
        }
        if (random.nextDouble() < 0.5) {
            // Head toward the miner when it can
            Dir best = null;
            double bestDistance = Double.MAX_VALUE;
            for (Dir d : open) {
                double dist = Math.hypot(c.x + d.dx * CELL - minerX, c.y + d.dy * CELL - minerY);
                if (dist < bestDistance) {
                    bestDistance = dist;
                    best = d;
                }
            }
            return best;
        }
        if (open.contains(c.dir) && random.nextDouble() < 0.6) {
            return c.dir;
        }
        return open.get(random.nextInt(open.size()));
    }

    /** Drifting straight through the dirt toward the miner, until it comes out in a tunnel. */
    private void drift(Critter c, double speed) {
        c.driftTicks++;
        if (c.settleX >= 0) {
            // Coming out into the tunnel it found
            double sx = c.settleX - c.x, sy = c.settleY - c.y, d = Math.hypot(sx, sy);
            if (d <= DRIFT_SPEED) {
                c.x = c.settleX;
                c.y = c.settleY;
                c.settleX = c.settleY = -1;
                c.state = CritterState.WALK;
                c.walkTimer = walkTime();
                Dir way = chooseDir(c);
                c.dir = way == null ? Dir.LEFT : way;
            } else {
                c.x += sx / d * DRIFT_SPEED;
                c.y += sy / d * DRIFT_SPEED;
            }
            return;
        }
        double tx = minerX - c.x, ty = minerY - c.y;
        double dist = Math.hypot(tx, ty);
        double driftSpeed = DRIFT_SPEED * (c.type == CritterType.GHOST ? 1.25 : 1) * (speed / CRITTER_SPEED);
        if (dist > 0.01) {
            c.x += tx / dist * driftSpeed;
            c.y += ty / dist * driftSpeed;
            c.dir = Math.abs(tx) > Math.abs(ty) ? (tx > 0 ? Dir.RIGHT : Dir.LEFT) : (ty > 0 ? Dir.DOWN : Dir.UP);
        }
        c.y = Math.max(DIRT_TOP, c.y);
        // After a second, it settles into the first tunnel cell it passes through
        if (c.driftTicks > 60) {
            double gx = Math.round(c.x / CELL) * CELL, gy = Math.round(c.y / CELL) * CELL;
            if (boxDug(gx, gy) && rockAt(gx, gy, null) == null) {
                c.settleX = gx;
                c.settleY = gy;
            }
        }
    }

    // ---------------------------------------------------------------- rocks

    private void updateRocks() {
        for (Rock r : rocks) {
            switch (r.state) {
                case SOLID -> {
                    if (boxDug(r.x, r.y + CELL)) {
                        // The dirt below is gone. If the miner is right under it, it waits until he moves off.
                        boolean minerUnder = overlap(minerX, minerY, r.x, r.y + CELL, 0) && !dying;
                        if (minerUnder) {
                            r.waitForMiner = true;
                        } else {
                            r.state = RockState.WOBBLE;
                            r.timer = ROCK_WOBBLE_TICKS;
                        }
                    }
                }
                case WOBBLE -> {
                    if (--r.timer <= 0) {
                        r.state = RockState.FALL;
                        rockFalls++;
                        digSquare(r.x, r.y); // the hole it leaves
                    }
                }
                case FALL -> {
                    r.y += ROCK_FALL_SPEED;
                    if (r.y % CELL == 0 && !boxDug(r.x, r.y + CELL)) {
                        land(r); // dirt (or the bottom) right under it
                        continue;
                    }
                    for (Critter c : critters) {
                        if (c.alive() && overlap(c.x, c.y, r.x, r.y, 4)) {
                            c.state = CritterState.CRUSHED;
                            c.stateTicks = 0;
                            squashCount++;
                            c.crushedBy = r;
                            if (pumped == c) {
                                releasePump();
                            }
                            r.crushed++;
                        }
                    }
                    if (!dying && overlap(minerX, minerY, r.x, r.y, 4)) {
                        killMiner();
                    }
                }
                case BREAK -> {
                    if (--r.timer <= 0) {
                        r.state = RockState.GONE;
                    }
                }
                default -> { }
            }
        }
    }

    private void land(Rock r) {
        r.state = RockState.BREAK;
        r.timer = ROCK_BREAK_TICKS;
        rocksDropped++;
        rocksLanded++;
        if (r.crushed > 0) {
            addPoints(ROCK_POINTS[Math.min(r.crushed, ROCK_POINTS.length) - 1], r.x, r.y);
        }
        for (Critter c : critters) {
            if (c.crushedBy == r) {
                c.stateTicks = Math.max(c.stateTicks, 0);
            }
        }
        if (rocksDropped >= 2 && !bonusGivenThisRound) {
            bonusGivenThisRound = true;
            bonusShowing = true;
            bonusTicks = BONUS_TICKS;
            bonusX = (COLUMNS / 2 - 1) * CELL;
            bonusY = 8 * CELL;
        }
    }

    private void updateBonus() {
        if (bonusShowing && --bonusTicks <= 0) {
            bonusShowing = false;
        }
    }

    // ---------------------------------------------------------------- for drawing

    /** The tip of the pump line, or null when it isn't out. */
    public double[] pumpTip() {
        if (!pumpOut) {
            return null;
        }
        double cx = minerX + CELL / 2.0, cy = minerY + CELL / 2.0;
        return new double[]{cx + facing.dx * (CELL / 2.0 + pumpLength), cy + facing.dy * (CELL / 2.0 + pumpLength)};
    }

    /** The way the miner last moved sideways (he faces it while going up or down). */
    public Dir lastHorizontal() {
        return lastHorizontal;
    }

    public int critterSpeedPercent() {
        return (int) Math.round(100 * (CRITTER_SPEED + CRITTER_SPEED_PER_ROUND * (round - 1)) / CRITTER_SPEED);
    }
}
