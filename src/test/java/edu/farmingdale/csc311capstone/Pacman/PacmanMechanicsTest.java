package edu.farmingdale.csc311capstone.Pacman;

import static edu.farmingdale.csc311capstone.Pacman.PacmanMechanics.*;
import static edu.farmingdale.csc311capstone.Pacman.PacmanMode.*;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.lang.reflect.*;

class PacmanMechanicsTest {
    private Object get(Object o, String n) {
        try {
            Field f = o.getClass().getDeclaredField(n);
            f.setAccessible(true);
            return f.get(o);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private void set(Object o, String n, Object v) {
        try {
            Field f = o.getClass().getDeclaredField(n);
            f.setAccessible(true);
            f.set(o, v);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private void call(Object o, String n, Class<?>[] types, Object... v) {
        try {
            Method m = o.getClass().getDeclaredMethod(n, types);
            m.setAccessible(true);
            m.invoke(o, v);
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private void place(Object actor, int r, int c) {
        call(actor, "reset", new Class[] {Cell.class}, new Cell(r, c));
    }

    private Object ghost(PacmanMechanics m, int i) {
        return ((Object[]) get(m, "ghosts"))[i];
    }

    private void player(PacmanMechanics m, int r, int c) {
        place(get(m, "player"), r, c);
    }

    private void ghostAt(PacmanMechanics m, int i, int r, int c, GhostState state) {
        Object g = ghost(m, i);
        place(get(g, "actor"), r, c);
        set(g, "state", state);
        set(g, "release", 0.0);
    }

    private PacmanMechanics playing(PacmanMode mode) {
        var m = new PacmanMechanics(mode, 311);
        m.update(READY_SECONDS);
        freeze(m);
        return m;
    }

    private PacmanMechanics playing() {
        return playing(CLASSIC);
    }

    private void freeze(PacmanMechanics m) {
        for (int i = 0; i < 4; i++) set(ghost(m, i), "release", 10000.0);
    }

    private void collect(PacmanMechanics m) {
        call(m, "collectAtPlayer", new Class[0]);
    }

    @Test
    void mazeInitializesValidRectangularGrid() {
        var m = new PacmanMechanics();
        assertEquals(13, m.getRows());
        assertEquals(17, m.getColumns());
        assertTrue(m.getRemainingPellets() > 100);
        assertEquals(3, m.getLives());
    }

    @Test
    void playerSpawnIsEmptyAndWalkable() {
        var m = new PacmanMechanics();
        assertFalse(m.isWall(m.getStartRow(), m.getStartCol()));
        assertEquals(EMPTY, m.getTile(m.getPlayerRow(), m.getPlayerCol()));
    }

    @Test
    void fourGhostSpawnsAreWalkable() {
        var m = new PacmanMechanics();
        assertEquals(4, m.getGhostCount());
        for (int i = 0; i < 4; i++) assertFalse(m.isWall(m.getGhostRow(i), m.getGhostCol(i)));
    }

    @Test
    void everyPelletIsReachableIncludingTunnel() {
        var m = new PacmanMechanics();
        var d = m.distancesTo(new Cell(1, 1));
        for (int r = 0; r < m.getRows(); r++)
            for (int c = 0; c < m.getColumns(); c++)
                if (!m.isWall(r, c)) assertNotEquals(Integer.MAX_VALUE, d[r][c]);
    }

    @Test
    void outOfBoundsIsWall() {
        var m = new PacmanMechanics();
        assertTrue(m.isWall(-1, 1));
        assertTrue(m.isWall(1, 17));
    }

    @Test
    void normalPelletAwardsTenAndDecrementsCount() {
        var m = playing();
        int n = m.getRemainingPellets();
        assertTrue(m.movePlayer(0, 1));
        assertEquals(10, m.getScore());
        assertEquals(n - 1, m.getRemainingPellets());
    }

    @Test
    void cannotCollectPelletTwice() {
        var m = playing();
        m.movePlayer(0, 1);
        m.movePlayer(0, -1);
        m.movePlayer(0, 1);
        assertEquals(10, m.getScore());
        assertEquals(1, m.getPelletsCollected());
    }

    @Test
    void movementCannotCrossWalls() {
        var m = playing();
        assertFalse(m.movePlayer(-1, 0));
        assertEquals(1, m.getPlayerRow());
        assertFalse(m.movePlayer(1, 1));
    }

    @Test
    void continuousMovementNeedsOnlyOneDirection() {
        var m = playing();
        m.queueDirection(Direction.RIGHT);
        m.update(.85);
        assertTrue(m.getPlayerCol() >= 5);
    }

    @Test
    void visualPositionInterpolatesBetweenLogicalTiles() {
        var m = playing();
        m.queueDirection(Direction.RIGHT);
        m.update(.08);
        assertEquals(1, m.getPlayerCol());
        assertTrue(m.getPlayerVisualCol() > 1 && m.getPlayerVisualCol() < 2);
    }

    @Test
    void bufferedTurnWaitsForIntersection() {
        var m = playing();
        m.queueDirection(Direction.RIGHT);
        m.update(.08);
        m.queueDirection(Direction.DOWN);
        m.update(.8);
        assertEquals(5, m.getPlayerCol());
        assertTrue(m.getPlayerVisualRow() > 1);
    }

    @Test
    void rapidInputKeepsLastQueuedTurn() {
        var m = playing();
        m.queueDirection(Direction.RIGHT);
        m.update(.06);
        m.queueDirection(Direction.UP);
        m.queueDirection(Direction.DOWN);
        m.update(.9);
        assertEquals(5, m.getPlayerCol());
        assertTrue(m.getPlayerVisualRow() > 1);
    }

    @Test
    void continuesUntilBlockedThenStops() {
        var m = playing();
        m.queueDirection(Direction.RIGHT);
        m.update(4);
        assertEquals(15, m.getPlayerCol());
        assertEquals(15, m.getPlayerVisualCol());
    }

    @Test
    void tunnelWrapsBothWays() {
        var m = playing();
        player(m, 7, 0);
        assertTrue(m.movePlayer(0, -1));
        assertEquals(16, m.getPlayerCol());
        assertTrue(m.movePlayer(0, 1));
        assertEquals(0, m.getPlayerCol());
    }

    @Test
    void tunnelRenderingUsesShortPath() {
        var m = playing();
        player(m, 7, 0);
        m.queueDirection(Direction.LEFT);
        m.update(.08);
        assertTrue(m.getPlayerVisualCol() < 0 && m.getPlayerVisualCol() > -1);
    }

    @Test
    void fourPowerPelletsExist() {
        var m = new PacmanMechanics();
        int count = 0;
        for (int r = 0; r < m.getRows(); r++)
            for (int c = 0; c < m.getColumns(); c++) if (m.getTile(r, c) == POWER) count++;
        assertEquals(4, count);
    }

    @Test
    void powerPelletScoresAndFrightensAllGhosts() {
        var m = playing();
        player(m, 1, 4);
        m.movePlayer(0, 1);
        assertEquals(50, m.getScore());
        assertEquals(8, m.getFrightenedSeconds());
        for (int i = 0; i < 4; i++) assertEquals(GhostState.FRIGHTENED, m.getGhostState(i));
    }

    @Test
    void frightenedModeExpires() {
        var m = playing();
        set(m, "frightened", .02);
        m.update(.1);
        assertEquals(0, m.getFrightenedSeconds());
        for (int i = 0; i < 4; i++) assertNotEquals(GhostState.FRIGHTENED, m.getGhostState(i));
    }

    @Test
    void frightenedClockFreezesWhilePaused() {
        var m = playing();
        set(m, "frightened", 5.0);
        m.togglePause();
        m.update(10);
        assertEquals(5, m.getFrightenedSeconds());
    }

    @Test
    void ghostCaptureAwardsBonusAndReturns() {
        var m = playing();
        ghostAt(m, 0, 1, 1, GhostState.FRIGHTENED);
        assertTrue(m.checkGhostCollision());
        assertEquals(200, m.getScore());
        assertEquals(1, m.getCaptures());
        assertEquals(GhostState.RETURNING, m.getGhostState(0));
    }

    @Test
    void captureBonusesEscalateWithinPowerPeriod() {
        var m = playing();
        for (int i = 0; i < 4; i++) ghostAt(m, i, 1, 1, GhostState.FRIGHTENED);
        for (int i = 0; i < 4; i++) assertTrue(m.checkGhostCollision());
        assertEquals(3000, m.getScore());
        assertEquals(4, m.getCaptures());
    }

    @Test
    void returningGhostCannotBeScoredOrHarmPlayerAgain() {
        var m = playing();
        ghostAt(m, 0, 1, 1, GhostState.FRIGHTENED);
        m.checkGhostCollision();
        assertFalse(m.checkGhostCollision());
        assertEquals(200, m.getScore());
        assertEquals(3, m.getLives());
    }

    @Test
    void newPowerPelletResetsCaptureChain() {
        var m = playing();
        set(m, "captureChain", 3);
        player(m, 1, 4);
        m.movePlayer(0, 1);
        ghostAt(m, 0, 1, 5, GhostState.FRIGHTENED);
        m.checkGhostCollision();
        assertEquals(250, m.getScore());
    }

    @Test
    void eatenGhostFindsSpawnAndWaitsBeforeRejoining() {
        var m = playing();
        ghostAt(m, 0, 5, 7, GhostState.RETURNING);
        m.update(.03);
        assertTrue(m.getGhostRelease(0) > 1);
        assertNotEquals(GhostState.RETURNING, m.getGhostState(0));
    }

    @Test
    void returningGhostMovesTowardSpawn() {
        var m = playing();
        ghostAt(m, 0, 5, 9, GhostState.RETURNING);
        double before = m.distancesTo(new Cell(5, 7))[5][9];
        m.update(.3);
        int after = m.distancesTo(new Cell(5, 7))[m.getGhostRow(0)][m.getGhostCol(0)];
        assertTrue(after < before);
    }

    @Test
    void bfsGivesShortestTunnelDistance() {
        var m = new PacmanMechanics();
        assertEquals(1, m.distancesTo(new Cell(7, 0))[7][16]);
    }

    @Test
    void blinkyTargetsPlayer() {
        var m = playing();
        assertEquals(new Cell(1, 1), m.targetFor(0));
    }

    @Test
    void pinkyTargetsAhead() {
        var m = playing();
        set(get(m, "player"), "direction", Direction.RIGHT);
        assertEquals(new Cell(1, 5), m.targetFor(1));
    }

    @Test
    void inkyUsesBlinkyAndPlayerVector() {
        var m = playing();
        player(m, 3, 7);
        set(get(m, "player"), "direction", Direction.RIGHT);
        assertNotEquals(m.targetFor(0), m.targetFor(2));
        assertFalse(m.isWall(m.targetFor(2).row(), m.targetFor(2).col()));
    }

    @Test
    void clydeRetreatsWhenNear() {
        var m = playing();
        ghostAt(m, 3, 1, 2, GhostState.CHASE);
        assertEquals(new Cell(11, 1), m.targetFor(3));
    }

    @Test
    void projectedTargetsAlwaysRemainReachable() {
        var m = playing();
        for (Direction d : Direction.values()) {
            set(get(m, "player"), "direction", d);
            for (int i = 0; i < 4; i++) {
                Cell t = m.targetFor(i);
                assertFalse(m.isWall(t.row(), t.col()));
                assertNotEquals(Integer.MAX_VALUE, m.distancesTo(t)[1][1]);
            }
        }
    }

    @Test
    void scatterChangesToChase() {
        var m = playing();
        assertEquals(GhostState.SCATTER, m.getGhostState(0));
        m.update(8);
        assertEquals(GhostState.CHASE, m.getGhostState(0));
    }

    @Test
    void normalGhostCollisionLosesOneLifeAndResetsPositions() {
        var m = playing();
        ghostAt(m, 0, 1, 1, GhostState.CHASE);
        assertTrue(m.checkGhostCollision());
        assertEquals(2, m.getLives());
        assertEquals(State.LIFE_LOST, m.getState());
        assertEquals(1, m.getPlayerRow());
        assertEquals(Direction.NONE, m.getDirection());
    }

    @Test
    void repeatedCollisionCannotLoseAnotherLifeDuringReset() {
        var m = playing();
        ghostAt(m, 0, 1, 1, GhostState.CHASE);
        m.checkGhostCollision();
        assertFalse(m.checkGhostCollision());
        assertEquals(2, m.getLives());
    }

    @Test
    void respawnCountdownRestoresPlaySafely() {
        var m = playing();
        ghostAt(m, 0, 1, 1, GhostState.CHASE);
        m.checkGhostCollision();
        m.update(2.05);
        assertEquals(State.PLAYING, m.getState());
        assertEquals(2, m.getLives());
    }

    @Test
    void lastLifeProducesGameOverWithPreservedScore() {
        var m = playing();
        set(m, "lives", 1);
        set(m, "score", 1230);
        ghostAt(m, 0, 1, 1, GhostState.CHASE);
        m.checkGhostCollision();
        assertTrue(m.isFinished());
        assertEquals(1230, m.getResult().orElseThrow().score());
        assertEquals(PacmanResult.Outcome.GAME_OVER, m.getResult().orElseThrow().outcome());
    }

    @Test
    void crossingPathsCollisionUsesInterpolatedPositions() {
        var m = playing();
        Object p = get(m, "player");
        set(p, "moving", true);
        set(p, "toCol", 2);
        set(p, "progress", .6);
        ghostAt(m, 0, 1, 2, GhostState.CHASE);
        assertTrue(m.checkGhostCollision());
    }

    @Test
    void fruitSpawnsAtCollectionThreshold() {
        var m = playing();
        int initial = (int) get(m, "initialPellets");
        set(m, "levelPellets", (int) Math.ceil(initial * .3) - 1);
        m.movePlayer(0, 1);
        assertEquals(FRUIT_SECONDS, m.getFruitSeconds());
    }

    @Test
    void fruitCollectsOnlyOnce() {
        var m = playing();
        set(m, "fruitTime", 5.0);
        player(m, 9, 8);
        collect(m);
        int score = m.getScore();
        collect(m);
        assertEquals(score, m.getScore());
        assertEquals(310, score);
        assertEquals(0, m.getFruitSeconds());
    }

    @Test
    void fruitExpires() {
        var m = playing();
        set(m, "fruitTime", .1);
        m.update(.2);
        assertEquals(0, m.getFruitSeconds());
    }

    @Test
    void finalPelletStartsLevelTransition() {
        var m = playing();
        set(m, "remainingPellets", 1);
        m.movePlayer(0, 1);
        assertEquals(State.LEVEL_COMPLETE, m.getState());
        assertEquals(0, m.getRemainingPellets());
    }

    @Test
    void nextLevelPreservesScoreLivesAndRunStats() {
        var m = playing();
        set(m, "remainingPellets", 1);
        m.movePlayer(0, 1);
        m.update(2.01);
        assertEquals(2, m.getLevel());
        assertEquals(10, m.getScore());
        assertEquals(3, m.getLives());
        assertEquals(1, m.getPelletsCollected());
        assertTrue(m.getRemainingPellets() > 100);
    }

    @Test
    void progressionIncreasesSpeedWithinCaps() {
        var m = playing();
        double before = m.getGhostSpeed();
        set(m, "level", 100);
        assertTrue(m.getGhostSpeed() > before);
        assertTrue(m.getGhostSpeed() <= MAX_GHOST_SPEED);
        assertTrue(m.getPlayerSpeed() <= MAX_PLAYER_SPEED);
    }

    @Test
    void timeAttackClockExcludesOpeningReady() {
        var m = new PacmanMechanics(TIME_ATTACK, 311);
        m.update(1);
        assertEquals(60, m.getRemainingSeconds());
    }

    @Test
    void timeAttackUsesSixtyActiveSeconds() {
        var m = playing(TIME_ATTACK);
        m.update(1);
        assertEquals(59, m.getRemainingSeconds(), 1e-6);
    }

    @Test
    void timeAttackPauseFreezesClock() {
        var m = playing(TIME_ATTACK);
        m.togglePause();
        m.update(10);
        assertEquals(60, m.getRemainingSeconds());
    }

    @Test
    void timedModeExpiresAndStops() {
        var m = playing(TIME_ATTACK);
        m.update(60);
        assertEquals(State.FINISHED, m.getState());
        assertEquals(PacmanResult.Outcome.TIME_EXPIRED, m.getResult().orElseThrow().outcome());
        assertEquals(60, m.getResult().orElseThrow().durationSeconds(), 1e-6);
    }

    @Test
    void timedLevelTransitionPreservesClockAndScore() {
        var m = playing(TIME_ATTACK);
        m.update(3);
        set(m, "remainingPellets", 1);
        m.movePlayer(0, 1);
        m.update(2.01);
        assertEquals(2, m.getLevel());
        assertEquals(54.99, m.getRemainingSeconds(), 1e-5);
        assertEquals(10, m.getScore());
    }

    @Test
    void timeKeepsTickingDuringLifeReset() {
        var m = playing(TIME_ATTACK);
        ghostAt(m, 0, 1, 1, GhostState.CHASE);
        m.checkGhostCollision();
        m.update(1);
        assertEquals(59, m.getRemainingSeconds(), 1e-6);
    }

    @Test
    void speedUpIncreasesAfterTwentyPellets() {
        var m = playing(SPEED_UP);
        set(m, "pelletsCollected", 20);
        assertEquals(1.08, m.getSpeedMultiplier(), 1e-6);
        set(m, "pelletsCollected", 10000);
        assertEquals(1.55, m.getSpeedMultiplier());
    }

    @Test
    void hardHasFewerLivesFasterGhostsAndShorterPower() {
        var normal = playing();
        var hard = playing(HARD);
        assertEquals(2, hard.getLives());
        assertTrue(hard.getGhostSpeed() > normal.getGhostSpeed());
        assertEquals(4, hard.getFrightenedDuration());
    }

    @Test
    void challengeHasClearAchievableObjectiveAndTime() {
        var m = playing(GHOST_CHALLENGE);
        assertEquals(90, m.getRemainingSeconds());
        assertEquals(6, CAPTURE_TARGET);
        player(m, 1, 4);
        m.movePlayer(0, 1);
        m.update(12.1);
        assertEquals(POWER, m.getTile(1, 5));
    }

    @Test
    void challengeSixthCaptureWinsExactlyOnce() {
        var m = playing(GHOST_CHALLENGE);
        set(m, "captures", 5);
        ghostAt(m, 0, 1, 1, GhostState.FRIGHTENED);
        m.checkGhostCollision();
        assertTrue(m.isGameWon());
        assertEquals(
                PacmanResult.Outcome.CHALLENGE_COMPLETED,
                m.consumeResult().orElseThrow().outcome());
        assertTrue(m.consumeResult().isEmpty());
    }

    @Test
    void challengeTimeoutFails() {
        var m = playing(GHOST_CHALLENGE);
        m.update(90);
        assertEquals(PacmanResult.Outcome.CHALLENGE_FAILED, m.getResult().orElseThrow().outcome());
    }

    @Test
    void challengeLosingAllLivesFails() {
        var m = playing(GHOST_CHALLENGE);
        set(m, "lives", 1);
        ghostAt(m, 0, 1, 1, GhostState.CHASE);
        m.checkGhostCollision();
        assertEquals(PacmanResult.Outcome.CHALLENGE_FAILED, m.getResult().orElseThrow().outcome());
    }

    @Test
    void pauseFreezesPlayerAndTransitions() {
        var m = playing();
        m.queueDirection(Direction.RIGHT);
        m.update(.1);
        double x = m.getPlayerVisualCol();
        m.togglePause();
        m.update(4);
        assertEquals(x, m.getPlayerVisualCol());
        m.togglePause();
        m.update(.1);
        assertTrue(m.getPlayerVisualCol() > x);
    }

    @Test
    void restartResetsAllRunState() {
        var m = playing(SPEED_UP);
        m.movePlayer(0, 1);
        set(m, "captures", 3);
        set(m, "level", 5);
        m.resetGame();
        assertEquals(0, m.getScore());
        assertEquals(0, m.getCaptures());
        assertEquals(1, m.getLevel());
        assertEquals(State.READY, m.getState());
        assertTrue(m.getResult().isEmpty());
        assertEquals(0, m.getElapsedSeconds());
    }

    @Test
    void finalResultIsImmutableAndDeliveredOnce() {
        var m = playing(TIME_ATTACK);
        m.update(60);
        var r = m.consumeResult().orElseThrow();
        m.update(100);
        assertTrue(m.consumeResult().isEmpty());
        assertSame(r, m.getResult().orElseThrow());
        assertEquals("Pac-Man", r.gameName());
        assertEquals(TIME_ATTACK, r.mode());
    }

    @Test
    void everyModeSupportsRestart() {
        for (PacmanMode mode : PacmanMode.values()) {
            var m = playing(mode);
            m.resetGame();
            assertEquals(mode.startingLives, m.getLives());
            assertEquals(mode.duration, m.getRemainingSeconds());
        }
    }

    @Test
    void longSimulationKeepsGhostsInMaze() {
        var m = new PacmanMechanics(CLASSIC, 77);
        m.update(30);
        for (int i = 0; i < 4; i++) assertFalse(m.isWall(m.getGhostRow(i), m.getGhostCol(i)));
    }

    @Test
    void framePartitionPreservesPlayerMovement() {
        var a = playing();
        var b = playing();
        a.queueDirection(Direction.RIGHT);
        b.queueDirection(Direction.RIGHT);
        a.update(1.17);
        for (int i = 0; i < 117; i++) b.update(.01);
        assertEquals(a.getPlayerVisualCol(), b.getPlayerVisualCol(), 1e-6);
    }

    @Test
    void completeMazeCanBeClearedThroughLegalBfsRoutes() {
        var m = playing();
        clearMaze(m);
        assertEquals(0, m.getRemainingPellets());
        assertEquals(State.LEVEL_COMPLETE, m.getState());
        m.update(2.01);
        assertEquals(2, m.getLevel());
        assertTrue(m.getScore() > 1000);
    }

    @Test
    void pausedLevelTransitionDoesNotAdvance() {
        var m = playing();
        set(m, "remainingPellets", 1);
        m.movePlayer(0, 1);
        m.togglePause();
        m.update(8);
        assertEquals(1, m.getLevel());
        m.togglePause();
        m.update(2.01);
        assertEquals(2, m.getLevel());
    }

    @Test
    void returningStateSurvivesPowerExpiration() {
        var m = playing();
        ghostAt(m, 0, 5, 9, GhostState.RETURNING);
        set(m, "frightened", .01);
        m.update(.02);
        assertEquals(GhostState.RETURNING, m.getGhostState(0));
    }

    @Test
    void resultContainsRunStatistics() {
        var m = playing(TIME_ATTACK);
        m.movePlayer(0, 1);
        set(get(m, "player"), "direction", Direction.NONE);
        set(m, "captures", 2);
        set(m, "powerCollected", 1);
        m.update(60);
        var r = m.getResult().orElseThrow();
        assertEquals(10, r.score());
        assertEquals(1, r.pelletsCollected());
        assertEquals(2, r.ghostsCaptured());
        assertEquals(1, r.powerPelletsCollected());
        assertEquals(3, r.livesRemaining());
    }

    @Test
    void expiryDuringLevelTransitionStillCountsClearedMaze() {
        var m = playing(TIME_ATTACK);
        set(m, "elapsed", 59.6);
        set(m, "remainingPellets", 1);
        m.movePlayer(0, 1);
        m.update(1);
        var result = m.getResult().orElseThrow();
        assertEquals(1, result.levelsCompleted());
        assertEquals(1, result.levelReached());
        assertEquals(PacmanResult.Outcome.TIME_EXPIRED, result.outcome());
    }

    @Test
    void invalidTimingIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> playing().update(Double.NaN));
    }
    @Test
    void clearAllEightBoardsAndCycleToTheFirstWithRunProgressIntact() {
        var m = playing();
        int totalPellets = 0;
        for (int level = 1; level <= 8; level++) {
            var maze = PacmanMazeCatalog.forLevel(level);
            assertLoaded(m, maze);
            assertEquals(level, m.getLevel());
            assertEquals(maze.pelletCount(), m.getRemainingPellets());

            clearMaze(m);
            totalPellets += maze.pelletCount();
            assertEquals(0, m.getRemainingPellets());
            assertEquals(totalPellets, m.getPelletsCollected());
            assertEquals(State.LEVEL_COMPLETE, m.getState());
            assertEquals(PacmanMazeCatalog.forLevel(level + 1).name(), m.getNextMazeName());
            assertTrue(m.getResult().isEmpty());

            int score = m.getScore();
            double elapsed = m.getElapsedSeconds();
            m.update(2);
            assertEquals(State.PLAYING, m.getState());
            assertEquals(level + 1, m.getLevel());
            assertEquals(score, m.getScore());
            assertEquals(elapsed + 2, m.getElapsedSeconds(), 1e-8);
            assertEquals(3, m.getLives());
            assertEquals(0, m.getFruitSeconds());
            assertEquals(0, m.getFrightenedSeconds());
        }
        assertLoaded(m, PacmanMazeCatalog.forLevel(1));
        assertEquals(111, m.getRemainingPellets());
        assertTrue(m.getSpeedMultiplier() > 1.5);

        set(m, "lives", 1);
        ghostAt(m, 0, m.getPlayerRow(), m.getPlayerCol(), GhostState.CHASE);
        assertTrue(m.checkGhostCollision());
        var result = m.consumeResult().orElseThrow();
        assertEquals(PacmanResult.Outcome.GAME_OVER, result.outcome());
        assertEquals(9, result.levelReached());
        assertEquals(8, result.levelsCompleted());
        assertEquals(totalPellets, result.pelletsCollected());
        assertEquals(32, result.powerPelletsCollected());
        assertEquals(m.getScore(), result.score());
        assertEquals(m.getElapsedSeconds(), result.durationSeconds());
        assertSame(result, m.getResult().orElseThrow());
        assertTrue(m.consumeResult().isEmpty());

        m.resetGame();
        assertLoaded(m, PacmanMazeCatalog.forLevel(1));
        assertEquals(1, m.getLevel());
        assertEquals(111, m.getRemainingPellets());
        assertEquals(0, m.getScore());
        assertTrue(m.getResult().isEmpty());
    }

    @Test
    void everyModeKeepsItsRulesAndClockWhenLoadingTheNextBoard() {
        for (PacmanMode mode : PacmanMode.values()) {
            var m = playing(mode);
            set(m, "elapsed", 8.0);
            set(m, "captures", 2);
            clearMaze(m);
            int score = m.getScore();
            m.update(2);

            assertLoaded(m, PacmanMazeCatalog.forLevel(2));
            assertSame(mode, m.getMode());
            assertEquals(mode.startingLives, m.getLives());
            assertEquals(score, m.getScore());
            assertEquals(111, m.getPelletsCollected());
            assertEquals(2, m.getCaptures());
            assertEquals(10, m.getElapsedSeconds(), 1e-8);
            assertEquals(Math.max(0, mode.duration - 10), m.getRemainingSeconds(), 1e-8);
            assertTrue(m.getResult().isEmpty());
        }
    }

    @Test
    void losingALifeOnANewBoardRetainsCollectedPelletsAndScore() {
        var m = playing();
        clearMaze(m);
        m.update(2);
        assertTrue(m.movePlayer(0, 1)); // Left-to-right on Twin Loops' opening corridor.
        Cell collected = new Cell(m.getPlayerRow(), m.getPlayerCol());
        int score = m.getScore(), remaining = m.getRemainingPellets();
        ghostAt(m, 0, collected.row(), collected.col(), GhostState.CHASE);
        assertTrue(m.checkGhostCollision());
        m.update(2);

        assertEquals(2, m.getLevel());
        assertEquals(2, m.getLives());
        assertEquals(score, m.getScore());
        assertEquals(remaining, m.getRemainingPellets());
        assertEquals(EMPTY, m.getTile(collected.row(), collected.col()));
        assertLoaded(m, PacmanMazeCatalog.forLevel(2));
    }

    @Test
    void horizontalInterpolationAndCollisionFollowEachBoardsTunnelRows() {
        for (int level = 1; level <= 8; level++) {
            var m = playingAtLevel(level, CLASSIC);
            int right = m.getColumns() - 1;
            for (int row = 0; row < m.getRows(); row++) {
                if (!m.isTunnelRow(row)) continue;
                double halfTile = .5 / m.getPlayerSpeed();
                player(m, row, right);
                m.queueDirection(Direction.RIGHT);
                m.update(halfTile);
                assertEquals(right + .5, m.getPlayerVisualCol(), 1e-8, m.getMazeName());
                assertEquals(row, m.getPlayerVisualRow());
                assertEquals(right, m.getPlayerCol());
                m.update(halfTile);
                assertEquals(0, m.getPlayerCol());

                player(m, row, 0);
                m.queueDirection(Direction.LEFT);
                m.update(halfTile);
                assertEquals(-.5, m.getPlayerVisualCol(), 1e-8, m.getMazeName());
                assertEquals(row, m.getPlayerVisualRow());
                assertEquals(0, m.getPlayerCol());
                ghostAt(m, 0, row, right, GhostState.CHASE);
                assertTrue(m.checkGhostCollision(), m.getMazeName() + " collision through wrap");
                m.update(2);
                freeze(m);
            }
        }
    }

    @Test
    void ghostsUseTheActiveScatterTargetsAndReturnToTheirOwnSpawns() {
        for (int level = 1; level <= 8; level++) {
            var m = playingAtLevel(level, CLASSIC);
            var maze = PacmanMazeCatalog.forLevel(level);
            for (int i = 0; i < 4; i++) {
                freeze(m);
                Cell start = maze.playerStart(), target = maze.scatterTargets().get(i);
                if (start.equals(target)) start = maze.fruit();
                ghostAt(m, i, start.row(), start.col(), GhostState.SCATTER);
                int[][] distance = m.distancesTo(target);
                m.moveGhosts();
                assertEquals(distance[start.row()][start.col()] - 1,
                        distance[m.getGhostRow(i)][m.getGhostCol(i)], maze.name());

                ghostAt(m, i, start.row(), start.col(), GhostState.RETURNING);
                for (int step = 0; step < 30 && m.getGhostState(i) == GhostState.RETURNING; step++) {
                    m.moveGhosts();
                    assertFalse(m.isWall(m.getGhostRow(i), m.getGhostCol(i)), maze.name());
                }
                assertNotEquals(GhostState.RETURNING, m.getGhostState(i), maze.name());
                assertEquals(maze.ghostStarts().get(i), new Cell(m.getGhostRow(i), m.getGhostCol(i)));
                assertTrue(m.getGhostRelease(i) > 0);
            }
        }
    }

    @Test
    void fruitUsesTheCurrentBoardsLocationAndLevelForScoring() {
        var m = playingAtLevel(5, CLASSIC);
        Cell fruit = PacmanMazeCatalog.forLevel(5).fruit();
        assertEquals(fruit, m.getFruitCell());
        walkTo(m, fruit);
        int score = m.getScore();
        set(m, "fruitTime", 5.0);
        collect(m);
        assertEquals(score + FRUIT_POINTS * 5, m.getScore());
        assertEquals(0, m.getFruitSeconds());
    }

    @Test
    void ghostChallengeRechargesCurrentPowerTilesAndFinishesOnceAtSixCaptures() {
        var m = playingAtLevel(3, GHOST_CHALLENGE);
        Cell power = PacmanMazeCatalog.forLevel(3).powerPellets().getFirst();
        walkTo(m, power);
        assertEquals(EMPTY, m.getTile(power.row(), power.col()));
        set(get(m, "player"), "direction", Direction.NONE);
        m.update(12.01);
        assertEquals(POWER, m.getTile(power.row(), power.col()));
        collect(m);
        set(m, "captures", CAPTURE_TARGET - 1);
        ghostAt(m, 0, m.getPlayerRow(), m.getPlayerCol(), GhostState.FRIGHTENED);
        assertTrue(m.checkGhostCollision());

        var result = m.consumeResult().orElseThrow();
        assertEquals(PacmanResult.Outcome.CHALLENGE_COMPLETED, result.outcome());
        assertEquals(3, result.levelReached());
        assertEquals(CAPTURE_TARGET, result.ghostsCaptured());
        assertEquals(90 - 12.01, m.getRemainingSeconds(), 1e-8);
        assertTrue(m.consumeResult().isEmpty());
    }

    private PacmanMechanics playingAtLevel(int level, PacmanMode mode) {
        var m = playing(mode);
        set(m, "level", level);
        call(m, "buildMaze", new Class<?>[0]);
        call(m, "resetPositions", new Class<?>[0]);
        freeze(m);
        return m;
    }

    private void assertLoaded(PacmanMechanics m, PacmanMaze maze) {
        assertEquals(maze.name(), m.getMazeName());
        assertEquals(maze.playerStart(), new Cell(m.getPlayerRow(), m.getPlayerCol()));
        assertEquals(maze.fruit(), m.getFruitCell());
        for (int i = 0; i < m.getGhostCount(); i++)
            assertEquals(maze.ghostStarts().get(i), new Cell(m.getGhostRow(i), m.getGhostCol(i)));
        char[][] tiles = maze.newTiles();
        for (int row = 0; row < tiles.length; row++)
            for (int col = 0; col < tiles[row].length; col++)
                assertEquals(tiles[row][col] == WALL, m.isWall(row, col), maze.name());
    }

    private void clearMaze(PacmanMechanics m) {
        for (int row = 0; row < m.getRows(); row++)
            for (int col = 0; col < m.getColumns(); col++)
                if (m.getTile(row, col) == PELLET || m.getTile(row, col) == POWER)
                    walkTo(m, new Cell(row, col));
    }

    private void walkTo(PacmanMechanics m, Cell target) {
        int[][] distances = m.distancesTo(target);
        Cell current = new Cell(m.getPlayerRow(), m.getPlayerCol());
        while (!current.equals(target)) {
            final Cell from = current;
            Direction direction = PacmanMaze.DIRECTIONS.stream()
                    .filter(d -> {
                        Cell next = m.neighbor(from, d);
                        return next != null && distances[next.row()][next.col()] < distances[from.row()][from.col()];
                    })
                    .findFirst().orElseThrow(() -> new AssertionError("No route from " + from + " to " + target));
            assertTrue(m.movePlayer(direction.row, direction.col));
            current = new Cell(m.getPlayerRow(), m.getPlayerCol());
        }
    }

    @Test
    void developerLevelChangeRebuildsMazeAndCompleteUsesNormalProgression() {
        for (PacmanMode mode : PacmanMode.values()) {
            var game = new PacmanMechanics(mode, 311);
            assertFalse(game.developerLevel(0));
            assertFalse(game.developerLevel(PacmanMazeCatalog.mazes().size() + 1));
            assertTrue(game.developerLevel(2));
            assertEquals(2, game.getLevel());
            assertEquals(PacmanMazeCatalog.forLevel(2).pelletCount(), game.getRemainingPellets());
            assertEquals(game.getMode().duration, game.getRemainingSeconds(), 0.001);
            assertTrue(game.developerCompleteLevel());
            assertEquals(PacmanMechanics.State.LEVEL_COMPLETE, game.getState());
            assertFalse(game.developerCompleteLevel());
            game.update(2.01);
            assertEquals(3, game.getLevel());
            assertTrue(game.developerLevel(3));
            assertEquals(PacmanMechanics.State.READY, game.getState());
            assertEquals(PacmanMazeCatalog.forLevel(3).pelletCount(), game.getRemainingPellets());
        }
    }
}
