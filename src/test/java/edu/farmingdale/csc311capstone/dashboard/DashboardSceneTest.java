package edu.farmingdale.csc311capstone.dashboard;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.farmingdale.csc311capstone.HelloApplication;
import javafx.beans.Observable;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Control;
import javafx.scene.media.Media;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Uses the desktop JavaFX toolkit with an undisplayed stage. */
class DashboardSceneTest {
    private static final String ARCADE_MODULE = "edu.farmingdale.csc311capstone";
    @TempDir Path directory;

    @Test
    void allScreensInteractionsAndGameRoundTrips() throws Exception {
        Path log = directory.resolve("scene-probe.log");
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String cp =
                System.getProperty(
                        "surefire.test.class.path", System.getProperty("java.class.path"));
        var modulePath = new ArrayList<String>();
        for (Class<?> type : List.of(HelloApplication.class, Observable.class, Scene.class,
                Control.class, FXMLLoader.class, Media.class, ObjectMapper.class, JsonFactory.class, JsonProperty.class)) {
            modulePath.add(location(type));
        }
        var command = new ArrayList<>(List.of(java, "--enable-native-access=javafx.graphics,javafx.media",
                "-Duser.home=" + directory,
                "-Djava.util.prefs.PreferencesFactory=" + InMemoryPreferencesFactory.class.getName()));
        String screenshots = System.getProperty("arcade.screenshots");
        if (screenshots != null) command.add("-Darcade.screenshots=" + screenshots);
        command.addAll(List.of("--module-path", String.join(File.pathSeparator, modulePath),
                "--patch-module", ARCADE_MODULE + "=" + location(DashboardSceneProbe.class),
                "-cp", cp,
                "-m", ARCADE_MODULE + "/" + DashboardSceneProbe.class.getName()));
        Process process = new ProcessBuilder(command)
                        .redirectErrorStream(true)
                        .redirectOutput(log.toFile())
                        .start();
        try {
            assertTrue(process.waitFor(45, TimeUnit.SECONDS),
                    () -> "JavaFX probe timed out:\n" + readLog(log));
            assertEquals(0, process.exitValue(), () -> readLog(log));
            String report = readLog(log);
            assertFalse(report.lines().anyMatch(line -> line.contains("arcade-theme.css")
                    && (line.contains("CSS Error") || line.contains("WARNING"))), () -> report);
            String summary = report.lines().filter(line -> line.startsWith("SCENE PROBE PASSED"))
                    .findFirst().orElse("");
            assertFalse(summary.isEmpty(), () -> report);
            System.out.println(summary);
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly();
                process.waitFor(5, TimeUnit.SECONDS);
            }
        }
    }

    private static String location(Class<?> type) throws java.net.URISyntaxException {
        return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
    }

    private static String readLog(Path log) {
        try {
            return Files.readString(log);
        } catch (java.io.IOException e) {
            return e.toString();
        }
    }
}
