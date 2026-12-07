package edu.farmingdale.csc311capstone;

import edu.farmingdale.csc311capstone.Database.DatabaseConnect;

/** Per-cabinet activation bound to the authenticated arcade session. */
public final class DeveloperAccess {
    private static final String ACCOUNT = "JaskaranBhogal";
    private static long sessionVersion;
    private long enabledIn = -1;

    static void resetSession() { sessionVersion++; }

    static boolean matches(GameResult.Player player, String configuredId) {
        return configuredId != null && player.identity() == GameResult.Identity.VERIFIED
                && ACCOUNT.equals(player.username()) && configuredId.strip().equals(player.playerId());
    }

    public boolean authorized() {
        var player = ArcadeRecords.currentPlayer();
        String id = System.getProperty("csc311.developer.playerId", System.getenv("CSC311_DEVELOPER_PLAYER_ID"));
        return DatabaseConnect.isVerifiedSession(player) && matches(player, id);
    }

    public boolean active() { return enabledIn == sessionVersion && authorized(); }

    public void enable(ArcadeRun run) {
        if (!authorized()) return;
        enabledIn = sessionVersion;
        if (run != null) run.markAssisted();
    }

    public void disable() {
        if (authorized()) enabledIn = -1;
    }

    public void begin(ArcadeRun run) {
        if (active()) run.markAssisted();
    }
}
