package edu.farmingdale.csc311capstone.Database;

import edu.farmingdale.csc311capstone.BlackJack.BlackJackMechanics;
import edu.farmingdale.csc311capstone.GameResult;
import edu.farmingdale.csc311capstone.Snake.SnakeMechanics;
import org.junit.jupiter.api.Test;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import static org.junit.jupiter.api.Assertions.*;

class HighScoresTest {
    @Test
    void everyPublishedModeRetainsItsExistingAzureColumn() {
        var mappings = List.of(
                new String[]{"pong", "EASY", "pong_he"},
                new String[]{"pong", "MEDIUM", "pong_hm"},
                new String[]{"pong", "HARD", "pong_hh"},
                new String[]{"pong", "LOCAL_MULTIPLAYER", "pong_hlm"},
                new String[]{"pong", "BLITZ", "pong_hb"},
                new String[]{"pong", "BLITZ_EASY", "pong_hbe"},
                new String[]{"pong", "BLITZ_MEDIUM", "pong_hbm"},
                new String[]{"pong", "BLITZ_HARD", "pong_hbh"},
                new String[]{"pacman", "CLASSIC", "pac_hc"},
                new String[]{"pacman", "TIME_ATTACK", "pac_hta"},
                new String[]{"pacman", "SPEED_UP", "pac_hsu"},
                new String[]{"pacman", "HARD", "pac_hh"},
                new String[]{"pacman", "GHOST_CHALLENGE", "pac_hgc"},
                new String[]{"tetris", "STANDARD", "tetris_h"},
                new String[]{"tetris", "MARATHON", "tetris_h6"},
                new String[]{"tetris", "BLITZ", "tetris_hl"},
                new String[]{"snake", "CLASSIC", "snake_hc"},
                new String[]{"snake", "WRAP_AROUND", "snake_hwa"},
                new String[]{"snake", "SPEED_RUSH", "snake_hsr"},
                new String[]{"snake", "OBSTACLES", "snake_ho"},
                new String[]{"snake", "TIME_ATTACK", "snake_hta"},
                new String[]{"blackjack", "CLASSIC", "bj_hc"},
                new String[]{"blackjack", "SPEED", "bj_hsp"},
                new String[]{"blackjack", "DOUBLE_EXPOSURE", "bj_hde"},
                new String[]{"blackjack", "SURVIVAL", "bj_hsv"},
                new String[]{"invaders", "Planet Defense", "space_hpd"},
                new String[]{"invaders", "Extermination", "space_he"},
                new String[]{"moleminer", "Classic", "dig_h"},
                new String[]{"bomberman", "STORY", "bomb_hs"},
                new String[]{"bomberman", "TIME_ATTACK", "bomb_hts"},
                new String[]{"bomberman", "BOSS_RUSH", "bomb_hbr"},
                new String[]{"breakout", "NORMAL", "break_h"},
                new String[]{"breakout", "MULTI_BALL", "break_hmb"},
                new String[]{"breakout", "TIME_ATTACK", "break_hta"},
                new String[]{"breakout", "POWER_UP", "break_hp"});
        assertEquals(HighScores.ArcadeMode.values().length, mappings.size());
        for (var entry : mappings) {
            var mode = HighScores.ArcadeMode.forRun(entry[0], entry[1]);
            assertEquals(entry[2], mode.column());
        }
    }

    @Test
    void blackjackAndSnakeGameplayModesMatchTheirLeaderboards() {
        assertEquals(Arrays.stream(BlackJackMechanics.Mode.values()).map(Enum::name).sorted().toList(),
                HighScores.ArcadeMode.forGame("blackjack").stream().map(HighScores.ArcadeMode::mode).sorted().toList());
        assertEquals(Arrays.stream(SnakeMechanics.Mode.values()).map(Enum::name).sorted().toList(),
                HighScores.ArcadeMode.forGame("snake").stream().map(HighScores.ArcadeMode::mode).sorted().toList());
    }

    @Test
    void refusesToSendUnverifiedMismatchedAndAbandonedRuns() {
        var mode = HighScores.ArcadeMode.STORY;
        var alice = new GameResult.Player(GameResult.Identity.VERIFIED, "7", "alice");
        var abandoned = new GameResult(UUID.randomUUID(), alice, "bomberman", "Bomberman", "STORY",
                800, 1, 0, GameResult.Outcome.ABANDONED, Duration.ZERO, Instant.now());
        var guest = new GameResult(UUID.randomUUID(), GameResult.Player.guest(), "bomberman", "Bomberman",
                "STORY", 800, 1, 0, GameResult.Outcome.VICTORY, Duration.ZERO, Instant.now());
        var mismatch = new GameResult(UUID.randomUUID(), alice, "bomberman", "Bomberman",
                "BOSS_RUSH", 800, 1, 0, GameResult.Outcome.VICTORY, Duration.ZERO, Instant.now());
        for (var result : List.of(abandoned, guest, mismatch)) {
            var error = assertThrows(CompletionException.class, () -> HighScores.submit(result, mode).join());
            assertInstanceOf(IllegalArgumentException.class, error.getCause());
        }
        assertEquals(0, HighScores.personalBest(guest.player(), mode).join());
    }
}
