package edu.farmingdale.csc311capstone.dashboard;

import edu.farmingdale.csc311capstone.ArcadeRecords;
import edu.farmingdale.csc311capstone.Database.HighScores;
import edu.farmingdale.csc311capstone.GameResult;
import javafx.application.Platform;

import java.util.List;
import java.util.Map;

public abstract class PageController {
    protected ArcadeShellController shell;

    public final void attach(ArcadeShellController shell) {
        this.shell = shell;
        onShown();
    }

    protected abstract void onShown();

    private long accountRequest;

    protected void loadActivity() {
        long request = ++accountRequest;
        var player = ArcadeRecords.currentPlayer();
        boolean guest = player.identity() == GameResult.Identity.GUEST;
        boolean verified = player.identity() == GameResult.Identity.VERIFIED;
        showHistory(List.of(), verified ? "Loading online history…" : guest
                ? "Loading history on this device…" : "Account identity unavailable.");
        showRecords(Map.of(), verified ? "Loading online records…" : "Sign in to view online records.");
        if (verified || guest) {
            var history = ArcadeRecords.dashboardResults(player);
            history.whenComplete((runs, failure) -> Platform.runLater(() -> {
                if (request != accountRequest || player != ArcadeRecords.currentPlayer()) return;
                showHistory(failure == null ? runs : List.of(), failure != null
                        ? (guest ? "History unavailable on this device." : "Online history unavailable. Completed runs are kept on this device.")
                        : (guest ? "Guest history on this device" : "Online history"));
            }));
            if (verified) {
                history.handle((runs, failure) -> null).thenCompose(ignored -> HighScores.personalRecords(player))
                        .whenComplete((records, failure) -> Platform.runLater(() -> {
                            if (request != accountRequest || player != ArcadeRecords.currentPlayer()) return;
                            showRecords(failure == null ? records : Map.of(), failure == null
                                    ? "Online personal bests" : "Online records unavailable.");
                        }));
            }
        }
    }

    protected void showHistory(List<GameResult> runs, String status) {}
    protected void showRecords(Map<HighScores.ArcadeMode, Integer> records, String status) {}

    public void onHidden() { accountRequest++; }
}
