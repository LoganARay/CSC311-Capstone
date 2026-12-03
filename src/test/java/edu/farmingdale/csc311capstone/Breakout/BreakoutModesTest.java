package edu.farmingdale.csc311capstone.Breakout;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class BreakoutModesTest {
    @Test void exactlyFourPrimaryModes() { assertEquals(4,BreakoutGame.selectableModes().length); }
    @Test void onlyLastBallCostsLife() {
        var g=new BreakoutGame(BreakoutGame.Mode.MULTI_BALL); assertEquals(3,g.getBalls().size());
        g.getBalls().getFirst().setY(350); g.step(0.01,0); assertEquals(3,g.getLives()); assertEquals(2,g.getBalls().size());
        g.getBalls().forEach(b->b.setY(350)); assertTrue(g.step(0.01,0).ballLost()); assertEquals(2,g.getLives()); assertEquals(3,g.getBalls().size());
    }
    @Test void everyBallHasIndependentWallCollision() {
        var g=new BreakoutGame(BreakoutGame.Mode.MULTI_BALL);
        var first=g.getBalls().getFirst(); first.setX(549);
        var second=g.getBalls().get(1); second.setX(1);
        g.step(0.01,0); assertTrue(first.getVelocityX()<0); assertTrue(second.getVelocityX()>0);
    }
    @Test void timeAttackExpiresAndResets() {
        var g=new BreakoutGame(BreakoutGame.Mode.TIME_ATTACK); g.step(101,0); assertTrue(g.isExpired()); assertEquals(0,g.getTimeRemaining());
        g.resetGame(); assertFalse(g.isExpired()); assertEquals(100,g.getTimeRemaining());
    }
    @Test void timedWinAddsBonusOnceAndAllModesProgress() {
        for(var mode:BreakoutGame.selectableModes()) {
            var g=new BreakoutGame(mode); g.getBricks().stream().toList().forEach(g::removeBrick);
            int before=g.getScore(); g.awardTimeBonus(); int after=g.getScore(); g.awardTimeBonus(); assertEquals(after,g.getScore());
            assertEquals(mode==BreakoutGame.Mode.TIME_ATTACK?1000:0,after-before);
            assertTrue(g.advanceLevel()); assertEquals(2,g.getLevel());
            assertTrue(g.getBricks().stream().anyMatch(b->b.getHealth()>1));
        }
    }
    @Test void durableBrickNeedsMultipleContacts() {
        var brick=new Brick(10,10,20,10); brick.setDurability(3);
        assertFalse(brick.hit()); assertTrue(brick.isCracked()); assertFalse(brick.hit()); assertTrue(brick.hit());
    }
    @Test void normalAndTimedModesHaveNoDrops() {
        for(var mode:new BreakoutGame.Mode[]{BreakoutGame.Mode.NORMAL,BreakoutGame.Mode.TIME_ATTACK,BreakoutGame.Mode.MULTI_BALL}) {
            var g=new BreakoutGame(mode); g.getBricks().stream().toList().forEach(g::removeBrick); assertTrue(g.getDrops().isEmpty());
        }
    }
    @Test void multiballPickupUsesCurrentSlowSpeedAndCapsBallCount() {
        var g=new BreakoutGame(BreakoutGame.Mode.POWER_UP);
        g.getDrops().add(new BreakoutGame.Drop(BreakoutGame.PowerUp.SLOW,275,290)); g.updateDrops(0.01);
        double speed=Math.hypot(g.getBall().getVelocityX(),g.getBall().getVelocityY());
        for(int i=0;i<5;i++) { g.getDrops().add(new BreakoutGame.Drop(BreakoutGame.PowerUp.MULTIBALL,275,290)); g.updateDrops(0.01); }
        assertEquals(6,g.getBalls().size()); for(var ball:g.getBalls()) assertEquals(speed,Math.hypot(ball.getVelocityX(),ball.getVelocityY()),0.001);
        g.updateDrops(12); for(var ball:g.getBalls()) assertEquals(speed/0.74,Math.hypot(ball.getVelocityX(),ball.getVelocityY()),0.001);
    }
    @Test void simultaneousAdjacentBrickContactsDamageBothWithoutDoubleReversing() {
        var g=new BreakoutGame();g.getBricks().clear();
        g.getBricks().add(new Brick(100,60,30,18));g.getBricks().add(new Brick(130,60,30,18));
        g.getBall().setX(130);g.getBall().setY(110);g.getBall().bounceFromPaddle(0.05);
        g.step(0.2,0);assertTrue(g.getBricks().isEmpty());assertEquals(100,g.getScore());assertTrue(g.getBall().getVelocityY()>0);
    }

}
