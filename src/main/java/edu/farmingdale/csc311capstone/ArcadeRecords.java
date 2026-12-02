package edu.farmingdale.csc311capstone;

import java.nio.file.*;
import java.io.*;
import java.util.Properties;
import java.util.concurrent.*;

public final class ArcadeRecords {
    private static final ConcurrentMap<String,String> RECORDS = new ConcurrentHashMap<>();
    private static final Path FILE = Path.of(System.getProperty("user.home"), ".csc311-arcade", "records.properties");
    private static final ExecutorService WORKER = new ThreadPoolExecutor(0, 1, 1, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(), runnable -> new Thread(runnable, "arcade-records"));
    private static volatile String error = "";

    static {
        WORKER.execute(() -> {
            if (!Files.exists(FILE)) return;
            Properties stored = new Properties();
            try (var input = Files.newInputStream(FILE)) {
                stored.load(input);
                for (String key : stored.stringPropertyNames()) RECORDS.put(key, stored.getProperty(key));
            } catch (IOException | IllegalArgumentException exception) {
                error = "Records unavailable";
            }
        });
    }

    private ArcadeRecords() {}

    public static String summary(String key) {
        if (!error.isEmpty()) return error;
        return "Best score " + RECORDS.getOrDefault(key + ".score", "—")
                + " • Best time " + RECORDS.getOrDefault(key + ".time", "—");
    }

    public static CompletableFuture<Void> record(String key, int score, double seconds) {
        return CompletableFuture.runAsync(() -> {
            try {
                int best = Integer.parseInt(RECORDS.getOrDefault(key + ".score", "0"));
                double fastest = Double.parseDouble(RECORDS.getOrDefault(key + ".time", "Infinity").replace("s", ""));
                RECORDS.put(key + ".score", Integer.toString(Math.max(score, best)));
                RECORDS.put(key + ".time", String.format(java.util.Locale.ROOT, "%.2fs", Math.min(seconds, fastest)));
                Properties stored = new Properties();
                stored.putAll(RECORDS);
                Files.createDirectories(FILE.getParent());
                Path temporary = Files.createTempFile(FILE.getParent(), "records-", ".tmp");
                try {
                    try (var output = Files.newOutputStream(temporary)) {
                        stored.store(output, "Arcade personal bests");
                    }
                    try {
                        Files.move(temporary, FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                    } catch (AtomicMoveNotSupportedException exception) {
                        Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING);
                    }
                } finally {
                    Files.deleteIfExists(temporary);
                }
                error = "";
            } catch (IOException | IllegalArgumentException exception) {
                error = "Records could not be saved";
            }
        }, WORKER);
    }
}
