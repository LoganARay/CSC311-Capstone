package edu.farmingdale.csc311capstone.SpaceInvaders.extermination;

import edu.farmingdale.csc311capstone.SpaceInvaders.classic.Alien;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static edu.farmingdale.csc311capstone.SpaceInvaders.SpaceInvadersMechanics.PLAYFIELD_HEIGHT;
import static edu.farmingdale.csc311capstone.SpaceInvaders.SpaceInvadersMechanics.PLAYFIELD_WIDTH;
import static edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Extermination.*;

/** One enemy in a run, flying along its design's path. Path edits show up right away. */
public final class Enemy {
    private final EnemyDesign design;
    /** Where it is on the path; a formation member flies offset from here. */
    private double x;
    private double y;
    /** Its place in the formation, relative to the path (0, 0 in a line), before any turning. */
    private final double[] baseOffset;
    /** How far the formation is turned now, in radians (it only turns when the design faces its movement). */
    private double turn;
    /** The way it's flying, in radians (NaN until it has moved). */
    private double heading = Double.NaN;
    /** The way it last flew, so a formation can carry on off the screen after its path ends. */
    private double headingX = 0;
    private double headingY = 1;
    /** Index of the waypoint being flown to. Equal to the number of waypoints when looping back to the start. */
    private int target = 0;
    /** Seconds left of the fade-in for an enemy that appears on screen. */
    private double appearTimeLeft;
    private boolean pathFinished = false;
    /** Seconds until the next shot. Only counts down on screen, so the first comes the design's first-shot delay after it shows up. */
    private final double[] fireTimeLeft = new double[MAX_PHASES];
    /** How far a spiral has turned so far, in degrees. */
    private final double[] spinAngle = new double[MAX_PHASES];
    /** Seconds left holding still at a stop. */
    private double stopTimeLeft;
    /** Which shot phase it's in, and for how long it has been in it. */
    private int phaseIndex = 0;
    private double phaseTime = 0;
    /** For Aim.ONCE: the direction it locked onto this phase, or NaN before its first shot. */
    private final double[] lockedAim = new double[MAX_PHASES];

    /** Hits it can still take; it starts with its design's health. */
    private int healthLeft;
    /** Seconds left of the white flash after a hit. */
    private double hitFlashLeft = 0;

    // Boss only
    /** True once it has reached the end of its path and started its attacks. */
    private boolean fighting = false;
    /** Hits the current attack can still take. */
    private int attackHealthLeft;
    /** Seconds left of the break before the next attack. */
    private double breakLeft = 0;
    /** True when its last attack timed out and it's flying away. */
    private boolean leaving = false;
    /** Set when an attack ends, until the game has cleared the bullets. */
    private boolean attackEnded = false;
    /** Set when an attack is beaten, until the game has dropped its items. */
    private boolean attackBeaten = false;
    /** Beam bomb damage not yet taken (it's taken in whole hits). */
    double beamDamageOwed = 0;
    /** The spot it fights from (where its path ended), and where it's moving to now. */
    private double homeX;
    private double homeY;
    private double moveToX;
    private double moveToY;
    private double hopLeft = 0;
    /** move=PATH: the point it's flying to, and seconds left holding still at the one it reached. */
    private int routeTarget = 0;
    /** 1 going forward along the path, -1 coming back (back and forth). */
    private int routeDirection = 1;
    /** The path point it's holding still at (from 0), or -1 while it moves; and true once it has stopped for good at the end. */
    private int stoppedAt = -1;
    private boolean routeDone = false;
    /** Shots each pattern has fired at this stop (or this attack, for one that fires anywhere). */
    private final int[] shotsFired = new int[MAX_PHASES];
    private double routeStopLeft = 0;
    /** Picks a moving boss's spots; seeded so a level plays the same every time. */
    private final Random wander = new Random(7);

    public Enemy(EnemyDesign design, int index) {
        this.design = design;
        this.baseOffset = design.formationOffset(index);
        this.turn = design.startTurn();
        this.healthLeft = design.getHealth();
        this.x = design.getStartX();
        this.y = design.getStartY();
        this.appearTimeLeft = design.entersFromEdge() ? 0 : APPEAR_TIME;
        java.util.Arrays.fill(fireTimeLeft, design.getFirstShotDelay());
        java.util.Arrays.fill(lockedAim, Double.NaN);
        this.stopTimeLeft = design.getStopTime(0);
    }

    /** True while it holds still: at a stop, or at the end of its path. */
    public boolean isStopped() {
        return stopTimeLeft > 0 || pathFinished;
    }

    /**
     * Counts down to the next shot of each pattern of the attack it's on, and returns the phase
     * indexes of the ones due to fire now (only on screen, never while fading in).
     */
    List<Integer> layersReadyToFire(double deltaSeconds) {
        List<Integer> due = new ArrayList<>();
        boolean onScreen = getX() >= 0 && getX() <= PLAYFIELD_WIDTH && getY() >= 0 && getY() <= PLAYFIELD_HEIGHT;
        boolean allowedToFire = !design.isFireOnlyWhenStopped() || isStopped();
        if (isAppearing() || !onScreen) {
            return due;
        }
        if (design.isBoss()) {
            // A boss's attack time is kept in fly(); it only shoots during an attack
            allowedToFire = fighting && !leaving && breakLeft <= 0;
        } else {
            advancePhase(deltaSeconds);
        }
        if (!allowedToFire) {
            return due;
        }
        List<ShotPhase> phases = design.getPhases();
        int start = design.attackStart(phaseIndex);
        int end = Math.min(design.attackEnd(start), start + MAX_PHASES);
        for (int i = start; i < end; i++) {
            ShotPhase layer = phases.get(i);
            int slot = i - start;
            if (layer.getPattern() == Pattern.NONE || phaseTime < layer.getDelay() - 1e-9 || !inPlaceToFire(layer, slot)) {
                continue;
            }
            fireTimeLeft[slot] -= deltaSeconds;
            // The tiny margin stops rounding from adding a tick: every=0.05 fires every 3 ticks, not 4
            if (fireTimeLeft[slot] > 1e-9) {
                continue;
            }
            fireTimeLeft[slot] = layer.getFireInterval();
            shotsFired[slot]++;
            due.add(i);
        }
        return due;
    }

    /**
     * True if a boss's pattern may fire where the boss is now: at its path point (or while moving)
     * when it has one, and with shots left at this stop when it has a shot count.
     */
    private boolean inPlaceToFire(ShotPhase layer, int slot) {
        if (!design.isBoss()) {
            return true;
        }
        boolean onPath = followsPath(getPhase());
        if (onPath && !layer.getAtPoints().isEmpty()
                && !layer.getAtPoints().contains(stoppedAt >= 0 ? stoppedAt + 1 : -1)) {
            return false; // not at one of its points (or not moving, for one that fires while moving)
        }
        return layer.getVolleys() == 0 || shotsFired[slot] < layer.getVolleys();
    }

    /** Reached path point i: patterns that fire there start their shots fresh, straight away. */
    private void arriveAt(int point) {
        stoppedAt = point;
        List<ShotPhase> phases = design.getPhases();
        int start = design.attackStart(phaseIndex);
        for (int i = start; i < design.attackEnd(start) && i - start < MAX_PHASES; i++) {
            if (!phases.get(i).getAtPoints().isEmpty()) {
                shotsFired[i - start] = 0;
                fireTimeLeft[i - start] = 0;
            }
        }
    }

    /** Every pattern of a new attack starts fresh: a first shot straight away, no spin, no locked aim. */
    private void resetLayers() {
        java.util.Arrays.fill(fireTimeLeft, 0);
        java.util.Arrays.fill(spinAngle, 0);
        java.util.Arrays.fill(lockedAim, Double.NaN);
    }

    /** Phases run on from when it shows up on screen, and after the last one start again at phase 1. */
    private void advancePhase(double deltaSeconds) {
        ShotPhase phase = getPhase();
        phaseTime += deltaSeconds;
        if (phase.getDuration() > 0 && phaseTime >= phase.getDuration() - 1e-9) {
            phaseIndex = design.attackEnd(design.attackStart(phaseIndex)) % design.getPhases().size();
            phaseTime = 0;
            // A new phase starts with a shot (spirals keep turning on from where they were)
            java.util.Arrays.fill(fireTimeLeft, 0);
            java.util.Arrays.fill(lockedAim, Double.NaN);
        }
    }

    /**
     * A boss's turn: once its path is done it starts attack 1, keeps time on the attack (ending it
     * when time runs out), and moves the way the attack says. Called from fly().
     */
    private void bossTurn(double deltaSeconds) {
        if (leaving) {
            y -= BOSS_LEAVE_SPEED * deltaSeconds;
            return;
        }
        if (!fighting) {
            if (!pathFinished) {
                return;
            }
            fighting = true;
            homeX = x;
            homeY = y;
            startAttack(0);
            breakLeft = 1; // a moment to settle in before the first attack
        }
        ShotPhase attack = getPhase();
        if (breakLeft > 0) {
            breakLeft = Math.max(0, breakLeft - deltaSeconds);
            // Between attacks it goes back to its spot, or to the start of the next attack's path
            if (followsPath(attack)) {
                double[] first = attack.getMovePath().get(0);
                moveToward(first[0], first[1], design.getSpeed(), deltaSeconds);
            } else {
                moveToward(homeX, homeY, deltaSeconds);
            }
            return;
        }
        phaseTime += deltaSeconds;
        if (attack.getDuration() > 0 && phaseTime >= attack.getDuration() - 1e-9) {
            endAttack(true);
            return;
        }
        if (attack.getMove() == BossMove.WANDER) {
            hopLeft -= deltaSeconds;
            if (hopLeft <= 0) {
                hopLeft = attack.getHop();
                moveToX = clampX(homeX + (wander.nextDouble() * 2 - 1) * WANDER_RANGE_X);
                moveToY = Math.max(30, Math.min(PLAYFIELD_HEIGHT / 2.0, homeY + (wander.nextDouble() * 2 - 1) * WANDER_RANGE_Y));
            }
            moveToward(moveToX, moveToY, deltaSeconds);
        } else if (followsPath(attack)) {
            followPath(attack, deltaSeconds);
        } else {
            moveToward(homeX, homeY, deltaSeconds);
        }
    }

    private static boolean followsPath(ShotPhase attack) {
        return attack.getMove() == BossMove.PATH && !attack.getMovePath().isEmpty();
    }

    /** Flies the attack's own path point to point, holding still at each point's stop, looping if it should. */
    private void followPath(ShotPhase attack, double deltaSeconds) {
        List<double[]> path = attack.getMovePath();
        if (routeDone) {
            return; // at the end of a path that doesn't loop: stays put
        }
        if (routeStopLeft > 0) {
            routeStopLeft = Math.max(0, routeStopLeft - deltaSeconds);
            return;
        }
        if (stoppedAt >= 0) {
            // Leaving a point: patterns that fire while moving start fresh
            arriveAt(-1);
        }
        routeTarget = Math.min(routeTarget, path.size() - 1);
        double[] point = path.get(routeTarget);
        moveToward(point[0], point[1], attack.getMoveSpeed(), deltaSeconds);
        if (x == point[0] && y == point[1]) {
            boolean last = !attack.isMoveBounce() && routeTarget + 1 >= path.size() && !(attack.isMoveLoop() && path.size() > 1);
            if (point[2] > 0 || last) {
                arriveAt(routeTarget);
            }
            routeDone = last;
            if (attack.isMoveBounce() && path.size() > 1) {
                // Back and forth: turns round at either end
                if (routeTarget + routeDirection < 0 || routeTarget + routeDirection >= path.size()) {
                    routeDirection = -routeDirection;
                }
                routeStopLeft = point[2];
                routeTarget += routeDirection;
            } else if (routeTarget + 1 < path.size()) {
                routeStopLeft = point[2];
                routeTarget++;
            } else if (attack.isMoveLoop() && path.size() > 1) {
                routeStopLeft = point[2];
                routeTarget = 0;
            }
            // Otherwise it stays at the last point
        }
    }

    private static double clampX(double value) {
        return Math.max(40, Math.min(PLAYFIELD_WIDTH - 40, value));
    }

    /** Moves straight toward a spot at its speed, stopping on it. */
    private void moveToward(double toX, double toY, double deltaSeconds) {
        moveToward(toX, toY, design.getSpeed(), deltaSeconds);
    }

    private void moveToward(double toX, double toY, double speed, double deltaSeconds) {
        double dx = toX - x;
        double dy = toY - y;
        double distance = Math.hypot(dx, dy);
        double step = speed * deltaSeconds;
        if (distance <= step) {
            x = toX;
            y = toY;
        } else {
            x += dx / distance * step;
            y += dy / distance * step;
        }
    }

    /** Starts the given attack fresh: its health, its clock, and a first shot as soon as the break ends. */
    private void startAttack(int index) {
        phaseIndex = index;
        phaseTime = 0;
        attackHealthLeft = getPhase().getCardHealth();
        resetLayers();
        hopLeft = 0;
        routeTarget = 0;
        routeDirection = 1;
        routeStopLeft = 0;
        stoppedAt = -1;
        routeDone = false;
        java.util.Arrays.fill(shotsFired, 0);
        moveToX = homeX;
        moveToY = homeY;
        breakLeft = CARD_BREAK;
    }

    /**
     * Ends the current attack, beaten or timed out. The bullets on screen vanish and the next
     * attack starts after a break. True when that was the last one and it was beaten (the boss
     * is destroyed); if the last one timed out the boss flies away instead.
     */
    private boolean endAttack(boolean timedOut) {
        attackEnded = true;
        int next = design.attackEnd(design.attackStart(phaseIndex));
        if (next < design.getPhases().size()) {
            startAttack(next);
            return false;
        }
        if (timedOut) {
            leaving = true;
            pathFinished = true;
            return false;
        }
        return true;
    }

    /** True once after an attack has ended, so the game clears the bullets once. */
    boolean takeAttackEnded() {
        boolean ended = attackEnded;
        attackEnded = false;
        return ended;
    }

    /** True for a boss that's fighting (it has started its attacks). */
    public boolean isFighting() {
        return fighting;
    }

    /** Hits the boss's current attack can still take. */
    public int getAttackHealthLeft() {
        return attackHealthLeft;
    }

    /** Seconds left on the boss's current attack, or -1 when it has no time limit. */
    public double getAttackTimeLeft() {
        double limit = getPhase().getDuration();
        return limit > 0 ? Math.max(0, limit - phaseTime) : -1;
    }

    /** True during the short break between a boss's attacks. */
    public boolean isBetweenAttacks() {
        return breakLeft > 0;
    }

    public boolean isLeaving() {
        return leaving;
    }

    /** The shot phase it's in now (the first pattern of the attack, when it has layers). */
    public ShotPhase getPhase() {
        List<ShotPhase> phases = design.getPhases();
        if (phaseIndex >= phases.size()) {
            phaseIndex = 0; // a phase was removed in the editor
        }
        phaseIndex = design.attackStart(phaseIndex);
        return phases.get(phaseIndex);
    }

    public int getPhaseIndex() {
        return phaseIndex;
    }

    /** Takes a hit: loses that much health and flashes. True when that destroyed it. */
    boolean takeHit(int damage) {
        if (design.isBoss()) {
            // A boss only takes damage while an attack is on, and each attack has its own health
            if (!fighting || leaving || breakLeft > 0) {
                return false;
            }
            hitFlashLeft = HIT_FLASH_TIME;
            attackHealthLeft -= damage;
            if (attackHealthLeft <= 0) {
                attackBeaten = true;
                return endAttack(false);
            }
            return false;
        }
        healthLeft -= damage;
        hitFlashLeft = HIT_FLASH_TIME;
        return healthLeft <= 0;
    }

    /** True once after one of its attacks was beaten (not timed out), so its items drop once. */
    boolean takeAttackBeaten() {
        boolean beaten = attackBeaten;
        attackBeaten = false;
        return beaten;
    }

    public int getHealthLeft() {
        return healthLeft;
    }

    /** True for a moment after it's hit, so it can be drawn flashing. */
    public boolean isFlashing() {
        return hitFlashLeft > 0;
    }

    /** Seconds it has been in its current phase. */
    public double getPhaseTime() {
        return phaseTime;
    }

    /** Keeps the first direction it's given this phase and returns it (for Aim.ONCE). */
    double lockAim(int layer, double angle) {
        int slot = slot(layer);
        if (Double.isNaN(lockedAim[slot])) {
            lockedAim[slot] = angle;
        }
        return lockedAim[slot];
    }

    double getSpinAngle(int layer) {
        return spinAngle[slot(layer)];
    }

    void addSpin(int layer, double degrees) {
        int slot = slot(layer);
        spinAngle[slot] = (spinAngle[slot] + degrees) % 360;
    }

    /** Where a pattern's own aim, spin and timer are kept: its place within the attack. */
    private int slot(int layer) {
        return Math.max(0, Math.min(MAX_PHASES - 1, layer - design.attackStart(layer)));
    }

    /** Moves along the path by speed * deltaSeconds, passing through as many waypoints as that covers. */
    private void flyPath(double deltaSeconds) {
        hitFlashLeft = Math.max(0, hitFlashLeft - deltaSeconds);
        if (appearTimeLeft > 0) {
            appearTimeLeft = Math.max(0, appearTimeLeft - deltaSeconds);
            return; // holds still while it fades in
        }
        if (fighting || leaving) {
            bossTurn(deltaSeconds);
            return;
        }
        if (stopTimeLeft > 0) {
            stopTimeLeft = Math.max(0, stopTimeLeft - deltaSeconds);
            return; // holding still at a stop (it still shoots)
        }
        List<double[]> path = design.getWaypoints();
        double distanceLeft = design.getSpeed() * deltaSeconds;
        pathFinished = false;
        // Bounded so a path with every point in the same spot can't spin forever
        for (int step = 0; step <= path.size() + 1 && distanceLeft > 0; step++) {
            double[] point;
            if (target < path.size()) {
                point = path.get(target);
            } else if (design.isLoop() && !design.isBoss() && !path.isEmpty()) {
                point = new double[]{design.getStartX(), design.getStartY()};
            } else {
                pathFinished = true; // end of the path: stay put
                // A formation whose path ends off-screen keeps going until every member is off too
                boolean endsOffScreen = x < 0 || x > PLAYFIELD_WIDTH || y < 0 || y > PLAYFIELD_HEIGHT;
                if (design.isBoss() && endsOffScreen) {
                    // A boss fights on screen: one whose path ends off the edge comes in to the nearest spot
                    x = clampX(x);
                    y = Math.max(40, Math.min(PLAYFIELD_HEIGHT / 2.0, y));
                } else if (endsOffScreen && design.getFormation() != Formation.LINE) {
                    x += headingX * distanceLeft;
                    y += headingY * distanceLeft;
                }
                return;
            }
            double dx = point[0] - x;
            double dy = point[1] - y;
            double distance = Math.hypot(dx, dy);
            if (distance > 0) {
                headingX = dx / distance;
                headingY = dy / distance;
                turnToward(Math.atan2(headingY, headingX) - design.formationFront(), deltaSeconds);
            }
            if (distance <= distanceLeft) {
                x = point[0];
                y = point[1];
                distanceLeft -= distance;
                // Point numbers: 0 is the start, 1 the first waypoint. The next target is the waypoint
                // after the one reached, which has the same number as the reached point.
                int reached = target < path.size() ? target + 1 : 0;
                target = reached;
                stopTimeLeft = design.getStopTime(reached);
                if (stopTimeLeft > 0) {
                    return;
                }
            } else {
                x += dx / distance * distanceLeft;
                y += dy / distance * distanceLeft;
                distanceLeft = 0;
            }
        }
    }

    /** Flies along its path (see {@link #flyPath}); a boss starts its attacks once the path is done. */
    void fly(double deltaSeconds) {
        double oldX = getX();
        double oldY = getY();
        flyPath(deltaSeconds);
        // The way it's flying, for pointing its picture along the path; it turns smoothly, not in jumps
        double dx = getX() - oldX;
        double dy = getY() - oldY;
        if (Math.hypot(dx, dy) > 0.01) {
            double target = Math.atan2(dy, dx);
            if (Double.isNaN(heading)) {
                heading = target;
            } else {
                double difference = Math.IEEEremainder(target - heading, 2 * Math.PI);
                double most = Math.toRadians(ENEMY_TURN_SPEED) * deltaSeconds;
                heading += Math.max(-most, Math.min(most, difference));
            }
        }
        if (design.isBoss() && pathFinished && !fighting && !leaving && appearTimeLeft <= 0) {
            bossTurn(0);
        }
    }

    /** Turns a facing formation a little toward the given angle, so it swings round smoothly. */
    private void turnToward(double target, double deltaSeconds) {
        if (!design.isFacesMovement()) {
            turn = 0;
            return;
        }
        double difference = Math.IEEEremainder(target - turn, 2 * Math.PI);
        double most = Math.toRadians(FORMATION_TURN_SPEED) * deltaSeconds;
        turn += Math.max(-most, Math.min(most, difference));
    }

    private double[] offset() {
        double cos = Math.cos(turn);
        double sin = Math.sin(turn);
        return new double[]{baseOffset[0] * cos - baseOffset[1] * sin, baseOffset[0] * sin + baseOffset[1] * cos};
    }

    /** True once the enemy has flown its whole path and ended up off-screen, so it can be removed. */
    boolean hasLeftScreen() {
        if (design.isBoss()) {
            return leaving && getY() < -Alien.HEIGHT * BOSS_SCALE;
        }
        return pathFinished && (getX() < -Alien.WIDTH / 2 || getX() > PLAYFIELD_WIDTH + Alien.WIDTH / 2
                || getY() < -Alien.HEIGHT / 2 || getY() > PLAYFIELD_HEIGHT + Alien.HEIGHT / 2);
    }

    public boolean isAppearing() {
        return appearTimeLeft > 0;
    }

    /** 0 when an appearing enemy has just spawned, 1 once it has fully faded in. */
    public double getAppearProgress() {
        return 1 - appearTimeLeft / APPEAR_TIME;
    }

    public EnemyDesign getDesign() {
        return design;
    }

    public Alien.Type getType() {
        return design.getType();
    }

    public double getX() {
        return x + offset()[0];
    }

    /** Degrees to turn its picture so it points along its path (0 when upright or not moving yet). */
    public double getPictureAngle() {
        if (Double.isNaN(heading) || design.isBoss() || design.getPointing() == Pointing.UPRIGHT) {
            return 0;
        }
        // The picture's head is at its top (pointing up, -90 degrees)
        double angle = Math.toDegrees(heading) + 90;
        return design.getPointing() == Pointing.HEAD_FIRST ? angle : angle + 180;
    }

    public double getY() {
        return y + offset()[1];
    }
}
