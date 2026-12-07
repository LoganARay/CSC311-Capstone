package edu.farmingdale.csc311capstone.Database;

import edu.farmingdale.csc311capstone.ArcadeRecords;
import edu.farmingdale.csc311capstone.GameResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ScorePersistenceTest {
    @TempDir Path directory;

    @Test
    void guestAndUnsyncedAccountRunsRemainSeparateAfterRestart() throws Exception {
        runProcess("save");
        runProcess("reopen");
    }

    private void runProcess(String action) throws Exception {
        Path log = directory.resolve(action + ".log");
        Path java = Path.of(System.getProperty("java.home"), "bin", "java");
        String classpath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        Process process = new ProcessBuilder(java.toString(),
                "-Dcsc311.records.directory=" + directory.resolve("records"),
                "-cp", classpath, Probe.class.getName(), action)
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue(process.waitFor(20, TimeUnit.SECONDS), "Records subprocess timed out");
            assertEquals(0, process.exitValue(), Files.readString(log));
        } finally {
            if (process.isAlive()) process.destroyForcibly().waitFor(5, TimeUnit.SECONDS);
        }
    }

    public static final class Probe {
        private static final GameResult.Player GUEST = GameResult.Player.guest();
        private static final GameResult.Player ALICE = new GameResult.Player(GameResult.Identity.VERIFIED, "7", "alice");
        private static final GameResult.Player BOB = new GameResult.Player(GameResult.Identity.VERIFIED, "9", "bob");

        public static void main(String[] args) {
            var connectionAttempts = new AtomicInteger();
            HighScores.useConnections(() -> {
                connectionAttempts.incrementAndGet();
                throw new SQLException("Simulated offline Azure");
            });
            var guestRun = run(1, GUEST, "breakout", "POWER_UP", 125);
            var verifiedRun = run(2, ALICE, "bomberman", "STORY", 300);
            if ("save".equals(args[0])) {
                assertTrue(ArcadeRecords.saveScore(guestRun).join().onlineBest().isEmpty());
                assertEquals(0, connectionAttempts.get(), "Guests must never open JDBC");

                ArcadeRecords.usePlayer(ALICE);
                ArcadeRecords.usePlayer(BOB);
                for (int attempts = 0; attempts < 2; attempts++) {
                    var failure = assertThrows(CompletionException.class,
                            () -> ArcadeRecords.saveScore(verifiedRun).join());
                    assertTrue(ArcadeRecords.onlineSaveFailed(failure));
                }
                assertEquals(2, connectionAttempts.get(), "Only the verified score attempted SQL");
            } else {
                assertEquals("reopen", args[0]);
                assertEquals(GUEST, ArcadeRecords.currentPlayer());
            }
            assertEquals(List.of(guestRun), ArcadeRecords.results(GUEST).join());
            assertEquals(List.of(verifiedRun), ArcadeRecords.results(ALICE).join());
            assertTrue(ArcadeRecords.results(BOB).join().isEmpty());
            assertEquals(125, ArcadeRecords.summary(GUEST, "breakout", "POWER_UP").highScore().orElseThrow());
            assertEquals(300, ArcadeRecords.summary(ALICE, "bomberman", "STORY").highScore().orElseThrow());
            if ("reopen".equals(args[0])) assertEquals(0, connectionAttempts.get(), "Restart must not replay old runs");
        }

        private static GameResult run(int id, GameResult.Player player, String game, String mode, int score) {
            return new GameResult(new UUID(0, id), player, game, game, mode, score, 1, 0,
                    GameResult.Outcome.DEFEAT, Duration.ofSeconds(15), Instant.EPOCH);
        }
    }
}
