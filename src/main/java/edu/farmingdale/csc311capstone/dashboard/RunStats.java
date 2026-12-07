package edu.farmingdale.csc311capstone.dashboard;

import edu.farmingdale.csc311capstone.GameResult;

import java.time.Duration;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalLong;

/**
 * Totals for one game from the runs saved on this computer, for the Statistics tab's
 * individual-game boxes. Abandoned runs count as played (and their time counts), but their
 * scores don't count toward the best or the average.
 */
public record RunStats(int gamesPlayed, OptionalLong bestScore, OptionalDouble averageScore,
                       int scoredRuns, Duration playtime) {

    public static RunStats of(List<GameResult> runs, String gameId) {
        List<GameResult> mine = runs.stream().filter(r -> r.gameId().equals(gameId)).toList();
        List<GameResult> scored = mine.stream().filter(GameResult::eligibleScore).toList();
        Duration time = mine.stream().map(GameResult::duration).reduce(Duration.ZERO, Duration::plus);
        return new RunStats(mine.size(),
                scored.stream().mapToLong(GameResult::finalScore).max(),
                scored.stream().mapToLong(GameResult::finalScore).average(),
                scored.size(), time);
    }
}
