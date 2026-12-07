package edu.farmingdale.csc311capstone.MoleMiner;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

/**
 * Mole Miner's high score table: the 10 best games, highest first, each with a 3-letter name and the round it
 * ended on. Kept on this computer in moleminer-scores.properties in the arcade's save folder (.csc311-arcade in
 * the home folder), so it lasts between plays. If the file can't be read or written, the table still works for
 * this session.
 */
public final class MoleMinerScores {

    public static final int SIZE = 10;

    /** One line of the table. */
    public record Entry(String name, int score, int round) { }

    private final Path file;
    private final List<Entry> entries = new ArrayList<>();

    /** The saved table. */
    public MoleMinerScores() {
        this(Path.of(System.getProperty("user.home"), ".csc311-arcade", "moleminer-scores.properties"));
    }

    /** A table kept in the given file (tests use their own). */
    public MoleMinerScores(Path file) {
        this.file = file;
        Properties saved = new Properties();
        if (Files.exists(file)) {
            try (InputStream in = Files.newInputStream(file)) {
                saved.load(in);
            } catch (IOException e) {
                System.err.println("Couldn't read the Mole Miner high scores: " + e.getMessage());
            }
        }
        for (int i = 0; i < SIZE; i++) {
            String name = saved.getProperty("name" + i);
            if (name != null) {
                try {
                    entries.add(new Entry(cleanName(name), Integer.parseInt(saved.getProperty("score" + i)),
                            Integer.parseInt(saved.getProperty("round" + i))));
                } catch (NumberFormatException e) {
                    // a damaged line is skipped
                }
            }
        }
        entries.sort((a, b) -> Integer.compare(b.score(), a.score()));
    }

    public List<Entry> entries() {
        return Collections.unmodifiableList(entries);
    }

    /** The best score on the table, or 0 when it's empty. */
    public int best() {
        return entries.isEmpty() ? 0 : entries.get(0).score();
    }

    /** True when a game with this score gets on the table. */
    public boolean qualifies(int score) {
        return score > 0 && (entries.size() < SIZE || score > entries.get(entries.size() - 1).score());
    }

    /** Adds a game, saves the table, and returns its place (0 is the top), or -1 if it didn't make it. */
    public int add(String name, int score, int round) {
        if (!qualifies(score)) {
            return -1;
        }
        int place = 0;
        while (place < entries.size() && entries.get(place).score() >= score) {
            place++; // a tie goes below the game that got there first
        }
        entries.add(place, new Entry(cleanName(name), score, round));
        while (entries.size() > SIZE) {
            entries.remove(entries.size() - 1);
        }
        save();
        return place;
    }

    /** Three capital letters (anything else becomes A). */
    private static String cleanName(String name) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            char c = i < name.length() ? Character.toUpperCase(name.charAt(i)) : 'A';
            sb.append(c >= 'A' && c <= 'Z' ? c : 'A');
        }
        return sb.toString();
    }

    private void save() {
        Properties out = new Properties();
        for (int i = 0; i < entries.size(); i++) {
            out.setProperty("name" + i, entries.get(i).name());
            out.setProperty("score" + i, String.valueOf(entries.get(i).score()));
            out.setProperty("round" + i, String.valueOf(entries.get(i).round()));
        }
        try {
            Files.createDirectories(file.getParent());
            // Written to a temporary file first, so a crash mid-save never leaves a broken table
            Path temp = Files.createTempFile(file.getParent(), "moleminer-scores-", ".tmp");
            try (OutputStream os = Files.newOutputStream(temp)) {
                out.store(os, "Mole Miner high scores");
            }
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("Couldn't save the Mole Miner high scores: " + e.getMessage());
        }
    }
}
