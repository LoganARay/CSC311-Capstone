package edu.farmingdale.csc311capstone.dashboard;

import edu.farmingdale.csc311capstone.Database.HighScores.ArcadeMode;
import edu.farmingdale.csc311capstone.GameResult;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DashboardActivityTest {
    @Test
    void summariesCountRunsAndTimeWithoutCombiningIncompatibleScores() {
        var runs = List.of(run(ArcadeMode.PAC_CLASSIC, 1100, 80, 10),
                run(ArcadeMode.PAC_SPEED_UP, 3200, 75, 20), run(ArcadeMode.PONG_EASY, 7, 92, 30));

        assertEquals(Map.of("Pac-Man", 2L, "Pong", 1L), DashboardActivity.plays(runs));
        assertEquals("Pac-Man", DashboardActivity.mostPlayed(runs));
        assertEquals(Duration.ofSeconds(247), DashboardActivity.playtime(runs));
        assertEquals(List.of(runs.get(1), runs.get(2)), StatisticsController.filter(runs, null, Instant.ofEpochSecond(20)));
        assertEquals(List.of(runs.get(1)), StatisticsController.filter(runs, ArcadeMode.PAC_SPEED_UP, Instant.ofEpochSecond(20)));
        assertEquals(3, runs.getFirst().toDashboardMatch().highestLevel());
        assertEquals(2, runs.getFirst().toDashboardMatch().completedLevels());
    }

    @Test
    void abandonedRunsKeepTheirHistoryAndPlaytimeButDoNotSkewScores() {
        var snake = run(ArcadeMode.SNAKE_CLASSIC, 40, 80, 10);
        var abandoned = new GameResult(UUID.randomUUID(), snake.player(), snake.gameId(), snake.gameName(),
                snake.mode(), 500, 1, 0, GameResult.Outcome.ABANDONED, Duration.ofSeconds(30), Instant.EPOCH);
        var blackjack = run(ArcadeMode.BLACKJACK_CLASSIC, 625, 90, 20);
        var runs = List.of(snake, abandoned, blackjack);
        var snakeHistory = StatisticsController.filter(runs, ArcadeMode.SNAKE_CLASSIC, Instant.MIN);

        assertEquals(List.of(snake, abandoned), snakeHistory);
        assertEquals(Duration.ofSeconds(110), DashboardActivity.playtime(snakeHistory));
        assertEquals(List.of(snake), StatisticsController.scoredRuns(snakeHistory, false));
        assertEquals(List.of(blackjack), StatisticsController.scoredRuns(
                StatisticsController.filter(runs, ArcadeMode.BLACKJACK_CLASSIC, Instant.MIN), false));
    }

    private static GameResult run(ArcadeMode mode, long score, long seconds, long epochSecond) {
        return new GameResult(UUID.randomUUID(), GameResult.Player.guest(), mode.gameId(),
                GameCatalog.byId(mode.gameId()).title(), mode.mode(), score, 3, 2,
                GameResult.Outcome.VICTORY, Duration.ofSeconds(seconds), Instant.ofEpochSecond(epochSecond));
    }
}
