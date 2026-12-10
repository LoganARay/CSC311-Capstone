package edu.farmingdale.csc311capstone;

import javafx.scene.media.Media;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

/** Provides file URLs for packaged media that the native JavaFX players open asynchronously. */
public final class MediaFiles {
    private static final Map<String, Path> FILES = new HashMap<>();

    private MediaFiles() {}

    public static Media open(URL resource) {
        return switch (resource.getProtocol()) {
            case "jar", "jrt" -> new Media(localFile(resource).toUri().toString());
            default -> new Media(resource.toExternalForm());
        };
    }

    private static synchronized Path localFile(URL resource) {
        return FILES.computeIfAbsent(resource.toExternalForm(), ignored -> copy(resource));
    }

    private static Path copy(URL resource) {
        String name = resource.getPath();
        String extension = name.substring(name.lastIndexOf('.') + 1);
        try (var input = resource.openStream()) {
            Path file = Files.createTempFile("arcade-media-", "." + extension);
            file.toFile().deleteOnExit();
            Files.copy(input, file, StandardCopyOption.REPLACE_EXISTING);
            return file;
        } catch (IOException error) {
            throw new UncheckedIOException("Unable to prepare packaged media", error);
        }
    }
}
