# Pac-Man finalization

Pac-Man opens from the arcade dashboard with a Classic shortcut and a picker for all five modes. The JavaFX-independent model owns maze progression, buffered movement, ghost behavior and run results.

## Modes and balancing

| Mode | Rules |
|---|---|
| Classic | Three lives. Clear each maze to reach the next board. |
| Time Attack | Score for 60 seconds or until all lives are lost. Clearing a board advances the maze while the clock continues. Life and level transitions count toward time. The opening Ready countdown is free. |
| Speed-Up | Three lives; every 20 pellets adds 0.08× speed, with level progression and a 1.55× cap. |
| Hard Mode | Two lives, 1.22× ghost speed, four-second initial power duration and shorter scatter phases. |
| Ghost Challenge | Capture six ghosts within 90 seconds and three lives. Each consumed power pellet recharges after 12 active seconds. |

Player speed starts at 5.2 tiles/second; normal ghost speed starts at 3.35. Speeds are capped at 8.1/6.6. Frightened ghosts move at 64% of normal speed, returning eyes move at 9, and ghosts wait 1.2 seconds at spawn before rejoining. Starting releases are staggered. These rules are centralized in `PacmanMode` and `PacmanMechanics`.

## Maze catalog and progression

Each entry in `PacmanMazeCatalog` is an immutable `PacmanMaze`. The 17×13 text layouts mark the player start with `P`, the four ghost spawns with `1`–`4` in Blinky, Pinky, Inky and Clyde order, power pellets with `o`, and fruit with `F`. Ordinary pellets sit under the initial ghost and fruit positions. Each definition declares four scatter targets and its horizontal wrap rows using zero-based coordinates.

The catalog validates dimensions, tile symbols, spawn markers, scatter targets, paired tunnel openings and full BFS reachability when it loads. The same neighbors drive legal movement and BFS. Returning eyes can reverse through a junction to follow the shortest path back to their own spawn. Collision checks and sprite interpolation also use the active board's wrap rows.

| Level | Maze | Collectibles | Layout |
| --- | --- | ---: | --- |
| 1 | Neon Junction | 111 | Original maze with the central wrap and three open cross-corridors |
| 2 | Twin Loops | 115 | Wide loops around two wall clusters with multiple crossovers |
| 3 | Crosswind | 113 | Offset passages with two different wrap routes |
| 4 | Switchback | 107 | A staggered sequence of openings through the central bars |
| 5 | Split Circuit | 107 | Two wrap lanes connected by narrow vertical routes |
| 6 | Pinwheel | 102 | Offset bends that channel movement around a knot of inner walls |
| 7 | Gridlock | 103 | Tight vertical channels and end-around routes |
| 8 | The Gauntlet | 101 | Long stretches with sparse crossovers and a low wrap |

Collecting the last pellet shows a two-second level-clear panel naming the upcoming board. The next level starts with fresh pellets and power pellets, reset actors, and fresh fruit and frightened timers. Score, lives, elapsed time and cumulative statistics carry over. Losing a life resets the actors on the current board and keeps the already collected pellets cleared. Restart returns to Level 1.

Level 9 returns to Neon Junction, Level 10 uses Twin Loops, and the order repeats while level numbers and difficulty keep progressing within the existing speed and power-duration caps. All modes retain the existing clear transition. In Ghost Challenge, clearing a board advances the arena. Capturing six ghosts remains the win condition, and the timer and capture count carry over. Power pellets recharge at the current board's four designated locations.

## Gameplay and architecture

- Single-tap continuous movement, buffered turns at intersections, direction-aware mouth animation and separate logical/interpolated positions. Unspent movement carries across tile boundaries. Collision checks run at steps no larger than 1/240 second and use visual positions, catching crossing paths.
- Blinky targets the player; Pinky targets four tiles ahead; Inky reflects a point ahead of the player about Blinky; Clyde pursues from afar and retreats to a corner when near. Targets outside the maze or in walls are projected onto reachable walkable tiles before BFS. Ghosts avoid reversing in open corridors and retain valid paths through tunnels.
- Ghosts alternate Chase and Scatter. Power pellets trigger Frightened, with a flashing warning in the final two seconds. Captures award 200/400/800/1,600, once per returning ghost, resetting the chain on each new power pellet. Returning ghosts cannot harm the player and route back to their individual spawn.
- Normal pellets award 10; power pellets award 50. Fruit appears at 30% and 70% collection, lasts nine seconds and awards 300×level. Collection removes each item once. A complete legal BFS traversal is tested, including level completion and score preservation.
- Original pixel sprites, electric-blue maze walls, animated fruit and power pellets, scanlines, and Press Start 2P carry across all eight boards. The HUD shows the current maze and level. The board scales in whole-pixel tiles, and menus scroll at compact sizes.
- Ten original synthesized WAV cues, controlled by a local mute/audio owner. Missing files or media support degrade to silence. Navigation and pause stop clips.
- Controller listeners clear input, stop timers/audio and detach scene/window handlers on navigation or close. Losing focus pauses active gameplay. Full elapsed frame time is passed to the sub-stepped model so slow frames do not silently extend timed games.
- `PacmanResult` freezes game/mode, score, levels completed/reached, captures, pellet/power counts, lives, duration, outcome and challenge target/time. `consumeResult()` returns it once per completed run. A future shared result service can consume that record without coupling the model to authentication, the database or leaderboards.

## Files and shared integration

Game source includes `PacmanMaze`, `PacmanMazeCatalog`, `PacmanMode`, `PacmanMechanics`, `PacmanController`, `PacmanRenderer`, `PacmanSprites`, `PacmanAudio` and `PacmanResult`. The game uses `pacman-view.fxml`, `pacman.css`, `PacmanGraphics/` and `PacmanSounds/`. The maze progression tests live in `PacmanMechanicsTest` and `PacmanMazeCatalogTest`.

## Build and launch

Use the existing IntelliJ `HelloApplication` configuration with Java 25, then choose Pacman on the dashboard. Terminal equivalents:

```sh
mvn clean compile
mvn test
mvn clean package
mvn javafx:run
```

Java 25.0.4.1 and Maven 3.10.0 were verified. IntelliJ's existing configuration names `liberica-25`; its console showed a prior successful Liberica 25 launch. No IDE settings were changed. The checked-in wrapper lacks execute permission; installed Maven or `sh mvnw` works around that without changing repository permissions.

## Automated and rendered verification

`mvn clean test` passed all 220 tests, including 78 Pac-Man tests and the dashboard probe’s 173 checks. The Pac-Man tests validate all eight boards and exercise legal BFS routes that clear all 859 collectibles across one complete cycle. They check spawn and pellet counts, tunnel interpolation and wrap collisions, ghost scatter and returns, fruit placement, lifetime statistics, life loss, restarts, all five modes and one-time result delivery.

The [maze screenshot gallery](screenshots/retro/pacman/mazes/README.md) shows all eight boards rendered in a live JavaFX window, plus Level 8 and its level-clear panel at 560×620. The capture driven by legal model moves provides reproducible visual review. Difficulty and route fairness still need human playtesting.

## Manual acceptance checklist

- Classic: single-tap steering, queue turns, reverse, use tunnels, collect each item type, capture blue ghosts, watch returning eyes, lose lives, clear a maze and advance.
- Time Attack: watch 60 seconds, pause, restart, lose a life and clear a level; verify time/score persist correctly and time expiry ends the run.
- Speed-Up: collect at least 20 pellets, inspect the multiplier, continue toward the cap and test turns/crossings at higher speeds.
- Hard: verify two lives, faster ghosts and shorter power windows; assess difficulty with a human player.
- Ghost Challenge: use replenishing power pellets, capture six ghosts, inspect success; separately exhaust lives or time for failure.
- All modes: mute/unmute, Tab/Enter navigation, resize, switch focus while steering, reopen and restart repeatedly, and return to the arcade. Listen for cue clarity and comfortable volume.

## Recorded verification (2026-11-27)

- Final clean compilation and packaging succeeded. Final JUnit count: **67 discovered/executed/passed, 0 failures, 0 errors, 0 skipped**.
- Standard Maven application launch succeeded. JavaFX's native-access warning is inherited from the existing launcher; no production module or launcher configuration changes were needed.
- Final JavaFX scenarios passed all five modes, pause/resume, restart, mute controls, frightened/returning graphics, next-level transition, game-over/challenge-success results and arcade cleanup. All ten arcade FXML resources loaded successfully.
- A real animation-timer Time Attack run with ghosts held at spawn by the test fixture ended at exactly 60.0 active seconds with `TIME_EXPIRED`. This isolates clock behavior and is not a human survival/balance test. Focus-paused runs were explicitly resumed in the harness.
- A 250 ms frame test confirmed that slow frames preserve all elapsed time. Separate 600×680 menu/gameplay snapshots verified wrapping descriptions, scrollable mode choices, wrapped toolbar buttons and the complete scaled maze.
- Visual review corrected maze-corner overshoots, excessive overlay whitespace and small-window description ellipses. Gameplay review corrected movement remainder handling and counting a just-cleared maze when time expires during its level transition.
- One discarded verification run lost a class while a clean build replaced `target/classes`. Final checks used an isolated compiled snapshot and passed; the discarded failure was a harness setup error.
- Both finalized games were assembled in a temporary source copy and compiled/packaged together: **109 tests passed (42 Pong + 67 Pac-Man), 0 failures/errors/skips**. Git's merge simulation confirmed only `CREDITS.md` conflicts; preserve both appended game sections. No real branch merge was made.
- IntelliJ's configured Liberica executable was checked directly and reports OpenJDK 25.0.4.1. Terminal verification used Oracle Java 25.0.4.1 and Maven 3.10.0. IDE configuration remained unchanged.

Manual physical-keyboard gameplay, subjective AI/ghost balance and audible sound quality remain acceptance checks. The programmatic scenarios and rendered screenshots do not substitute for those human checks.

The final combined check was repeated after adding Pong's seeded Hard-AI fairness regression: 109 tests passed. Pac-Man gameplay source was unchanged by that Pong refinement.
