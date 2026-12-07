# Final database integration and developer tools

## Azure SQL schema verified on December 7, 2026

The Azure SQL metadata query reported two `dbo` tables, `player` and `HighScores`. Each has a primary key. There was no gameplay-history table. Arcade scores use `dbo.player`, whose primary key `id` is an `int`. Login resolves a single account by its canonical `username`, an `nvarchar(20)` field. The existing `passW` field is `nvarchar(20)`. No unique username constraint was reported. Existing score fields are nullable `int` values with a default of zero.

The authentication protocol and account data are unchanged. The repository's current login code uses the legacy `passW` representation and direct password comparison. A password-hash rollout requires a separate account migration and a wider credential field. Database login credentials come from a local file or the launch environment. Older Git revisions already contain a hard-coded database credential. Rotate it before distributing this branch and configure an application principal with only the permissions the app requires.

| Game | Modes and score columns |
|---|---|
| Pong | AI Easy `pong_he`, AI Medium `pong_hm`, AI Hard `pong_hh`, Local Multiplayer `pong_hlm`, Human Blitz `pong_hb`, AI Blitz Easy `pong_hbe`*, AI Blitz Medium `pong_hbm`*, AI Blitz Hard `pong_hbh`* |
| Pac-Man | Classic `pac_hc`, Time Attack `pac_hta`, Speed-Up `pac_hsu`*, Hard `pac_hh`, Ghost Challenge `pac_hgc` |
| Tetris | Base Tetris `tetris_h` |
| Snake | Classic `snake_hc`, Wrap Around `snake_hwa`, Speed Rush `snake_hsr`, Obstacles `snake_ho`, Time Attack `snake_hta` |
| Space Invaders | Planet Defense `space_hpd`, Extermination `space_he` |
| Blackjack | Classic `bj_hc`, Speed `bj_hsp`, Double Exposure `bj_hde`, Survival `bj_hsv` |
| Mole Miner | Classic `dig_h` |
| Breakout | Normal `break_h`, Multi-Ball `break_hmb`, Time Attack `break_hta`, Power-Up `break_hp` |
| Bomberman | Story `bomb_hs`, Time Attack `bomb_hts`, Boss Rush `bomb_hbr` |

`*` Proposed columns in migration 001. The other listed columns were observed in Azure. Pong uses Player One's existing match points. Its first-to-seven winners can naturally tie at seven. Human and CPU Blitz use separate ladders, with a separate ladder for each CPU difficulty. Extermination is the current player-facing name of the mode already writing to `space_he`. Tetris's existing Marathon and Six Line menu handlers have no playable implementation on the branch base. The live `tetris_h6` and `tetris_hl` fields remain reserved. Blackjack uses full peak chips only when the peak exceeds the starting stack. The completed-run rule defers that record until the run ends, so an assisted later hand cannot leave an earlier record from the same run.

## Records and dashboard

- `HighScores.ArcadeMode` owns every game/mode/column mapping. The JDBC worker uses allowlisted SQL identifiers, parameterized values, statement timeouts, and atomic greater-than updates. Global rankings compare mode-specific scores and use competition ranking with a stable player-ID tiebreak for display order. Personal standing is available beyond the 20 displayed entries.
- `ArcadeRun` captures run ownership and ID at the normal game start. Breakout and Bomberman keep their existing run capture and retry UI. The shared save path writes local history before attempting two idempotent Azure operations. Existing score updates can succeed while the history table is unavailable. A later account-history refresh retries eligible saved results whose IDs are missing remotely. The Azure UUID primary key and per-owner insert predicate prevent duplicate history rows. Deleted or damaged local files can prevent replay of pending results. Already synchronized Azure history stays available on other devices.
- The history table stores player ID, game, mode, score, progression, outcome, duration and UTC completion time. Optional game metrics cover Pong opponent points and rallies, Pac-Man pellets and ghosts, Tetris lines, and Blackjack hand outcomes. Existing local history remains readable, including structured runs from earlier versions. Aggregate-only legacy records remain device-local. Guest and unresolved ownership never uploads. Unfinished and assisted runs do not enter competitive history.
- **Home** keeps the existing catalog, search, filters, sorting, Play Now and Surprise Me. Its summary cards and recent sessions use history and mode records, with account and guest states.
- **Leaderboards** offers all playable games and modes, a podium, personal best and personal standing. Date-range choices use actual history when the connection has access to the history table. All-time scores come from `dbo.player`.
- **Statistics** uses stored runs for totals, active days, frequency, distribution, progression, wins and losses, selected-mode daily score history, and match details. Average score is mode-specific. Victory times require an actual recorded completion. Dashboard scores are never summed across games.
- **Profile** shows the verified account name and mode records, along with playtime, most-played game and recent runs. The live schema provides no member date or favorite-game field. Guest history remains on the device. Pages reload after a game return and discard async responses for earlier account sessions.

## Pong and Pac-Man developer tools

Set `CSC311_DEVELOPER_PLAYER_ID` to the verified player ID for the authenticated account. The JVM property `csc311.developer.playerId` provides the same configuration. The database owner can resolve the ID using this read-only query. Require exactly one row.

```sql
SELECT id, username FROM dbo.player WHERE username = N'JaskaranBhogal';
```

The application also requires the canonical name `JaskaranBhogal` and an active verified login. Developer mode starts off and resets on account changes and sign-out. Main and pause menus expose Developer Tools for this account. Each action and shortcut checks authorization again. The application-level gate is for classroom testing. Someone who can modify the desktop client can tamper with it.

| Shortcut | Pong | Pac-Man |
|---|---|---|
| F8 | Open Developer Tools | Open Developer Tools |
| F9 | Finish with a Player One victory | Skip to the next selectable level |
| F10 | Award Player One a point | Restart the current level |

Pong also offers awarding the opponent a point and restarting the match. Standard instant victory uses the first-to-seven finish; Blitz ends with Player One ahead. Pac-Man offers previous level, direct maze selection, and normal level completion. Level selection uses the existing maze catalog and resets level state, positions, pellets and timers. The game's normal rotating maze progression remains in place.

Activating developer mode marks the current run, and starting a run with developer mode on marks the new run. The HUD displays `DEV MODE — RECORDS DISABLED`. Turning developer mode off midway keeps that run ineligible. Start a fresh normal run to resume records. Bomberman's existing practice checks remain in effect, Snake and Blackjack cheat runs are excluded, and the Space Invaders editor remains outside the competitive run path.

## Database owner deployment

1. Confirm the target database and `dbo.player.id` schema. Confirm there is no conflicting `game_results` table or divergent feature column.
2. Apply [migration 001](database/migrations/001_arcade_history.sql) with a database-owner connection. Its transaction adds four score columns and creates the history table with its key, foreign key, checks and indexes. It preserves current accounts and scores and can be reapplied to the expected schema.
3. Provide teammates with an authorized Azure SQL application login through a secure channel. Permit only the account, score, history, and metadata operations the arcade needs. Each teammate can configure the connection once using the steps below. Production security would require moving player-level authorization behind a trusted server.
4. Set the developer player ID in the intended demonstration launch environment. Start the app, sign in normally, and enable developer mode through the relevant menu.
5. With a dedicated authorized test account, finish a normal run, verify all four dashboards, then sign in on a second computer. Test the offline recovery path and verify no new history for a developer run.

## One-time setup for teammates

1. Copy [the blank template](../database.local.properties.example) to `database.local.properties` in the project root. Git ignores that exact filename. To use the same settings across checkouts or IDE working directories, place the file at `~/.csc311-arcade/database.local.properties` instead.
2. Fill in `CSC311_DB_USER` and `CSC311_DB_PASSWORD` with the authorized **Azure SQL** login. Keep `CSC311_DB_URL` unset to use the project's encrypted `CSC311-Arcade` endpoint. The file uses Java properties syntax. Write a literal backslash as two backslashes. On macOS or Linux, restrict the file to your account with `chmod 600 database.local.properties`.
3. Launch normally from IntelliJ or run `mvn javafx:run` from the project root. In the game, sign in with your existing **Arcade Frenzy** username and password.

Environment variables override the matching keys in either local file. The project file takes precedence over the home file for keys it defines. The existing environment-only and Keychain launch setups continue to work.

## Verification

The database owner applied migration 001, and read-only metadata checks confirmed the four new score columns, the history table, its indexes, and its player foreign key. Authenticated live writes and cross-device retrieval still require owner verification with an authorized test account. Automated tests cover all mode mappings, score monotonicity, account isolation, history retry and duplicate IDs, dashboard grouping and filtering, developer authorization and reset, assisted-run isolation, and the Pong/Pac-Man developer transitions.

Final runs with Java 25 and desktop display access:

| Command or check | Result |
|---|---|
| `mvn clean compile` | Passed |
| `mvn clean test` | 250 tests passed, including the 237-check JavaFX scene probe |
| `mvn clean verify` | Passed with all 250 tests |
| `mvn clean javafx:run` | Launched and remained running through a 32-second startup observation |
| Azure read-only smoke test | Read all 29 existing mapped score columns. Planet Defense global rankings and personal standing queries succeeded. The canonical developer account resolved to a unique ID. |
| Authorized live write and second-device check | Pending the migration and a dedicated test account |

The JavaFX probe covers dashboard and account screens, all nine game launch and return routes, and guest denial of Pong and Pac-Man developer shortcuts. Login and registration in the probe use isolated test fixtures.
