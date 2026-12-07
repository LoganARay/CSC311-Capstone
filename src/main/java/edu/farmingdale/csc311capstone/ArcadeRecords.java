package edu.farmingdale.csc311capstone;

import edu.farmingdale.csc311capstone.Database.HighScores;
import edu.farmingdale.csc311capstone.Database.ArcadeApi;

import java.nio.file.*;
import java.nio.channels.FileChannel;
import java.io.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

public final class ArcadeRecords {
    private static final Path DIRECTORY = Path.of(System.getProperty("csc311.records.directory",
            Path.of(System.getProperty("user.home"), ".csc311-arcade").toString()));
    private static final ExecutorService WORKER = new ThreadPoolExecutor(0, 1, 1, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(), runnable -> new Thread(runnable, "arcade-records"));
    private static final Map<String, String> LEGACY = new ConcurrentHashMap<>();
    private static final AtomicReference<GameResult.Player> PLAYER = new AtomicReference<>(GameResult.Player.guest());
    private static final Map<GameResult.Player, Set<CompletableFuture<SavedScore>>> PENDING_UPLOADS =
            new IdentityHashMap<>();
    private static volatile List<GameResult> cached = List.of();
    private static volatile String error = "";
    private static ResultStore store = new LocalStore(DIRECTORY);

    /** Device-local history and durable recovery of completed runs. */
    public interface ResultStore {
        void save(GameResult result) throws IOException;
        List<GameResult> load() throws IOException;
    }
    public record Summary(OptionalLong highScore, Optional<Duration> completionTime, int highestLevel, int runs) {}

    private static final CompletableFuture<Void> READY = CompletableFuture.runAsync(() -> {
        try {
            Path file = DIRECTORY.resolve("records.properties");
            if (Files.exists(file)) {
                Properties properties = read(file);
                for (String key : properties.stringPropertyNames()) LEGACY.put(key, properties.getProperty(key));
            }
            cached = List.copyOf(store.load());
        } catch (IOException | IllegalArgumentException failure) {
            error = "Records unavailable";
            throw new CompletionException(failure);
        }
    }, WORKER);

    private ArcadeRecords() {}
    public static CompletableFuture<Void> ready() { return READY; }
    public static String error() { return error; }
    public static GameResult.Player currentPlayer() { return PLAYER.get(); }
    public static void usePlayer(GameResult.Player player) { DeveloperAccess.resetSession(); PLAYER.set(Objects.requireNonNull(player)); }

    public static CompletableFuture<Void> useStore(ResultStore replacement) {
        Objects.requireNonNull(replacement);
        return CompletableFuture.runAsync(() -> {
            try {
                List<GameResult> loaded = List.copyOf(replacement.load());
                store = replacement; cached = loaded; error = "";
            } catch (IOException | RuntimeException failure) {
                error = "Records unavailable";
                throw new CompletionException(failure);
            }
        }, WORKER);
    }

    public static CompletableFuture<Void> save(GameResult result) {
        Objects.requireNonNull(result);
        return CompletableFuture.runAsync(() -> saveLocally(result), WORKER);
    }

    private static void saveLocally(GameResult result) {
        try {
            store.save(result);
            cached = List.copyOf(store.load());
            error = "";
        } catch (IOException | RuntimeException failure) {
            error = "Result could not be saved. Retry when storage is available.";
            throw new CompletionException(failure);
        }
    }

    public record SavedScore(OptionalInt onlineBest) {}

    /** Distinguishes a failed online sync from a successful local run save. */
    public static final class OnlineScoreException extends RuntimeException {
        private OnlineScoreException(Throwable cause) { super("Online result could not be synchronized", cause); }
    }

    public static CompletableFuture<SavedScore> saveScore(GameResult result) {
        if (result.player().identity() != GameResult.Identity.VERIFIED || !result.eligibleScore()) {
            return save(result).thenApply(ignored -> new SavedScore(OptionalInt.empty()));
        }

        var mode = HighScores.ArcadeMode.forRun(result.gameId(), result.mode());
        synchronized (PENDING_UPLOADS) {
            var upload = save(result).thenCompose(ignored -> HighScores.submit(result, mode)
                    .handle((best, failure) -> {
                        if (failure != null) throw new OnlineScoreException(failure instanceof CompletionException
                                && failure.getCause() != null ? failure.getCause() : failure);
                        return new SavedScore(OptionalInt.of(best));
                    }));
            var pending = PENDING_UPLOADS.computeIfAbsent(result.player(), ignored -> new HashSet<>());
            pending.add(upload);
            upload.whenComplete((saved, failure) -> {
                synchronized (PENDING_UPLOADS) {
                    pending.remove(upload);
                    if (pending.isEmpty()) PENDING_UPLOADS.remove(result.player());
                }
            });
            return upload;
        }
    }

    public static boolean onlineSaveFailed(Throwable failure) {
        return (failure instanceof CompletionException ? failure.getCause() : failure) instanceof OnlineScoreException;
    }

    public static CompletableFuture<List<GameResult>> results(GameResult.Player player) {
        Objects.requireNonNull(player);
        return CompletableFuture.supplyAsync(() -> {
            try {
                cached = List.copyOf(store.load()); error = "";
                return cached.stream().filter(r -> r.player().sameOwner(player))
                        .sorted(Comparator.comparing(GameResult::completedAt).reversed()).toList();
            } catch (IOException | RuntimeException failure) {
                error = "Records unavailable";
                throw new CompletionException(failure);
            }
        }, WORKER);
    }

    public static CompletableFuture<Void> afterPendingSaves(GameResult.Player player) {
        synchronized (PENDING_UPLOADS) {
            var pending = PENDING_UPLOADS.getOrDefault(player, Set.of());
            return CompletableFuture.allOf(pending.toArray(CompletableFuture<?>[]::new))
                    .handle((saved, failure) -> null);
        }
    }

    public static CompletableFuture<List<GameResult>> dashboardResults(GameResult.Player player) {
        if (player.identity() != GameResult.Identity.VERIFIED) return results(player);
        return afterPendingSaves(player).thenCompose(ignored -> results(player)).thenApplyAsync(local -> {
            List<GameResult> remote = HighScores.history(player).join();
            if (local.isEmpty()) return remote;
            Set<UUID> uploaded = new HashSet<>();
            remote.forEach(result -> uploaded.add(result.runId()));
            boolean changed = false;
            for (GameResult result : local) {
                if (!result.eligibleScore() || uploaded.contains(result.runId())) continue;
                var mode = HighScores.ArcadeMode.forGame(result.gameId()).stream()
                        .filter(candidate -> candidate.mode().equals(result.mode())).findFirst();
                if (mode.isEmpty()) continue;
                try {
                    var retry = new GameResult(result.runId(), player, result.gameId(), result.gameName(), result.mode(),
                            result.finalScore(), result.highestLevel(), result.completedLevels(), result.outcome(),
                            result.duration(), result.completedAt(), result.metrics());
                    HighScores.submit(retry, mode.get()).join();
                    changed = true;
                } catch (CompletionException failure) {
                    error = "Some runs are awaiting online sync";
                    int status = ArcadeApi.status(failure);
                    if (status == 0 || status == 401 || status == 429 || status >= 500) break;
                }
            }
            List<GameResult> hosted = changed ? HighScores.history(player).join() : remote;
            // Azure records completed runs. Abandoned runs remain on this device under the same account.
            Map<UUID, GameResult> activity = new HashMap<>();
            hosted.forEach(result -> activity.put(result.runId(), result));
            local.stream().filter(result -> result.outcome() == GameResult.Outcome.ABANDONED)
                    .forEach(result -> activity.putIfAbsent(result.runId(), result));
            return activity.values().stream()
                    .sorted(Comparator.comparing(GameResult::completedAt).reversed().thenComparing(GameResult::runId))
                    .toList();
        });
    }

    public static Summary summary(GameResult.Player player, String gameId, String mode) {
        List<GameResult> runs = cached.stream().filter(r -> r.player().sameOwner(player)
                && r.gameId().equals(gameId) && r.mode().equals(mode)).toList();
        boolean winsOnly = HighScores.ArcadeMode.forGame(gameId).stream()
                .anyMatch(candidate -> candidate.mode().equals(mode) && candidate.requiresVictory());
        var recordRuns = runs.stream().filter(GameResult::eligibleScore)
                .filter(run -> !winsOnly || run.outcome() == GameResult.Outcome.VICTORY);
        return new Summary(recordRuns.mapToLong(GameResult::finalScore).max(),
                runs.stream().filter(GameResult::eligibleCompletionTime).map(GameResult::duration).min(Duration::compareTo),
                runs.stream().mapToInt(GameResult::highestLevel).max().orElse(0), runs.size());
    }

    public static OptionalLong legacyScore(String key) {
        try {
            String value=LEGACY.get(key+".score");
            if(value==null) return OptionalLong.empty();
            long score=Long.parseLong(value);
            return score<0?OptionalLong.empty():OptionalLong.of(score);
        } catch(NumberFormatException invalid) { return OptionalLong.empty(); }
    }

    /** Old account-less aggregates stay separate; they are never assigned to a signed-in player. */
    public static String summary(String key) {
        return "Best score " + LEGACY.getOrDefault(key + ".score", "—")
                + " • Best time " + LEGACY.getOrDefault(key + ".time", "—");
    }

    /** Compatibility for earlier callers only. New games submit complete GameResults. */
    public static CompletableFuture<Void> record(String key, int score, double seconds) {
        return CompletableFuture.runAsync(() -> {
            try {
                Files.createDirectories(DIRECTORY);
                Path file = DIRECTORY.resolve("records.properties");
                try (FileChannel channel = FileChannel.open(DIRECTORY.resolve("legacy.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                     var lock = channel.lock()) {
                    Properties properties = Files.exists(file) ? read(file) : new Properties();
                    int best = Integer.parseInt(properties.getProperty(key + ".score", "0"));
                    double fastest = Double.parseDouble(properties.getProperty(key + ".time", "Infinity").replace("s", ""));
                    properties.setProperty(key + ".score", Integer.toString(Math.max(score, best)));
                    properties.setProperty(key + ".time", String.format(Locale.ROOT, "%.2fs", Math.min(seconds, fastest)));
                    write(file, properties);
                    for (String name : properties.stringPropertyNames()) LEGACY.put(name, properties.getProperty(name));
                }
            } catch (IOException | RuntimeException failure) {
                error = "Records could not be saved";
                throw new CompletionException(failure);
            }
        }, WORKER);
    }

    private static Properties read(Path file) throws IOException {
        Properties properties = new Properties();
        try (var input = Files.newInputStream(file)) { properties.load(input); }
        return properties;
    }
    private static void write(Path file, Properties properties) throws IOException {
        Path temporary = Files.createTempFile(file.getParent(), "records-", ".tmp");
        try {
            try (var output = Files.newOutputStream(temporary)) { properties.store(output, "Arcade records"); }
            try { Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException unsupported) { Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temporary); }
    }

    private static final class LocalStore implements ResultStore {
        private final Path directory, file;
        LocalStore(Path directory) { this.directory = directory; file = directory.resolve("results.properties"); }
        @Override public List<GameResult> load() throws IOException {
            return Files.exists(file) ? decode(read(file)) : List.of();
        }
        @Override public void save(GameResult result) throws IOException {
            Files.createDirectories(directory);
            try (FileChannel channel = FileChannel.open(directory.resolve("results.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                 var lock = channel.lock()) {
                Properties properties = Files.exists(file) ? read(file) : new Properties();
                List<GameResult> existing = decode(properties);
                for (var previous : existing) if (previous.runId().equals(result.runId())) {
                    if (!previous.equals(result)) throw new IOException("Run ID already belongs to a different result");
                    return;
                }
                String k = "run." + result.runId() + ".";
                properties.setProperty("format.version", "1");
                properties.setProperty(k + "identity", result.player().identity().name());
                if (result.playerId() != null) properties.setProperty(k + "playerId", result.playerId());
                if (result.player().username() != null) properties.setProperty(k + "username", result.player().username());
                properties.setProperty(k + "gameId", result.gameId());
                properties.setProperty(k + "gameName", result.gameName());
                properties.setProperty(k + "mode", result.mode());
                properties.setProperty(k + "score", Long.toString(result.finalScore()));
                properties.setProperty(k + "highestLevel", Integer.toString(result.highestLevel()));
                properties.setProperty(k + "completedLevels", Integer.toString(result.completedLevels()));
                properties.setProperty(k + "outcome", result.outcome().name());
                properties.setProperty(k + "duration", result.duration().toString());
                properties.setProperty(k + "completedAt", result.completedAt().toString());
                properties.setProperty(k + "metrics", result.metricsJson());
                write(file, properties);
            }
        }
        private static List<GameResult> decode(Properties properties) throws IOException {
            try {
                if (!properties.isEmpty() && !"1".equals(properties.getProperty("format.version")))
                    throw new IllegalArgumentException("Unsupported records format");
                Set<String> ids = new HashSet<>();
                for (String key : properties.stringPropertyNames()) if (key.startsWith("run.")) {
                    int end = key.indexOf('.', 4); if (end < 0) throw new IllegalArgumentException("Invalid run key");
                    ids.add(key.substring(4, end));
                }
                List<GameResult> runs = new ArrayList<>();
                for (String id : ids) {
                    String k = "run." + id + ".";
                    var player = new GameResult.Player(GameResult.Identity.valueOf(properties.getProperty(k + "identity")),
                            properties.getProperty(k + "playerId"), properties.getProperty(k + "username"));
                    runs.add(new GameResult(UUID.fromString(id), player, properties.getProperty(k + "gameId"),
                            properties.getProperty(k + "gameName"), properties.getProperty(k + "mode"),
                            Long.parseLong(properties.getProperty(k + "score")), Integer.parseInt(properties.getProperty(k + "highestLevel")),
                            Integer.parseInt(properties.getProperty(k + "completedLevels")), GameResult.Outcome.valueOf(properties.getProperty(k + "outcome")),
                            Duration.parse(properties.getProperty(k + "duration")), Instant.parse(properties.getProperty(k + "completedAt")), GameResult.readMetrics(properties.getProperty(k + "metrics"))));
                }
                return List.copyOf(runs);
            } catch (RuntimeException invalid) { throw new IOException("Invalid saved game results; existing file was preserved", invalid); }
        }
    }
}
