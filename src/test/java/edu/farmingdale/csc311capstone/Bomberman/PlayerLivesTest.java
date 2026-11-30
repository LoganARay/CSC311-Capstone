package edu.farmingdale.csc311capstone.Bomberman;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class PlayerLivesTest {
    @Test void damageRespawnsAndExhaustsExactlyThreeLives() {
        var lives = new PlayerLives(); var player = new Player(5, 7);
        for (int remaining = 2; remaining >= 0; remaining--) {
            assertTrue(lives.damage(player)); assertEquals(remaining, lives.remaining());
            assertEquals(1, player.getRow()); assertEquals(1, player.getColumn());
            lives.advance(2.5);
        }
        assertTrue(lives.exhausted()); assertFalse(lives.damage(player));
    }
    @Test void immunityPreventsRepeatedDamageAndExpiresInSimulationTime() {
        var lives = new PlayerLives(); var player = new Player(4, 4); lives.protect(2);
        assertFalse(lives.damage(player)); assertEquals(4, player.getRow());
        lives.advance(1.9); assertTrue(lives.hurt()); assertFalse(lives.damage(player));
        lives.advance(.2); assertTrue(lives.damage(player)); assertFalse(lives.damage(player));
        assertEquals(2, lives.remaining());
    }
    @Test void extraLivesRemainCappedAndResetStartsFreshRun() {
        var lives = new PlayerLives(); for (int i = 0; i < 20; i++) lives.addLife();
        assertEquals(9, lives.remaining()); lives.exhaust(); assertTrue(lives.exhausted());
        lives.protect(2); lives.reset(); assertEquals(3, lives.remaining()); assertFalse(lives.hurt());
    }
}
