package edu.farmingdale.csc311capstone.dashboard;

import edu.farmingdale.csc311capstone.GameResult;
import edu.farmingdale.csc311capstone.GameResult.Outcome;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class RunStatsTest {

    private static GameResult run(String game, long score, Outcome outcome, int minutes) {
        return new GameResult(UUID.randomUUID(), GameResult.Player.guest(), game, game, "CLASSIC", score,
                1, 0, outcome, Duration.ofMinutes(minutes), Instant.now());
    }

    @Test
    void totalsOneGame() {
        var runs = List.of(
                run("snake", 40, Outcome.DEFEAT, 3),
                run("snake", 100, Outcome.TIMEOUT, 2),
                run("snake", 999, Outcome.ABANDONED, 5),   // counts as played, not toward scores
                run("blackjack", 5000, Outcome.VICTORY, 10));
        RunStats snake = RunStats.of(runs, "snake");
        assertEquals(3, snake.gamesPlayed());
        assertEquals(100, snake.bestScore().getAsLong());
        assertEquals(70.0, snake.averageScore().getAsDouble(), 0.001);
        assertEquals(2, snake.scoredRuns());
        assertEquals(Duration.ofMinutes(10), snake.playtime());

        RunStats blackjack = RunStats.of(runs, "blackjack");
        assertEquals(1, blackjack.gamesPlayed());
        assertEquals(5000, blackjack.bestScore().getAsLong());
    }

    @Test
    void aGameWithNoRunsIsEmpty() {
        RunStats none = RunStats.of(List.of(run("snake", 40, Outcome.DEFEAT, 3)), "pong");
        assertEquals(0, none.gamesPlayed());
        assertTrue(none.bestScore().isEmpty());
        assertTrue(none.averageScore().isEmpty());
        assertEquals(Duration.ZERO, none.playtime());
    }
}
