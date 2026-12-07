package edu.farmingdale.csc311capstone;

import edu.farmingdale.csc311capstone.Database.ArcadeApi;

/** Per-cabinet activation bound to the authenticated arcade session. */
public final class DeveloperAccess {
    private static long sessionVersion;
    private long enabledIn = -1;

    static void resetSession() { sessionVersion++; }

    public boolean authorized() {
        return ArcadeApi.developer(ArcadeRecords.currentPlayer());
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
