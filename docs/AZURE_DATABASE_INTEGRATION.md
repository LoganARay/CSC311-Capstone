# Azure SQL integration for Bomberman and Breakout

## How Java connects

JDBC is Java's standard API for working with relational databases. The Maven project supplies Microsoft's SQL Server JDBC driver. When the arcade calls `DatabaseConnect.connect()`, `DriverManager.getConnection(...)` selects the driver for the SQL Server URL. The driver opens an encrypted connection, validates the server certificate, and authenticates with the existing project configuration.

The sign-in and registration code in `DatabaseConnect` is unchanged. After authentication, it identifies the player from the database primary key. `ArcadeShellController.signIn()` passes that identity to `ArcadeRecords.usePlayer()`. The game captures an immutable `GameResult.Player` when a run starts. If the account changes after that, the saved run still uses the original player. An ambiguous or unresolved account stays local.

## Tables and mode mapping

The read-only Azure inspection found two tables in the `dbo` schema. `dbo.player` has a unique, integer identity primary key named `id` and a `username` column. The following nullable integer columns hold one best score per player and mode. The table has no per-mode completion dates. The column meanings follow the existing column names and their game/mode abbreviations.

| Game | Mode | Column |
|---|---|---|
| Bomberman | Story | `bomb_hs` |
| Bomberman | Time Attack | `bomb_hts` |
| Bomberman | Boss Rush | `bomb_hbr` |
| Breakout | Normal | `break_h` |
| Breakout | Multi-Ball | `break_hmb` |
| Breakout | Time Attack | `break_hta` |
| Breakout | Power-Up | `break_hp` |

The other table, `dbo.HighScores`, contains `id`, `player_name`, `score`, and `created_at`. It has no player foreign key, game, mode, or run ID. The implementation uses `dbo.player` so it can identify the correct account and mode without changing the schema. Full run history is available on the device through the existing local records system.

## From game completion to score display

```mermaid
flowchart TD
    A[Sign in or play as guest] --> B[Capture player and run ID at game start]
    B --> C[Game reaches its existing terminal condition]
    C --> D["Controller submits GameResult to ArcadeRecords.saveScore()"]
    D --> E[Save run by UUID in local results.properties]
    E --> F{Verified account and eligible result?}
    F -->|No| G[Show local save status]
    F -->|Yes| H["HighScores submits best for player ID and mode"]
    H --> I[Azure SQL updates and reads dbo.player]
    I --> J[JavaFX displays best or retry status]
    I --> K[Personal scores and selected-mode leaderboard]
    E --> L[Statistics displays local run history]
```

1. `BombermanController.startMode()` captures the run UUID and player. `settleLevel()` calls `saveResult()` on victory, defeat, or timeout. Clearing an intermediate level only updates the level count.
2. `BreakoutController.startRun()` captures its own UUID and player. `showGameOver()` submits at the terminal result. Endless layout transitions use the same UUID and do not submit a score.
3. Both controllers call `ArcadeRecords.saveScore(result)`. It uses the existing `save(result)` to write the full run locally. A guest, unresolved account, or abandoned result has no Azure submission.
4. For an eligible verified player, `HighScores.submit(result, mode)` uses that captured player's database ID. `HighScores.best(player, mode)` reads a best score from another launch or computer. The leaderboard uses `HighScores.leaderboard(mode)`. It loads the top 20 positive scores for the selected mode, gives equal scores the same rank, and uses player ID to highlight the current account. A dash represents a date the database does not store.
5. The Statistics history table reads `ArcadeRecords.results(player)` and shows this device's runs for the current identity. It cannot reconstruct earlier runs or play durations from an Azure best score.

## SQL used by the application

Example for Bomberman Story. The other modes use the same templates, with the column selected by `HighScores.ArcadeMode`.

```sql
UPDATE dbo.player
SET bomb_hs = ?
WHERE id = ? AND (bomb_hs IS NULL OR bomb_hs < ?);

SELECT bomb_hs FROM dbo.player WHERE id = ?;

SELECT TOP (20) username, bomb_hs, id
FROM dbo.player
WHERE bomb_hs > ?
ORDER BY bomb_hs DESC, id ASC;
```

`raiseBest()` binds all three values using `PreparedStatement.setInt()`. The ranking query binds zero as its score floor. Identifiers cannot be bound as values, so only the seven source-defined mode mappings can supply score columns. User text never supplies an identifier in these queries.

The conditional update preserves the greater score even when two submissions arrive out of order. An identical retry cannot insert a duplicate because the statement updates an existing row by primary key. Locally, `LocalStore.save()` uses a file lock and a run UUID to distinguish a retry from a different run. Local history and the Azure aggregate represent different things and are displayed separately.

## Threads, failures, and shutdown

JavaFX draws and handles input on its application thread. A SQL round trip on that thread would make input and painting wait. `ArcadeRecords` schedules file I/O on its records worker. `HighScores` runs JDBC operations on its shared background worker. A controller updates UI labels through `Platform.runLater()`.

A `SQLException` completes the future exceptionally. If the local run is already saved when the Azure step fails, the result screen says it was saved locally and that the online score is unconfirmed. **Retry Save** submits the same run UUID and score. A missing player row returns a failure for a verified player. The connection, statement, and result set use nested try-with-resources blocks so that all close when a query finishes or throws. The records worker keeps queued saves alive during ordinary application exit. A forced process kill can interrupt an online write. Failed syncs are not automatically replayed on the next launch, and historical local runs are never uploaded in bulk.

## Manual verification

1. Start the arcade with JDK 25 using `bash mvnw javafx:run`. Continue as a guest and complete a short run. The result should say it saved locally, and the run should appear in local Statistics history.
2. With a database-owner-approved test account, sign in and complete a run in a chosen mode. Check the saved result and online best, then select that game and mode in Leaderboards.
3. Restart or sign in on a second computer. The mode's online best should be visible in Bomberman's menu or Breakout's High Scores screen. Only the device with the full saved run shows it in history.
4. Try a lower score or retry an unconfirmed save. The online best should never go down or create a new row. Sign out and confirm the guest history has no signed-in runs.

## Presentation questions

**Why use player ID rather than username?** IDs identify a single database row. Usernames are display text and the inspected schema does not enforce unique usernames. A run captures an identity only when login resolves it unambiguously.

**What survives moving to another computer?** Personal online bests and rankings. Level, outcome, score, elapsed time, and date for each detailed run remain in the local file.

**Why do guests never write online?** There is no verified account row for guest play. Keeping guest data local prevents it from appearing under a later signed-in account.

**What happens on an Azure outage?** The full run stays local if the local save succeeded. An unconfirmed Azure update is reported separately and is safe to retry from the result screen.

**What was verified on Azure?** Read-only schema and projection checks confirmed all seven columns and the player primary key. The connection reports table-level UPDATE permission. No live score was written to verify persistence. Mocked JDBC is used for write tests.
