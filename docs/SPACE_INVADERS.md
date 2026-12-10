# Space Invaders

Space Invaders opens from the arcade dashboard through `spaceinvaders-view.fxml`. Its menu offers **Start Game**, **Scoreboard** and **Back to Main Menu**. Start Game leads to the mode select, which has two modes: **Planet Defense**, the classic arcade game, and **Extermination**, a vertical bullet-hell shooter.

## Controls

| Mode | Controls |
|---|---|
| Menus | Up/Down to choose, Space to pick, Esc to go back |
| Planet Defense | Left/Right or A/D to move, Space to fire, Esc for the menu |
| Extermination | Arrows to move (8 directions), Shift to focus, Z to fire, X to bomb, Enter to pause, Esc to quit |

## Planet Defense

Planet Defense follows the 1978 arcade rules, scaled from the original 224×256 screen to a 560×560 playfield.

- **Goal:** shoot all 55 invaders before they reach the ground. Clearing the formation starts a new wave, and each new wave starts lower.
- **Formation movement:** like the arcade, only one invader moves per tick. With 55 invaders a full step takes almost a second, so the formation speeds up as you destroy it. At a screen edge the whole formation drops 8 px and turns around.
- **Invader shots:** three kinds of shots, with at most one of each on screen. One of them aims at the player's column.
- **Mystery ship:** a UFO crosses the top every 25.6 seconds. Its points (50 to 300) depend on how many shots you have fired, as in the original.
- **Shields:** four shields erode pixel by pixel wherever player or invader shots hit them.
- **Lives:** 3 lives, plus one extra life at 1,500 points. The game ends when you lose your last life or the invaders land.
- **Scoring:** squids (top row) are worth 30, crabs 20 and octopuses 10, plus the mystery ship.

## Extermination

Extermination is a bullet-hell run: survive waves of enemies firing bullet patterns, then defeat the stage boss.

### Player

- The ship flies at 260 px/s. Holding **Shift** focuses: it slows to 110 px/s for precise dodging.
- Only a **3 px hitbox dot** in the middle of the ship can be hit. The rest of the sprite is for looks.
- **Power** (0 to 120) fills from power boxes. More power gives faster and wider shots. Full power fires rockets that explode on a kill (flak), destroying nearby small enemies and every bullet in the blast.
- **Bombs (X):** a laser beam up the screen. With Shift held, a bomb is a barrier that grows outward and erases all bullets.
- **Getting hit:** you lose a life and 25 power. Play freezes for 2 seconds while the ship explodes, then the ship blinks for 3 seconds of invulnerability.
- **Lives and continues:** 3 lives, with extra lives at 50,000, 125,000, 250,000 and so on. Running out shows a CONTINUE? screen (10 seconds to choose, 2 continues per run).

### Enemies, bullets and waves

- **Paths:** each enemy flies toward its next waypoint at its own speed. A waypoint can be a stop that waits a set time, and paths can loop. An enemy placed at the screen edge flies in, and one placed on screen fades in over 0.4 seconds.
- **Bullet patterns:** aimed, fan, ring, spiral, random, laser (a warning line, then a beam) and wall. Each bullet has a position, angle and speed updated every tick. Bullets can speed up, slow down, curve, bounce off walls, or change at set times, for example stop and then aim at the player.
- **Waves:** the next wave starts when the previous one is cleared (or when it starts, for overlapping waves), so the timing works for players of any skill.
- **Tanks:** enemies with 10 or more health show a health bar and burst into lots of items when destroyed.
- **Items:** destroyed enemies drop boxes that pop up and then fall. Power boxes give +3 (small) or +12 (big). Score boxes are worth up to 1,000 when caught high and 300 at the bottom. Flying above the top quarter of the screen pulls every item to the ship.
- **Graze:** each bullet that passes very close to the hitbox without hitting it gives 50 points.

### Boss and run flow

- Before the boss, a colossal asteroid creeps in while the last tank wave is fought and then flies past, changing the stage background.
- The **boss** is a chain of attacks, each with its own health bar and time limit. Beating an attack gives 5,000 points, and beating the last one destroys the boss.
- A run goes: journey map → stage → boss → STAGE CLEAR (the ship flies off) → ALL CLEAR → name entry → scoreboard.

## How it works

- **Game loop:** a JavaFX `AnimationTimer` runs every screen refresh. The rules update in fixed ticks of 1/60 second, and each frame is redrawn on a `Canvas`. Fixed ticks keep the game the same speed on any computer.
- **Rules and drawing are separate.** `SpaceInvadersMechanics` (Planet Defense) and `Extermination` hold the rules with no graphics code. `ClassicDraw` and `ExterminationDraw` draw them. `SpaceInvadersController` runs the screens, keys and loop.
- **Collisions:** shape-overlap checks, circle against circle for bullets and the hitbox, and box against box for sprites. Shield damage is checked against the shield's pixels.
- **Screens:** the controller keeps a variable for the current screen (menu, mode select, playing, name entry, scoreboard...). Each frame it updates and draws only that screen.
- **Pixel art** is drawn with image smoothing off so it scales up sharply. Text uses `PixelFont`, a pixel font drawn square by square.
- **Levels are text:** Extermination stages live in `Stages.java`, one line per enemy group (type, start, path, speed, count, bullet pattern...). Tunable numbers such as speeds, lives and drop rates are in `GameSettings.java`.

## Developer tools (F12)

Pressing **F12** on the Space Invaders menu shows two developer options in orange. Pressing it again hides them.

- **Sandbox:** a built-in level editor for Extermination. Click to place enemies (at an edge they fly in), drag to move them, right-click to delete. Draw a path by clicking points or dragging. The tabs set up the enemy (count, health, formation, spawn time, wave), bullets (pattern, count, speed, size), aim, timed moves and boss attacks. Enter plays the level instantly, and **Copy level** gives the text to paste into `Stages.java`. It can also duplicate or mirror a group, add ready-made waves and play from any wave.
- **Demo Level:** a short Extermination run for presentations: the first wave, the tank wave (each tank comes once), the asteroid, then the boss. Press **P** or **M** during the demo for full power.

## Scores

- Each mode has its own local top-10 scoreboard with 3-letter arcade name entry.
- When a player is signed in, their best score is also sent to the team database: `space_hpd` (Planet Defense) and `space_he` (Extermination). The database keeps only a higher score. These scores show on the hub's Leaderboards page.
- Every finished game is also saved to the arcade's run history (`ArcadeRecords`), which feeds the Statistics and Profile pages.

## Files

`SpaceInvadersController`, `SpaceInvadersMechanics`, the `classic/` (Planet Defense), `extermination/` (Extermination rules, `Stages`, `GameSettings`), `graphics/` and `audio/` packages, plus `spaceinvaders-view.fxml` and `SpaceInvadersGraphics/`. Asset credits are in [SPACE-INVADERS-CREDITS.md](../src/main/java/edu/farmingdale/csc311capstone/SpaceInvaders/SPACE-INVADERS-CREDITS.md) and the team [CREDITS.md](../CREDITS.md).
