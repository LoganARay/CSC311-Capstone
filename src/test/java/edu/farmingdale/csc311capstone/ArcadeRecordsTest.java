package edu.farmingdale.csc311capstone;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;

class ArcadeRecordsTest {
    @TempDir Path directory;
    @Test void savesBestScoreAndFastestTimeAndKeepsModesSeparate() throws Exception {
        String previous = System.getProperty("user.home");
        System.setProperty("user.home", directory.toString());
        try {
            ArcadeRecords.record("test-story", 500, 45).get(3, TimeUnit.SECONDS);
            ArcadeRecords.record("test-story", 200, 30).get(3, TimeUnit.SECONDS);
            ArcadeRecords.record("test-rush", 900, 60).get(3, TimeUnit.SECONDS);
            Properties saved = new Properties();
            try (var input = Files.newInputStream(directory.resolve(".csc311-arcade/records.properties"))) {
                saved.load(input);
            }
            assertEquals("500", saved.getProperty("test-story.score"));
            assertEquals("30.00s", saved.getProperty("test-story.time"));
            assertEquals("900", saved.getProperty("test-rush.score"));
            assertTrue(ArcadeRecords.summary("test-story").contains("500"));
        } finally {
            System.setProperty("user.home", previous);
        }
    }
}
