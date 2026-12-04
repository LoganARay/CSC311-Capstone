package edu.farmingdale.csc311capstone.SpaceInvaders.extermination;

import java.util.ArrayList;
import java.util.List;

import static edu.farmingdale.csc311capstone.SpaceInvaders.extermination.Extermination.*;

/**
 * The Extermination scoreboard: the best runs, highest score first, each with a 3-letter name and
 * how far the run got. Kept between plays in scoreboard.properties in the game's save folder.
 */
public final class Scoreboard {
    /** One line of the scoreboard. levelReached is the level the run ended on; RUN_LEVELS + 1 means it cleared them all. */
    public record Entry(String name, long score, int levelReached) { }

    private final SaveFile store;
    private final List<Entry> entries = new ArrayList<>();

    /** The saved scoreboard. */
    public Scoreboard() {
        this(SaveFile.FOLDER.resolve("scoreboard.properties"));
    }

    /** A scoreboard kept in the given file (tests use their own). */
    public Scoreboard(java.nio.file.Path file) {
        this.store = new SaveFile(file);
        for (int i = 0; i < SCOREBOARD_SIZE; i++) {
            String name = store.get("name" + i);
            if (name != null) {
                try {
                    entries.add(new Entry(name, Long.parseLong(store.get("score" + i)), Integer.parseInt(store.get("level" + i))));
                } catch (NumberFormatException | NullPointerException e) {
                    // a damaged line is skipped
                }
            }
        }
        entries.sort((x, y) -> Long.compare(y.score(), x.score()));
    }

    public List<Entry> getEntries() {
        return java.util.Collections.unmodifiableList(entries);
    }

    /** True when a run with this score gets on the board. */
    public boolean qualifies(long score) {
        return score > 0 && (entries.size() < SCOREBOARD_SIZE || score > entries.get(entries.size() - 1).score());
    }

    /** Adds a run, keeps the board sorted and its size, saves it, and returns the run's place (from 0), or -1 if it didn't make it. */
    public int add(String name, long score, int levelReached) {
        if (!qualifies(score)) {
            return -1;
        }
        int place = 0;
        while (place < entries.size() && entries.get(place).score() >= score) {
            place++; // a tie goes below the run that got there first, like the arcade
        }
        entries.add(place, new Entry(name, score, levelReached));
        while (entries.size() > SCOREBOARD_SIZE) {
            entries.remove(entries.size() - 1);
        }
        for (int i = 0; i < entries.size(); i++) {
            store.put("name" + i, entries.get(i).name());
            store.put("score" + i, String.valueOf(entries.get(i).score()));
            store.put("level" + i, String.valueOf(entries.get(i).levelReached()));
        }
        store.save();
        return place;
    }
}
