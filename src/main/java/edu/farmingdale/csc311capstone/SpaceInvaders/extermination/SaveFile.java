package edu.farmingdale.csc311capstone.SpaceInvaders.extermination;

import static edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Extermination.*;

/**
 * A small save file for the game's own data (the scoreboard), kept in a
 * folder in the player's home folder, not in the project. Plain key=value text.
 */
public final class SaveFile {
    /** The folder the game saves to: .spaceinvaders-capstone in the home folder. */
    public static final java.nio.file.Path FOLDER =
            java.nio.file.Path.of(System.getProperty("user.home"), ".spaceinvaders-capstone");
    private final java.nio.file.Path path;
    private final java.util.Properties values = new java.util.Properties();

    /** Reads the file (an empty one if it isn't there yet). */
    public SaveFile(java.nio.file.Path path) {
        this.path = path;
        if (java.nio.file.Files.exists(path)) {
            try (java.io.Reader in = java.nio.file.Files.newBufferedReader(path, java.nio.charset.StandardCharsets.UTF_8)) {
                values.load(in);
            } catch (java.io.IOException e) {
                // Can't read it: start empty
            }
        }
    }

    public String get(String key) {
        return values.getProperty(key);
    }

    public void put(String key, String value) {
        values.setProperty(key, value);
    }

    public void remove(String key) {
        values.remove(key);
    }

    /** Writes the file. False if it couldn't be written (the data still lasts until the app closes). */
    public boolean save() {
        try {
            java.nio.file.Files.createDirectories(path.getParent());
            try (java.io.Writer out = java.nio.file.Files.newBufferedWriter(path, java.nio.charset.StandardCharsets.UTF_8)) {
                values.store(out, "Space Invaders save data");
            }
            return true;
        } catch (java.io.IOException e) {
            return false;
        }
    }
}
