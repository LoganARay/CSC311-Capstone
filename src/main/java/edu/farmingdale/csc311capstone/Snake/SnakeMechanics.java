package edu.farmingdale.csc311capstone.Snake;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * All of the Snake rules, with no JavaFX code, so it can be unit tested.
 * The controller calls {@link #step()} once every {@link #tickIntervalMs()} milliseconds
 * and redraws the board from the getters.
 */
public final class SnakeMechanics {

    public record Point(int x, int y) { }

    public enum Direction {
        UP(0, -1), DOWN(0, 1), LEFT(-1, 0), RIGHT(1, 0);

        public final int dx;
        public final int dy;

        Direction(int dx, int dy) {
            this.dx = dx;
            this.dy = dy;
        }

        public Direction opposite() {
            return switch (this) {
                case UP -> DOWN;
                case DOWN -> UP;
                case LEFT -> RIGHT;
                case RIGHT -> LEFT;
            };
        }
    }

    public enum State { READY, RUNNING, PAUSED, GAME_OVER, WON }

    /**
     * Things that happened during a step, so the controller can play sounds
     * without the rules needing to know about audio. Read them with {@link #pollEvents()}.
     */
    public enum Event {
        ATE_APPLE,
        ATE_GOLDEN_APPLE,
        CRASHED,   // hit a wall, a rock or itself
        TIME_UP,   // Time Attack clock ran out
        WON,       // filled the whole board
        ATE_HEART,     // the apple eaten was a heart (comes along with ATE_APPLE)
        HAMMER_SMASH,  // the hammer smashed a rock instead of crashing
        HAMMER_BROKE,  // ... and that was its last use
        WHIP_GRAB,     // the whip grabbed an apple from beside the head
        WHIP_SNAPPED,  // the whip's last apple grab
        REWOUND        // the clock saved a crash by turning time back
    }

    // Tunable numbers
    public static final int DEFAULT_WIDTH = 24;
    public static final int DEFAULT_HEIGHT = 20;
    public static final int STARTING_LENGTH = 3;
    public static final int NORMAL_TICK_MS = 120;
    public static final int SPEED_RUSH_START_MS = 140;
    public static final int SPEED_RUSH_MIN_MS = 45;
    public static final int SPEED_RUSH_MS_PER_APPLE = 7;
    public static final int TIME_ATTACK_TICK_MS = 100;
    public static final int TIME_ATTACK_START_MS = 60_000;
    public static final int TIME_ATTACK_BONUS_MS = 2_000;
    public static final int GOLDEN_APPLE_POINTS = 5;
    public static final int GOLDEN_APPLE_LIFETIME_TICKS = 45;
    public static final int GOLDEN_APPLE_CHANCE = 4;        // 1 in 4 after each normal apple
    public static final int HEART_CHANCE = 10;              // 1 in 10 apples looks like a heart instead
    public static final int OBSTACLES_AT_START = 4;
    public static final int OBSTACLE_SAFE_DISTANCE = 4;     // rocks never spawn this close to the head

    // Black market items
    public static final int CLOCK_USES = 5;         // crashes a clock can undo before it's used up
    public static final int HAMMER_USES = 10;       // rocks a hammer can smash before it breaks
    public static final int WHIP_GRABS = 100;       // apples a whip lasts for before it snaps
    public static final int REWIND_MS = 3_000;      // how far back the clock turns time

    private final int width;
    private final int height;
    private final Mode mode;
    private final Random random;

    private final Deque<Point> body = new ArrayDeque<>();     // head is first
    private final Deque<Direction> pendingTurns = new ArrayDeque<>();
    private final Set<Point> obstacles = new LinkedHashSet<>();
    private final Set<Point> keepClear = new HashSet<>();
    private final List<Event> events = new ArrayList<>();

    private Direction direction = Direction.RIGHT;
    private State state = State.READY;
    private Point food;
    private boolean foodIsHeart;   // just looks different: same points and sound as an apple
    private Point goldenApple;
    private int goldenTicksLeft;
    private int score;
    private int applesEaten;
    private long timeLeftMs;
    private String endReason = "";

    // Items from the black market. The controller hands them in and saves what's left.
    private int clockUses;
    private int hammerUses;
    private int whipGrabs;
    private boolean justRewound;

    /** What the board looked like a moment ago, so the clock can turn time back. */
    private record Snapshot(List<Point> body, Direction direction, Point food, boolean foodIsHeart,
                            Point goldenApple, int goldenTicksLeft, Set<Point> obstacles,
                            int score, int applesEaten, long timeLeftMs, long playedMs) { }

    private final Deque<Snapshot> history = new ArrayDeque<>();
    private long playedMs;   // game time so far, used to find the snapshot from REWIND_MS ago

    public SnakeMechanics(Mode mode) {
        this(mode, DEFAULT_WIDTH, DEFAULT_HEIGHT, new Random());
    }

    public SnakeMechanics(Mode mode, int width, int height, Random random) {
        if (width < 8 || height < 6) {
            throw new IllegalArgumentException("Board too small");
        }
        this.mode = mode;
        this.width = width;
        this.height = height;
        this.random = random;
        reset();
    }

    /** Puts everything back to the starting position. */
    public void reset() {
        body.clear();
        pendingTurns.clear();
        obstacles.clear();
        events.clear();
        direction = Direction.RIGHT;
        state = State.READY;
        goldenApple = null;
        goldenTicksLeft = 0;
        score = 0;
        applesEaten = 0;
        endReason = "";
        timeLeftMs = mode == Mode.TIME_ATTACK ? TIME_ATTACK_START_MS : 0;
        history.clear();
        playedMs = 0;
        justRewound = false;

        int startX = width / 4 + STARTING_LENGTH - 1;
        int startY = height / 2;
        for (int i = 0; i < STARTING_LENGTH; i++) {
            body.addLast(new Point(startX - i, startY));
        }
        if (mode == Mode.OBSTACLES) {
            for (int i = 0; i < OBSTACLES_AT_START; i++) {
                addObstacle();
            }
        }
        newFood();
    }

    // ------------------------------------------------------------------ input

    public void start() {
        if (state == State.READY || state == State.PAUSED) {
            justRewound = false;
            state = State.RUNNING;
        }
    }

    public void togglePause() {
        if (state == State.RUNNING) {
            state = State.PAUSED;
        } else if (state == State.PAUSED || state == State.READY) {
            justRewound = false;
            state = State.RUNNING;
        }
    }

    /**
     * Queues a turn. Up to two turns are buffered so quick key presses
     * (like a fast U-turn: UP then LEFT) aren't lost between ticks.
     * Reversing straight into yourself is ignored.
     */
    public void turn(Direction newDirection) {
        Direction last = pendingTurns.isEmpty() ? direction : pendingTurns.peekLast();
        if (newDirection == last || newDirection == last.opposite()) {
            return;
        }
        if (pendingTurns.size() < 2) {
            pendingTurns.addLast(newDirection);
        }
    }

    // ------------------------------------------------------------------ game loop

    /** Advances the game by one move. */
    public void step() {
        if (state != State.RUNNING) {
            return;
        }

        remember();
        playedMs += tickIntervalMs();

        if (mode == Mode.TIME_ATTACK) {
            timeLeftMs -= tickIntervalMs();
            if (timeLeftMs <= 0) {
                timeLeftMs = 0;
                events.add(Event.TIME_UP);
                end(State.GAME_OVER, "Time's up!");
                return;
            }
        }

        if (!pendingTurns.isEmpty()) {
            direction = pendingTurns.pollFirst();
        }

        Point head = body.peekFirst();
        int nx = head.x() + direction.dx;
        int ny = head.y() + direction.dy;

        if (wrapsAround()) {
            nx = Math.floorMod(nx, width);
            ny = Math.floorMod(ny, height);
        } else if (nx < 0 || ny < 0 || nx >= width || ny >= height) {
            crash("You hit the wall.");
            return;
        }
        Point next = new Point(nx, ny);

        if (obstacles.contains(next)) {
            if (hammerUses > 0) {
                obstacles.remove(next);        // smash!
                hammerUses--;
                events.add(Event.HAMMER_SMASH);
                if (hammerUses == 0) {
                    events.add(Event.HAMMER_BROKE);
                }
            } else {
                crash("You crashed into a rock.");
                return;
            }
        }

        // With the whip, apples one square to the left or right of the head get grabbed too.
        Set<Point> reach = new HashSet<>();
        reach.add(next);
        if (whipGrabs > 0) {
            reach.addAll(sideSquares(next, direction));
        }
        boolean eatsApple = food != null && reach.contains(food);
        boolean eatsGolden = goldenApple != null && reach.contains(goldenApple);
        boolean grows = eatsApple || eatsGolden;

        // The tail moves out of the way this tick unless we're growing.
        Point tail = body.peekLast();
        if (body.contains(next) && (grows || !next.equals(tail))) {
            crash("You ran into yourself.");
            return;
        }

        body.addFirst(next);
        if (!grows) {
            body.removeLast();
        }

        boolean grabbedFromSide = (eatsApple && !next.equals(food))
                || (eatsGolden && !next.equals(goldenApple));
        if (grabbedFromSide) {
            events.add(Event.WHIP_GRAB);
        }
        if (whipGrabs > 0 && grows) {
            whipGrabs -= (eatsApple ? 1 : 0) + (eatsGolden ? 1 : 0);
            if (whipGrabs <= 0) {
                whipGrabs = 0;
                events.add(Event.WHIP_SNAPPED);
            }
        }
        if (eatsGolden) {
            score += GOLDEN_APPLE_POINTS;
            goldenApple = null;
            events.add(Event.ATE_GOLDEN_APPLE);
        }
        if (eatsApple) {
            score += pointsPerApple();
            applesEaten++;
            events.add(Event.ATE_APPLE);
            if (foodIsHeart) {
                events.add(Event.ATE_HEART);
            }
            onAppleEaten();
            if (state != State.RUNNING) {
                return; // the board filled up
            }
        }

        if (goldenApple != null && --goldenTicksLeft <= 0) {
            goldenApple = null;
        }
    }

    private void onAppleEaten() {
        if (mode == Mode.TIME_ATTACK) {
            timeLeftMs += TIME_ATTACK_BONUS_MS;
            if (goldenApple == null && random.nextInt(GOLDEN_APPLE_CHANCE) == 0) {
                goldenApple = randomEmptyCell();
                goldenTicksLeft = GOLDEN_APPLE_LIFETIME_TICKS;
            }
        }
        if (mode == Mode.OBSTACLES) {
            addObstacle();
        }
        newFood();
        if (food == null) {
            events.add(Event.WON);
            end(State.WON, "You filled the whole board!");
        }
    }

    /** Puts a new apple on the board; 1 time in HEART_CHANCE it's a heart. */
    private void newFood() {
        food = randomEmptyCell();
        foodIsHeart = random.nextInt(HEART_CHANCE) == 0;
    }

    private void crash(String reason) {
        if (clockUses > 0 && !history.isEmpty()) {
            rewind();
            return;
        }
        events.add(Event.CRASHED);
        end(State.GAME_OVER, reason);
    }

    // ------------------------------------------------------------------ the clock

    /** Saves how the board looks right now, keeping only the last REWIND_MS of game time. */
    private void remember() {
        history.addLast(new Snapshot(new ArrayList<>(body), direction, food, foodIsHeart,
                goldenApple, goldenTicksLeft, new LinkedHashSet<>(obstacles),
                score, applesEaten, timeLeftMs, playedMs));
        while (history.size() > 1 && playedMs - history.peekFirst().playedMs() > REWIND_MS) {
            history.pollFirst();
        }
    }

    /** Uses one of the clock's uses: puts the board back the way it was REWIND_MS ago, and pauses. */
    private void rewind() {
        Snapshot then = history.peekFirst();
        body.clear();
        body.addAll(then.body());
        direction = then.direction();
        food = then.food();
        foodIsHeart = then.foodIsHeart();
        goldenApple = then.goldenApple();
        goldenTicksLeft = then.goldenTicksLeft();
        obstacles.clear();
        obstacles.addAll(then.obstacles());
        score = then.score();
        applesEaten = then.applesEaten();
        timeLeftMs = then.timeLeftMs();
        playedMs = then.playedMs();
        history.clear();
        pendingTurns.clear();
        clockUses--;
        justRewound = true;
        state = State.PAUSED;           // paused, so the player can see where they are before going on
        events.add(Event.REWOUND);
    }

    /** The squares to the left and right of p, from the point of view of something moving in direction d. */
    private List<Point> sideSquares(Point p, Direction d) {
        List<Point> sides = new ArrayList<>();
        Direction[] across = (d == Direction.UP || d == Direction.DOWN)
                ? new Direction[] {Direction.LEFT, Direction.RIGHT}
                : new Direction[] {Direction.UP, Direction.DOWN};
        for (Direction side : across) {
            Point n = neighbour(p, side);
            if (n != null) {
                sides.add(n);
            }
        }
        return sides;
    }

    // ------------------------------------------------------------------ items

    /** Hands the player's black market items to this game. */
    public void setItems(int clockUsesLeft, int hammerUsesLeft, int whipGrabsLeft) {
        this.clockUses = Math.max(0, clockUsesLeft);
        this.hammerUses = Math.max(0, hammerUsesLeft);
        this.whipGrabs = Math.max(0, whipGrabsLeft);
    }

    public int clockUsesLeft() { return clockUses; }
    public int hammerUsesLeft() { return hammerUses; }
    public int whipGrabsLeft() { return whipGrabs; }
    /** True right after the clock turned time back, until the player un-pauses. */
    public boolean justRewound() { return justRewound; }

    private void end(State finalState, String reason) {
        state = finalState;
        endReason = reason;
        pendingTurns.clear();
    }

    /**
     * Adds a rock somewhere fair. A spot is only used if, with the rock there:
     *  - every square without a rock still has at least 2 open sides (no dead-end pockets
     *    where you'd go in to get an apple and have no way back out), and
     *  - every square without a rock can still be reached (nothing gets sealed off).
     */
    private void addObstacle() {
        Point head = body.peekFirst();
        List<Point> options = new ArrayList<>();
        for (Point p : emptyCells()) {
            int distance = Math.abs(p.x() - head.x()) + Math.abs(p.y() - head.y());
            if (distance >= OBSTACLE_SAFE_DISTANCE) {
                options.add(p);
            }
        }
        Collections.shuffle(options, random);
        for (Point p : options) {
            obstacles.add(p);
            if (rocksLeaveNoTraps(p)) {
                return;
            }
            obstacles.remove(p);   // not fair here, try the next spot
        }
    }

    /** True if the rocks (including the one just placed at 'added') leave no dead ends and seal nothing off. */
    private boolean rocksLeaveNoTraps(Point added) {
        // Only squares next to the new rock can lose an open side.
        for (Direction d : Direction.values()) {
            Point n = neighbour(added, d);
            if (n != null && !obstacles.contains(n) && openSides(n) < 2) {
                return false;
            }
        }
        // Every square without a rock must still connect to every other one.
        Point start = null;
        int open = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Point p = new Point(x, y);
                if (!obstacles.contains(p)) {
                    open++;
                    if (start == null) {
                        start = p;
                    }
                }
            }
        }
        Set<Point> seen = new HashSet<>();
        ArrayDeque<Point> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            Point p = queue.poll();
            for (Direction d : Direction.values()) {
                Point n = neighbour(p, d);
                if (n != null && !obstacles.contains(n) && seen.add(n)) {
                    queue.add(n);
                }
            }
        }
        return seen.size() == open;
    }

    /** How many of the squares next to p are on the board and have no rock. */
    private int openSides(Point p) {
        int count = 0;
        for (Direction d : Direction.values()) {
            Point n = neighbour(p, d);
            if (n != null && !obstacles.contains(n)) {
                count++;
            }
        }
        return count;
    }

    /** The square next to p in direction d (wrapping in wrap modes), or null if that's off the board. */
    private Point neighbour(Point p, Direction d) {
        int x = p.x() + d.dx;
        int y = p.y() + d.dy;
        if (wrapsAround()) {
            return new Point(Math.floorMod(x, width), Math.floorMod(y, height));
        }
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return null;
        }
        return new Point(x, y);
    }

    /** A random empty square for an apple. Never under the score display, and never a dead end. */
    private Point randomEmptyCell() {
        List<Point> fair = new ArrayList<>();
        for (Point p : emptyCells()) {
            if (openSides(p) >= 2) {
                fair.add(p);
            }
        }
        List<Point> pool = fair.isEmpty() ? emptyCells() : fair;
        return pool.isEmpty() ? null : pool.get(random.nextInt(pool.size()));
    }

    /**
     * Squares where apples and rocks never appear, e.g. under the score so they can't hide
     * behind the text. The snake can still go there. Anything already in them is moved.
     */
    public void keepClear(Set<Point> squares) {
        keepClear.clear();
        keepClear.addAll(squares);
        List<Point> moved = new ArrayList<>(obstacles);
        moved.retainAll(keepClear);
        for (Point p : moved) {
            obstacles.remove(p);
            addObstacle();
        }
        if (food != null && keepClear.contains(food)) {
            food = null;
            newFood();
        }
        if (goldenApple != null && keepClear.contains(goldenApple)) {
            goldenApple = null;
            goldenApple = randomEmptyCell();
        }
    }

    private List<Point> emptyCells() {
        List<Point> empty = new ArrayList<>();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Point p = new Point(x, y);
                if (!body.contains(p) && !obstacles.contains(p) && !keepClear.contains(p)
                        && !p.equals(food) && !p.equals(goldenApple)) {
                    empty.add(p);
                }
            }
        }
        return empty;
    }

    // ------------------------------------------------------------------ queries

    /** Returns the events since the last call, oldest first, and clears them. */
    public List<Event> pollEvents() {
        List<Event> happened = List.copyOf(events);
        events.clear();
        return happened;
    }

    /** How long the controller should wait between steps. */
    public int tickIntervalMs() {
        return switch (mode) {
            case SPEED_RUSH -> Math.max(SPEED_RUSH_MIN_MS,
                    SPEED_RUSH_START_MS - SPEED_RUSH_MS_PER_APPLE * applesEaten);
            case TIME_ATTACK -> TIME_ATTACK_TICK_MS;
            default -> NORMAL_TICK_MS;
        };
    }

    /** Speed Rush pays more as the snake speeds up. */
    public int pointsPerApple() {
        return mode == Mode.SPEED_RUSH ? 1 + applesEaten / 5 : 1;
    }

    public boolean wrapsAround() {
        return mode == Mode.WRAP_AROUND || mode == Mode.TIME_ATTACK;
    }

    public boolean isOver() {
        return state == State.GAME_OVER || state == State.WON;
    }

    public Mode mode() { return mode; }
    public State state() { return state; }
    public int width() { return width; }
    public int height() { return height; }
    public Point head() { return body.peekFirst(); }
    public List<Point> body() { return Collections.unmodifiableList(new ArrayList<>(body)); }
    public int length() { return body.size(); }
    public Direction direction() { return direction; }
    public Point food() { return food; }
    /** True if the current apple is shown as a heart (it works exactly like an apple). */
    public boolean foodIsHeart() { return foodIsHeart; }
    public Point goldenApple() { return goldenApple; }
    public int goldenTicksLeft() { return goldenTicksLeft; }
    public Set<Point> obstacles() { return Collections.unmodifiableSet(obstacles); }
    public int score() { return score; }
    public int applesEaten() { return applesEaten; }
    public long timeLeftMs() { return timeLeftMs; }
    public String endReason() { return endReason; }

    // ------------------------------------------------------------------ test hooks

    void placeFood(Point p) { food = p; }
    void makeFoodHeart(boolean heart) { foodIsHeart = heart; }
    void placeGoldenApple(Point p, int ticks) { goldenApple = p; goldenTicksLeft = ticks; }
    void placeObstacle(Point p) { obstacles.add(p); }
    void clearObstacles() { obstacles.clear(); }

    // ================================================================== game modes

    /**
     * The different ways to play Snake.
     */
    public enum Mode {

        CLASSIC("Classic",
                "Eat apples to grow. Don't hit the walls or yourself."),

        WRAP_AROUND("Wrap-Around",
                "No walls! Leave one side of the board and come back on the other. "
                        + "Your own tail is the only thing that can stop you."),

        SPEED_RUSH("Speed Rush",
                "Every apple makes the snake faster. Apples are worth more the faster you go."),

        OBSTACLES("Obstacles",
                "Every apple you eat drops a new rock somewhere on the board. "
                        + "The board gets more crowded the better you do."),

        TIME_ATTACK("Time Attack",
                "60 seconds on the clock. Apples add 2 seconds. Golden apples are worth 5 points "
                        + "but disappear fast. Walls wrap around.");

        private final String displayName;
        private final String description;

        Mode(String displayName, String description) {
            this.displayName = displayName;
            this.description = description;
        }

        public String displayName() { return displayName; }
        public String description() { return description; }

        @Override
        public String toString() {
            return displayName;
        }
    }
}
