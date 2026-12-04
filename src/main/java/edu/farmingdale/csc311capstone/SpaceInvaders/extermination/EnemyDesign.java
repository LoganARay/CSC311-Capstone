package edu.farmingdale.csc311capstone.SpaceInvaders.extermination;

import edu.farmingdale.csc311capstone.SpaceInvaders.classic.Alien;

import java.util.ArrayList;
import java.util.List;

import static edu.farmingdale.csc311capstone.SpaceInvaders.SpaceInvadersMechanics.PLAYFIELD_HEIGHT;
import static edu.farmingdale.csc311capstone.SpaceInvaders.SpaceInvadersMechanics.PLAYFIELD_WIDTH;
import static edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Extermination.*;
import static edu.farmingdale.csc311capstone.SpaceInvaders.extermination.GameSettings.*;

/**
 * How one group of enemies is designed: the alien type, where they start, their flight path,
 * which wave it's in, when the first one spawns (seconds after the wave starts) and how many
 * follow it. The path is a list of waypoints flown in
 * order at the design's speed. Without a loop an enemy stops at the last waypoint (or leaves, if
 * that's off-screen); with a loop it flies back to the start and goes around again. Each enemy
 * in the group fires the design's bullet pattern every fire interval while it's on screen.
 */
public final class EnemyDesign {
    private final Alien.Type type;
    private double startX;
    private double startY;
    private final List<double[]> waypoints = new ArrayList<>();
    /** How many waypoints each stroke added (a click is a stroke of one), so undo can take back a whole drag. */
    private final List<Integer> strokes = new ArrayList<>();
    private double speed = ENEMY_SPEED;
    private boolean loop = false;
    private int count = 1;
    /** Extra times the whole group is sent again, and the seconds between batches. */
    private int repeats = 0;
    private double repeatGap = 3;
    /** Shots each enemy of the group takes to destroy. */
    private int health = 1;
    private Formation formation = Formation.LINE;
    private double spacing = FOLLOW_SPACING;
    /** True if the formation turns to face the way it flies. */
    private boolean facesMovement = false;
    /** How each enemy's picture points as it flies along its path. */
    private Pointing pointing = Pointing.UPRIGHT;
    /** True for a boss: one big enemy whose phases are attacks with their own health (see STAGES). */
    private boolean boss = false;
    /** Which wave the group belongs to (0 is the first). */
    private int wave = 0;
    private double spawnTime = 0;

    /** The group this one waits for: it spawns once that group is cleared. Null = counts from the wave's start. */
    private EnemyDesign follows;
    /** A group it keeps sending batches until it's gone (null: it sends its repeats and stops). */
    private EnemyDesign until;
    /** True when each repeat waits until the batch before is gone (shot down or flown off), then the gap. */
    private boolean repeatAfterGone = false;
    /** True to count from when the group it follows first spawns, instead of from when it's cleared. */
    private boolean followsSpawn = false;
    /** The shot phases, run one after another (there is always at least one). */
    private final List<ShotPhase> phases = new ArrayList<>();
    private double firstShotDelay;  // seconds from coming on screen to the first shot
    private boolean fireOnlyWhenStopped = false;
    /** Seconds to hold still at the start before moving (waypoints keep their own in waypoint[2]). */
    private double startStopTime = 0;

    public EnemyDesign(Alien.Type type, double startX, double startY) {
        this.type = type;
        this.startX = startX;
        this.startY = startY;
        ShotPhase first = addPhase();
        firstShotDelay = first.getFireInterval() / 2;
    }

    /** Adds a phase at the end, starting with the alien type's own shot. */
    public ShotPhase addPhase() {
        ShotPhase phase = new ShotPhase();
        // Each alien type comes with its own shot, which can then be changed
        switch (type) {
            case SQUID -> phase.setValues(Pattern.AIMED, 3, 0, 220, 1.2);
            case CRAB -> phase.setValues(Pattern.FAN, 5, 60, 160, 1.5);
            case OCTOPUS -> phase.setValues(Pattern.RING, 12, 0, 120, 2.0);
        }
        phases.add(phase);
        return phase;
    }

    /** Removes a phase; the last one left can't be removed. */
    public void removePhase(ShotPhase phase) {
        int index = phases.indexOf(phase);
        if (phases.size() > 1 && index >= 0) {
            // Removing an attack's first pattern: the layer after it leads the attack now
            if (!phase.isTogether() && index + 1 < phases.size()) {
                ShotPhase next = phases.get(index + 1);
                if (next.isTogether()) {
                    next.setTogether(false);
                    next.setDuration(phase.getDuration());
                    next.setCardName(phase.getCardName());
                    next.setCardHealth(phase.getCardHealth());
                    next.setMove(phase.getMove());
                    next.setHop(phase.getHop());
                    next.getMovePath().clear();
                    next.getMovePath().addAll(phase.getMovePath());
                    next.setMoveSpeed(phase.getMoveSpeed());
                    next.setMoveLoop(phase.isMoveLoop());
                    next.setMoveBounce(phase.isMoveBounce());
                }
            }
            phases.remove(index);
        }
    }

    /** Adds a pattern right after the given one that fires together with it (a layer of the same attack). */
    public ShotPhase addLayer(int after) {
        ShotPhase layer = addPhase();
        phases.remove(phases.size() - 1);
        phases.add(Math.max(0, Math.min(after + 1, phases.size())), layer);
        layer.setTogether(true);
        return layer;
    }

    /** True if the phase at this index fires along with the one before it (the first never does). */
    public boolean isLayer(int index) {
        return index > 0 && index < phases.size() && phases.get(index).isTogether();
    }

    /** The index of the first pattern of the attack the given phase belongs to. */
    public int attackStart(int index) {
        index = Math.max(0, Math.min(index, phases.size() - 1));
        while (isLayer(index)) {
            index--;
        }
        return index;
    }

    /** The index just past the last pattern of the attack starting at the given index. */
    public int attackEnd(int start) {
        int end = start + 1;
        while (isLayer(end)) {
            end++;
        }
        return end;
    }

    /** How many attacks it has (its patterns, counting layers of one attack as one). */
    public int attackCount() {
        return attackNumber(phases.size() - 1);
    }

    /** Which attack (counting from 1) the phase at this index belongs to. */
    public int attackNumber(int index) {
        int number = 0;
        for (int i = 0; i <= Math.min(index, phases.size() - 1); i++) {
            if (!isLayer(i)) {
                number++;
            }
        }
        return number;
    }

    public List<ShotPhase> getPhases() {
        return phases;
    }

    /** Moves the whole group, its start and every path point, by dx, dy pixels. */
    public void moveBy(double dx, double dy) {
        startX += dx;
        startY += dy;
        for (double[] point : waypoints) {
            point[0] += dx;
            point[1] += dy;
        }
        for (ShotPhase phase : phases) {
            for (double[] point : phase.getMovePath()) {
                point[0] += dx;
                point[1] += dy;
            }
        }
    }

    public boolean isFollowsSpawn() {
        return followsSpawn;
    }

    public void setFollowsSpawn(boolean fromSpawn) {
        followsSpawn = fromSpawn;
    }

    public EnemyDesign getFollows() {
        return follows;
    }

    public boolean isRepeatAfterGone() {
        return repeatAfterGone;
    }

    public void setRepeatAfterGone(boolean afterGone) {
        repeatAfterGone = afterGone;
    }

    public EnemyDesign getUntil() {
        return until;
    }

    /** Makes it keep sending batches until the other group is gone (null: its repeats, then stops). */
    public void setUntil(EnemyDesign other) {
        if (other == null || canKeepComingUntil(other)) {
            until = other;
        }
    }

    /**
     * True if this group can keep coming until the other one is gone: another group of the same
     * wave that doesn't (through other groups) wait for or keep coming until this one, since then
     * neither would ever be gone.
     */
    public boolean canKeepComingUntil(EnemyDesign other) {
        if (other == null || other == this || other.getWave() != wave) {
            return false;
        }
        List<EnemyDesign> todo = new ArrayList<>(List.of(other));
        java.util.Set<EnemyDesign> seen = new java.util.HashSet<>();
        while (!todo.isEmpty()) {
            EnemyDesign d = todo.remove(todo.size() - 1);
            if (d == this) {
                return false;
            }
            if (seen.add(d)) {
                if (d.follows != null) todo.add(d.follows);
                if (d.until != null) todo.add(d.until);
            }
        }
        return true;
    }

    /** Makes this group wait for another one (null to stop waiting). See {@link #canFollow}. */
    public void setFollows(EnemyDesign leader) {
        if (leader == null || canFollow(leader)) {
            follows = leader;
        }
    }

    /**
     * True if this group can wait for the given one: another group of the same wave that doesn't
     * (through other groups) wait for this one, since then neither would ever spawn.
     */
    public boolean canFollow(EnemyDesign leader) {
        if (leader == null || leader == this || leader.getWave() != wave) {
            return false;
        }
        for (EnemyDesign d = leader; d != null; d = d.follows) {
            if (d == this) {
                return false;
            }
        }
        return true;
    }

    /**
     * When the given enemy of the group spawns (0 is the first). In a LINE the rest follow spacing
     * pixels apart, so the gap stays the same at any speed; any other formation spawns together.
     */
    public double spawnTimeOf(int index) {
        // Enemies 0 to count-1 are the first batch; each repeat comes repeatGap seconds after the one before
        int batch = index / count;
        int inBatch = index % count;
        double batchStart = spawnTime + batch * repeatGap;
        if (formation != Formation.LINE) {
            return batchStart; // a formation comes in all at once
        }
        return batchStart + inBatch * spacing / speed;
    }

    /** Begins a new stroke: a click, or a drag that adds waypoints as the mouse moves. */
    public void startStroke() {
        strokes.add(0);
    }

    /**
     * Adds a waypoint to the current stroke. Like a start, one near an edge moves just off it, so
     * enemies can fly out.
     */
    public void addWaypoint(double x, double y) {
        if (strokes.isEmpty()) {
            startStroke();
        }
        waypoints.add(new double[]{snapX(x), snapY(y), 0});
        strokes.set(strokes.size() - 1, strokes.get(strokes.size() - 1) + 1);
    }

    /** Takes back the last stroke: the last clicked point, or every point of the last drag. */
    public void removeLastStroke() {
        if (strokes.isEmpty()) {
            return;
        }
        int points = strokes.remove(strokes.size() - 1);
        for (int i = 0; i < points && !waypoints.isEmpty(); i++) {
            waypoints.remove(waypoints.size() - 1);
        }
    }

    /** The last waypoint, or the start when there are none. */
    public double[] getPathEnd() {
        return waypoints.isEmpty() ? new double[]{startX, startY} : waypoints.get(waypoints.size() - 1);
    }

    /**
     * How long the enemy holds still at a point of its path. Point 0 is the start, point 1 the
     * first waypoint, and so on.
     */
    public double getStopTime(int point) {
        if (point == 0) {
            return startStopTime;
        }
        return point <= waypoints.size() ? waypoints.get(point - 1)[2] : 0;
    }

    /** Makes a point a stop (0 seconds = no stop), kept between 0 and MAX_STOP_TIME. */
    public void setStopTime(int point, double seconds) {
        double time = Math.max(0, Math.min(MAX_STOP_TIME, seconds));
        if (point == 0) {
            startStopTime = time;
        } else if (point <= waypoints.size()) {
            waypoints.get(point - 1)[2] = time;
        }
    }

    /** The point (1 = first waypoint) within the given distance of x, y, or -1 if there's none. */
    public int findWaypointNear(double x, double y, double radius) {
        int nearest = -1;
        double best = radius;
        for (int i = 0; i < waypoints.size(); i++) {
            double distance = Math.hypot(waypoints.get(i)[0] - x, waypoints.get(i)[1] - y);
            if (distance <= best) {
                best = distance;
                nearest = i + 1;
            }
        }
        return nearest;
    }

    public boolean isFireOnlyWhenStopped() {
        return fireOnlyWhenStopped;
    }

    public void setFireOnlyWhenStopped(boolean onlyWhenStopped) {
        fireOnlyWhenStopped = onlyWhenStopped;
    }

    /** Removes every waypoint, so the enemy stays where it spawns. */
    public void clearPath() {
        waypoints.clear();
        strokes.clear();
    }

    /** Sets the speed, kept between MIN_ENEMY_SPEED and MAX_ENEMY_SPEED. */
    public void setSpeed(double speed) {
        this.speed = Math.max(MIN_ENEMY_SPEED, Math.min(MAX_ENEMY_SPEED, speed));
    }

    public void changeSpeed(double amount) {
        setSpeed(speed + amount);
    }

    /** Sets how many enemies fly this path, kept between 1 and MAX_COUNT. */
    public void setCount(int count) {
        this.count = boss ? 1 : Math.max(1, Math.min(MAX_COUNT, count));
    }

    public boolean isBoss() {
        return boss;
    }

    /** Makes it a boss or not. A boss is always one enemy, sent once, so its count and repeats go back to that. */
    public void setBoss(boolean isBoss) {
        boss = isBoss;
        if (boss) {
            count = 1;
            repeats = 0;
            formation = Formation.LINE;
        }
    }

    /** How many times bigger it's drawn and hit than a normal alien. */
    public double getScale() {
        return boss ? BOSS_SCALE : 1;
    }

    public void changeCount(int amount) {
        setCount(count + amount);
    }

    /** Sets the spawn time in seconds, kept between 0 and MAX_SPAWN_TIME. */
    public void setSpawnTime(double seconds) {
        spawnTime = Math.max(0, Math.min(MAX_SPAWN_TIME, seconds));
    }

    public void changeSpawnTime(double seconds) {
        setSpawnTime(spawnTime + seconds);
    }

    public void setLoop(boolean loop) {
        this.loop = loop;
    }

    public int getWave() {
        return wave;
    }

    public void setWave(int wave) {
        this.wave = wave;
    }

    /** Sets how long after coming on screen it fires the first time (0 = straight away), kept between 0 and MAX_FIRST_SHOT_TIME. */
    public void setFirstShotDelay(double seconds) {
        firstShotDelay = Math.max(0, Math.min(MAX_FIRST_SHOT_TIME, seconds));
    }

    public double getFirstShotDelay() {
        return firstShotDelay;
    }


    public void toggleLoop() {
        loop = !loop;
    }

    /** True when the enemy starts off-screen and flies in, false when it appears on screen. */
    public boolean entersFromEdge() {
        return startX < 0 || startX > PLAYFIELD_WIDTH || startY < 0 || startY > PLAYFIELD_HEIGHT;
    }

    /** Where the start is shown in the editor: the start itself, or the nearest point on the screen edge. */
    public double getMarkerX() {
        return Math.max(0, Math.min(PLAYFIELD_WIDTH, startX));
    }

    public double getMarkerY() {
        return Math.max(0, Math.min(PLAYFIELD_HEIGHT, startY));
    }

    public Alien.Type getType() {
        return type;
    }

    public double getStartX() {
        return startX;
    }

    public double getStartY() {
        return startY;
    }

    /** Each waypoint is {x, y}. */
    public List<double[]> getWaypoints() {
        return waypoints;
    }

    public double getSpeed() {
        return speed;
    }

    public boolean isLoop() {
        return loop;
    }

    public int getCount() {
        return count;
    }

    public int getRepeats() {
        return repeats;
    }

    public void setRepeats(int times) {
        repeats = boss ? 0 : Math.max(0, Math.min(MAX_REPEATS, times));
    }

    public double getRepeatGap() {
        return repeatGap;
    }

    public void setRepeatGap(double seconds) {
        repeatGap = Math.max(MIN_REPEAT_GAP, Math.min(MAX_REPEAT_GAP, seconds));
    }

    /** Every enemy the group sends in a run: its count for each batch, the first plus the repeats. */
    public int getTotalCount() {
        return count * (repeats + 1);
    }

    public Formation getFormation() {
        return formation;
    }

    public void setFormation(Formation formation) {
        this.formation = boss ? Formation.LINE : formation;
    }

    /** Switches to the next formation in the list, wrapping around. */
    public void nextFormation() {
        Formation[] all = Formation.values();
        formation = all[(formation.ordinal() + 1) % all.length];
    }

    public Pointing getPointing() {
        return pointing;
    }

    public void setPointing(Pointing pointing) {
        this.pointing = pointing;
    }

    public boolean isFacesMovement() {
        return facesMovement;
    }

    public void setFacesMovement(boolean faces) {
        facesMovement = faces;
    }

    /**
     * The way the shape faces when it isn't turned, in radians: up for the shapes that point up
     * (Arrow up, Triangle), down for the rest (a V's tip leads downward, a row is a wall moving down).
     */
    public double formationFront() {
        return formation == Formation.ARROW_UP || formation == Formation.TRIANGLE ? -Math.PI / 2 : Math.PI / 2;
    }

    /** How far a facing formation is turned as it starts: toward its first path point. 0 if it doesn't turn. */
    public double startTurn() {
        if (!facesMovement || waypoints.isEmpty()) {
            return 0;
        }
        double[] first = waypoints.get(0);
        if (first[0] == startX && first[1] == startY) {
            return 0;
        }
        return Math.atan2(first[1] - startY, first[0] - startX) - formationFront();
    }

    /** formationOffset(index) turned by the given angle in radians. */
    public double[] turnedOffset(int index, double angle) {
        double[] offset = formationOffset(index);
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new double[]{offset[0] * cos - offset[1] * sin, offset[0] * sin + offset[1] * cos};
    }

    public double getSpacing() {
        return spacing;
    }

    public void setSpacing(double px) {
        spacing = Math.max(MIN_SPACING, Math.min(MAX_SPACING, px));
    }

    /**
     * Where enemy number index (0 is the first) flies relative to the path, {x, y} in px, so the
     * group keeps its shape. All zero in a LINE, where they take turns on the path instead.
     */
    public double[] formationOffset(int index) {
        int n = count;
        switch (formation) {
            case ROW -> {
                return new double[]{(index - (n - 1) / 2.0) * spacing, 0};
            }
            case COLUMN -> {
                return new double[]{0, (index - (n - 1) / 2.0) * spacing};
            }
            case V -> {
                int back = (index + 1) / 2;
                int side = index % 2 == 1 ? -1 : 1;
                return new double[]{side * back * spacing, -back * spacing * 0.75};
            }
            case GRID -> {
                int columns = (int) Math.ceil(Math.sqrt(n));
                int rows = (int) Math.ceil(n / (double) columns);
                return new double[]{(index % columns - (columns - 1) / 2.0) * spacing,
                        (index / columns - (rows - 1) / 2.0) * spacing};
            }
            case CIRCLE -> {
                double radius = Math.max(spacing, spacing * n / (2 * Math.PI));
                double angle = 2 * Math.PI * index / n - Math.PI / 2;
                return new double[]{Math.cos(angle) * radius, Math.sin(angle) * radius};
            }
            case X -> {
                return crossOffset(index, n, true);
            }
            case PLUS -> {
                return crossOffset(index, n, false);
            }
            case LINE -> {
                return new double[]{0, 0};
            }
            default -> {
                return spreadAlongShape(index, n);
            }
        }
    }

    /**
     * For X and PLUS: half the enemies on one line through the middle and half on the other, the
     * second line leaving the middle free so no two enemies sit on the same spot.
     */
    private double[] crossOffset(int index, int n, boolean diagonal) {
        int first = (n + 1) / 2;
        double along;
        boolean onFirst = index < first;
        if (onFirst) {
            along = (index - (first - 1) / 2.0) * spacing;
        } else {
            int k = index - first;               // 0, 1, 2, ... on the second line
            int step = k / 2 + 1;                // 1, 1, 2, 2, ...
            along = (k % 2 == 0 ? -1 : 1) * step * spacing;
        }
        if (diagonal) {
            double d = along / Math.sqrt(2);
            return onFirst ? new double[]{d, d} : new double[]{d, -d};
        }
        return onFirst ? new double[]{along, 0} : new double[]{0, along};
    }

    /**
     * Places enemy number index of n evenly along the outline of the formation's shape, scaled so
     * neighbours are about spacing apart, and centred on the path.
     */
    private double[] spreadAlongShape(int index, int n) {
        boolean closed = formation == Formation.TRIANGLE || formation == Formation.SQUARE
                || formation == Formation.DIAMOND || formation == Formation.STAR || formation == Formation.HEART;
        List<double[]> outline = shapeOutline(formation);
        if (closed) {
            outline.add(outline.get(0));
        }
        // Lengths along the outline, to share it out evenly
        double total = 0;
        double[] lengths = new double[outline.size()];
        for (int i = 1; i < outline.size(); i++) {
            total += Math.hypot(outline.get(i)[0] - outline.get(i - 1)[0], outline.get(i)[1] - outline.get(i - 1)[1]);
            lengths[i] = total;
        }
        int gaps = closed ? n : Math.max(1, n - 1);
        double scale = spacing * gaps / total;
        double wanted = n == 1 && !closed ? total / 2 : total * index / gaps;
        double x = outline.get(0)[0];
        double y = outline.get(0)[1];
        for (int i = 1; i < outline.size(); i++) {
            if (wanted <= lengths[i] || i == outline.size() - 1) {
                double segment = lengths[i] - lengths[i - 1];
                double t = segment == 0 ? 0 : Math.min(1, (wanted - lengths[i - 1]) / segment);
                x = outline.get(i - 1)[0] + (outline.get(i)[0] - outline.get(i - 1)[0]) * t;
                y = outline.get(i - 1)[1] + (outline.get(i)[1] - outline.get(i - 1)[1]) * t;
                break;
            }
        }
        // Centre the shape's box on the path
        double minX = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (double[] point : outline) {
            minX = Math.min(minX, point[0]);
            maxX = Math.max(maxX, point[0]);
            minY = Math.min(minY, point[1]);
            maxY = Math.max(maxY, point[1]);
        }
        return new double[]{(x - (minX + maxX) / 2) * scale, (y - (minY + maxY) / 2) * scale};
    }

    /** The outline of a shape, as points in any size (it's scaled to fit the spacing). y grows downward. */
    private static List<double[]> shapeOutline(Formation shape) {
        List<double[]> points = new ArrayList<>();
        switch (shape) {
            case TRIANGLE -> {
                points.add(new double[]{0, -1});
                points.add(new double[]{0.866, 0.5});
                points.add(new double[]{-0.866, 0.5});
            }
            case SQUARE -> {
                points.add(new double[]{-1, -1});
                points.add(new double[]{1, -1});
                points.add(new double[]{1, 1});
                points.add(new double[]{-1, 1});
            }
            case DIAMOND -> {
                points.add(new double[]{0, -1});
                points.add(new double[]{1, 0});
                points.add(new double[]{0, 1});
                points.add(new double[]{-1, 0});
            }
            case STAR -> {
                for (int i = 0; i < 10; i++) {
                    double r = i % 2 == 0 ? 1 : 0.4;
                    double a = -Math.PI / 2 + Math.PI * i / 5;
                    points.add(new double[]{Math.cos(a) * r, Math.sin(a) * r});
                }
            }
            case HEART -> {
                for (int i = 0; i < 72; i++) {
                    double t = 2 * Math.PI * i / 72;
                    double x = 16 * Math.pow(Math.sin(t), 3);
                    double y = -(13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t));
                    points.add(new double[]{x, y});
                }
            }
            case ARROW_UP -> {
                points.add(new double[]{-1, 0.75});
                points.add(new double[]{0, 0});
                points.add(new double[]{1, 0.75});
            }
            case DIAGONAL_DOWN -> {
                points.add(new double[]{-1, -1});
                points.add(new double[]{1, 1});
            }
            case DIAGONAL_UP -> {
                points.add(new double[]{-1, 1});
                points.add(new double[]{1, -1});
            }
            case ARC, ARCH -> {
                // Half a circle: below the middle for an arc, above it for an arch
                double flip = shape == Formation.ARC ? 1 : -1;
                for (int i = 0; i <= 48; i++) {
                    double a = Math.PI - Math.PI * i / 48;
                    points.add(new double[]{Math.cos(a), flip * Math.sin(a)});
                }
            }
            case WAVE -> {
                for (int i = 0; i <= 96; i++) {
                    double x = -3 + 6.0 * i / 96;
                    points.add(new double[]{x, 0.7 * Math.sin(x * Math.PI / 1.5)});
                }
            }
            case S_CURVE -> {
                for (int i = 0; i <= 96; i++) {
                    double y = -3 + 6.0 * i / 96;
                    points.add(new double[]{0.7 * Math.sin(y * Math.PI / 1.5), y});
                }
            }
            case SPIRAL -> {
                // One and a half turns outward, so the loops stay well apart
                for (int i = 0; i <= 160; i++) {
                    double a = 3 * Math.PI * i / 160;
                    double r = 0.2 + a / (3 * Math.PI) * 0.8;
                    points.add(new double[]{Math.cos(a - Math.PI / 2) * r, Math.sin(a - Math.PI / 2) * r});
                }
            }
            default -> points.add(new double[]{0, 0});
        }
        return points;
    }

    public int getHealth() {
        return health;
    }

    /** Sets how many shots each enemy takes, 1 to MAX_HEALTH. */
    public void setHealth(int shots) {
        health = Math.max(1, Math.min(MAX_HEALTH, shots));
    }

    public double getSpawnTime() {
        return spawnTime;
    }
}
