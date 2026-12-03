package edu.farmingdale.csc311capstone.Breakout;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BreakoutGameTest {
    @Test
    void paddleStaysWithinPlayingField() {
        Paddle paddle = new BreakoutGame().getPaddle();
        paddle.move(-1000, 550);
        assertEquals(0, paddle.getX(), 0.001);
        paddle.move(1000, 550);
        assertEquals(550 - paddle.getWidth(), paddle.getX(), 0.001);
    }

    @Test
    void ballMovesAndReversesAlongTheRequestedAxis() {
        Ball ball = new Ball(100, 100, 8);
        ball.move(0.5);
        assertEquals(190, ball.getX(), 0.001);
        assertEquals(10, ball.getY(), 0.001);
        ball.reverseY();
        ball.move(0.5);
        assertEquals(280, ball.getX(), 0.001);
        assertEquals(100, ball.getY(), 0.001);
    }

    @Test
    void brickContactCountsAtTheEdgeAndRejectsASeparatedBall() {
        Ball ball = new Ball(12, 25, 8);
        assertTrue(ball.overlaps(20, 20, 60, 18));
        ball.setX(11);
        assertFalse(ball.overlaps(20, 20, 60, 18));
    }

    @Test
    void aBrickScoresOnlyOnceAndAMissPreservesProgress() {
        BreakoutGame game = new BreakoutGame();
        Brick brick = game.getBricks().getFirst();
        game.removeBrick(brick);
        game.removeBrick(brick);
        game.getBall().setY(340);
        game.loseLife();
        assertEquals(50, game.getScore());
        assertEquals(31, game.getBricks().size());
        assertEquals(2, game.getLives());
        assertEquals(280, game.getBall().getY(), 0.001);
        game.loseLife();
        game.loseLife();
        game.loseLife();
        assertEquals(0, game.getLives());
        game.resetGame();
        assertEquals(3, game.getLives());
        assertEquals(32, game.getBricks().size());
        assertEquals(0, game.getScore());
    }

    @Test
    void targetHuntWinsWithUntargetedBricksStillOnTheBoard() {
        BreakoutGame game = new BreakoutGame(BreakoutGame.Mode.TARGET_HUNT);
        assertEquals(4, game.getTargetsRemaining());
        assertFalse(game.hasWon());
        game.getBricks().stream().filter(Brick::isTarget).toList().forEach(game::removeBrick);
        assertTrue(game.hasWon());
        assertEquals(28, game.getBricks().size());
    }

    @Test
    void campaignClearsThreeDistinctLevelsWithoutResettingScoreOrLives() {
        BreakoutGame game = new BreakoutGame();
        game.loseLife();
        for (int level = 1; level <= 3; level++) {
            assertEquals(level, game.getLevel());
            assertFalse(game.advanceLevel());
            int scoreAfterClear = game.getScore() + game.getBricks().size() * 50;
            game.getBricks().stream().toList().forEach(game::removeBrick);
            assertTrue(game.advanceLevel());
            assertEquals(scoreAfterClear, game.getScore());
            assertEquals(2, game.getLives());
        }
        assertFalse(game.hasWon());
        game.resetGame();
        assertEquals(1, game.getLevel());
    }

    @Test
    void paddleBounceSteersTheBallWithoutChangingSpeed() {
        Ball ball = new Ball(100, 100, 8);
        double speed = Math.hypot(ball.getVelocityX(), ball.getVelocityY());
        ball.bounceFromPaddle(-0.8);
        assertTrue(ball.getVelocityX() < 0);
        assertTrue(ball.getVelocityY() < 0);
        assertEquals(speed, Math.hypot(ball.getVelocityX(), ball.getVelocityY()), 0.001);
        ball.bounceFromPaddle(0.8);
        assertTrue(ball.getVelocityX() > 0);
        assertTrue(ball.getVelocityY() < 0);
    }
    @Test
    void designatedBricksReleaseWideSlowAndLifeDrops() {
        BreakoutGame game = new BreakoutGame(BreakoutGame.Mode.POWER_UP);
        destroy(game, 0, 3);
        destroy(game, 1, 1);
        destroy(game, 3, 1);
        assertEquals(java.util.List.of(BreakoutGame.PowerUp.SLOW, BreakoutGame.PowerUp.WIDE,
                BreakoutGame.PowerUp.LIFE), game.getDrops().stream().map(drop -> drop.type).toList());
    }

    @Test
    void slowPickupRefreshesWithoutStackingAndExpiresAtOriginalSpeed() {
        BreakoutGame game = new BreakoutGame(BreakoutGame.Mode.POWER_UP);
        double speed = speed(game.getBall());
        destroy(game, 0, 3);
        catchFirstDrop(game);
        assertEquals(speed * 0.74, speed(game.getBall()), 0.001);
        destroy(game, 2, 7);
        catchFirstDrop(game);
        assertEquals(12, game.getSlowSeconds());
        assertEquals(speed * 0.74, speed(game.getBall()), 0.001);
        game.updateDrops(12);
        assertEquals(0, game.getSlowSeconds());
        assertEquals(speed, speed(game.getBall()), 0.001);
    }

    @Test
    void wideAndLifePickupsApplyAndARealMissResetsTemporaryEffects() {
        BreakoutGame game = new BreakoutGame(BreakoutGame.Mode.POWER_UP);
        destroy(game, 1, 1);
        catchFirstDrop(game);
        assertEquals(150, game.getPaddle().getWidth());
        game.updateDrops(12);
        assertEquals(100, game.getPaddle().getWidth());
        destroy(game, 3, 1);
        catchFirstDrop(game);
        assertEquals(4, game.getLives());
        destroy(game, 0, 3);
        catchFirstDrop(game);
        game.getBall().setY(337.5);
        game.getBall().reverseY();
        assertTrue(game.step(1.0 / 120, 0).ballLost());
        assertEquals(3, game.getLives());
        assertEquals(0, game.getSlowSeconds());
        assertEquals(150, game.getScore());
    }

    @Test
    void gameplayStepBouncesFromPaddleAndScoresBrickContacts() {
        BreakoutGame game = new BreakoutGame();
        Ball ball = game.getBall();
        ball.setX(300);
        ball.setY(291.5);
        ball.reverseY();
        assertTrue(game.step(1.0 / 120, 0).paddleHit());
        assertTrue(ball.getVelocityX() > 0);
        assertTrue(ball.getVelocityY() < 0);
        ball.setX(46);
        ball.setY(129);
        var hit = game.step(1.0 / 120, 0);
        assertNotNull(hit.brick());
        assertEquals(50, game.getScore());
        assertTrue(ball.getVelocityY() > 0);
    }

    @Test
    void sweepHitsTheNearestBrickEvenWhenTheStepCrossesBoth() {
        BreakoutGame game = new BreakoutGame();
        game.getBricks().clear();
        Brick far = new Brick(120, 58, 15, 30, false);
        Brick near = new Brick(80, 68, 15, 40, false);
        game.getBricks().addAll(java.util.List.of(far, near));
        game.getBall().setX(60);
        game.getBall().setY(110);
        game.getBall().bounceFromPaddle(1);

        assertSame(near, game.step(0.4, 0).brick());
        assertEquals(72, game.getBall().getX(), 0.001);
        assertTrue(game.getBall().getVelocityX() < 0);
        assertEquals(java.util.List.of(far), game.getBricks());
    }

    private static void destroy(BreakoutGame game, int row, int column) {
        double x = 17.5 + 65 * column;
        double y = 30 + 24 * row;
        game.removeBrick(game.getBricks().stream()
                .filter(brick -> brick.getX() == x && brick.getY() == y).findFirst().orElseThrow());
    }

    private static void catchFirstDrop(BreakoutGame game) {
        var drop = game.getDrops().getFirst();
        game.getPaddle().setX(drop.x - 50);
        game.updateDrops((game.getPaddle().getY() - drop.y) / 105);
        assertTrue(game.getDrops().isEmpty());
    }

    private static double speed(Ball ball) {
        return Math.hypot(ball.getVelocityX(), ball.getVelocityY());
    }
}
