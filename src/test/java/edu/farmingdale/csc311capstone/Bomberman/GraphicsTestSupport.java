package edu.farmingdale.csc311capstone.Bomberman;
import javafx.application.Platform;
final class GraphicsTestSupport {
    private static boolean started;
    static synchronized void initialize() {
        if (!started) {
            Platform.startup(() -> {});
            started = true;
        }
    }
}
