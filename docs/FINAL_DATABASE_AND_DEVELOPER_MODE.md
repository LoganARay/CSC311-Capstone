# Final database integration and developer tools

This page documents the existing arcade mode mappings and developer controls. See the [Render deployment guide](RENDER_DEPLOYMENT.md) for the current database schema, hosting, and desktop launch instructions.

| Game | Modes and score columns |
|---|---|
| Pong | AI Easy `pong_he`, AI Medium `pong_hm`, AI Hard `pong_hh`, Local Multiplayer `pong_hlm`, Human Blitz `pong_hb`, AI Blitz Easy `pong_hbe`*, AI Blitz Medium `pong_hbm`*, AI Blitz Hard `pong_hbh`* |
| Pac-Man | Classic `pac_hc`, Time Attack `pac_hta`, Speed-Up `pac_hsu`*, Hard `pac_hh`, Ghost Challenge `pac_hgc` |
| Tetris | Base Tetris `tetris_h`, Marathon `tetris_h6`, Blitz `tetris_hl` |
| Snake | Classic `snake_hc`, Wrap Around `snake_hwa`, Speed Rush `snake_hsr`, Obstacles `snake_ho`, Time Attack `snake_hta` |
| Space Invaders | Planet Defense `space_hpd`, Extermination `space_he` |
| Blackjack | Classic `bj_hc`, Speed `bj_hsp`, Double Exposure `bj_hde`, Survival `bj_hsv` |
| Mole Miner | Classic `dig_h` |
| Breakout | Normal `break_h`, Multi-Ball `break_hmb`, Time Attack `break_hta`, Power-Up `break_hp` |
| Bomberman | Story `bomb_hs`, Time Attack `bomb_hts`, Boss Rush `bomb_hbr` |

`*` Columns added by migration 001. Pong uses Player One's existing match points. Its first-to-seven winners can naturally tie at seven. Human and CPU Blitz use separate ladders, with a separate ladder for each CPU difficulty. Extermination is the current player-facing name of the mode already writing to `space_he`. Tetris Marathon ranks completed 200-line runs by score. Blitz ranks completed 40-line runs by fastest time in seconds. Six Line remains a menu stub. Blackjack uses full peak chips only when the peak exceeds the starting stack. The completed-run rule defers that record until the run ends, so an assisted later hand cannot leave an earlier record from the same run.

## Records and dashboard

- The desktop uses Java HttpClient for online records. The backend maps published modes to allowlisted SQL columns, parameterizes values, and uses competition ranking with a stable player ID tiebreak.
- Completed runs save locally before upload. The backend writes result history and raises the mode best in one transaction. A later account-history refresh retries eligible local runs that are missing remotely.
- The history table stores player ID, game, mode, score, progression, outcome, duration and UTC completion time. Optional game metrics cover Pong opponent points and rallies, Pac-Man pellets and ghosts, Tetris lines, and Blackjack hand outcomes. Existing local history remains readable, including structured runs from earlier versions. Aggregate-only legacy records remain device-local. Guest and unresolved ownership never uploads. Unfinished and assisted runs do not enter competitive history.
- **Home** keeps the existing catalog, search, filters, sorting, Play Now and Surprise Me. Its summary cards and recent sessions use history and mode records, with account and guest states.
- **Leaderboards** offers all playable games and modes, a podium, personal best and personal standing. Date-range choices use actual history when the connection has access to the history table. All-time scores come from `dbo.player`.
- **Statistics** uses stored runs for totals, active days, frequency, distribution, progression, wins and losses, selected-mode recent score history, and match details. Average score is mode-specific. Victory times require an actual recorded completion. Dashboard scores are never summed across games.
- **Profile** shows the verified account name and mode records, along with playtime, most-played game and recent runs. The live schema provides no member date or favorite-game field. Guest history remains on the device. Pages reload after a game return and discard async responses for earlier account sessions.

## Pong and Pac-Man developer tools

Set the backend environment variable `CSC311_DEVELOPER_PLAYER_ID` to the verified player ID for the authenticated account. The database owner can resolve the ID using this read-only query. Require exactly one row.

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

## Launch and verification

Run `mvn clean javafx:run` from the repository root with JDK 25. Use the [Render deployment guide](RENDER_DEPLOYMENT.md) for backend configuration, health checks, and local test commands.
