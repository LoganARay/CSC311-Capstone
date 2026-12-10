# Mole Miner

Mole Miner is a digging arcade game. It opens from the arcade dashboard through `moleminer-view.fxml`. The title screen offers **Start Game**, **Scoreboard** and **Back to Main Menu**.

## Controls

| Action | Keys |
|---|---|
| Move and dig | Arrow keys or W/A/S/D |
| Pump | Space (hold to keep pumping) |
| Menus | Up/Down to choose, Space or Enter to pick |
| Back to the title | Esc |

## Rules

- **Goal:** clear each round by getting rid of every critter, by pumping them until they pop or by dropping rocks on them.
- **Round start:** the miner walks in from the surface and digs a shaft down to the middle. READY! shows, then everyone starts moving.
- **Critters:** moles and ghosts chase the miner through the tunnels. After a while they drift through the dirt toward him, and ghosts do it faster.
- **Pump:** Space fires a pump line up to 2.5 cells ahead. Each hit inflates a critter, and **4 pumps pop it**. An inflated critter can't move. Stop pumping and it shrinks back one step every 40 ticks.
- **Rocks:** dig out the dirt under a rock and it wobbles, then falls, squashing every critter it passes. A falling rock that lands on the miner kills him.
- **Lives:** 3 lives. Touching a critter or being hit by a falling rock costs a life. A death animation plays, then the round continues.
- **Round clear:** when every critter is popped or squashed, ROUND CLEAR shows and the next, harder round begins.

## Scoring

| Action | Points |
|---|---|
| Digging a new cell | 10 |
| Popping a critter | 200 to 500, more the deeper it is (+100 for a ghost) |
| Rock squash | 1,000 to 15,000, depending on how many critters one rock squashes |
| Radish bonus | Appears after 2 rocks have fallen in a round |

## Difficulty

Each round has 3 + the round number critters (up to 8), with more ghosts and faster movement each round. The dirt layout and rock spots are random every round.

## How it works

- **Game loop:** a JavaFX `AnimationTimer` runs every screen refresh. The rules update in fixed ticks of 1/60 second, then the frame is redrawn on a `Canvas`, so the game runs at the same speed on any computer.
- **Rules and drawing are separate.** `MoleMinerGame` holds the rules with no graphics code. `MoleMinerView` draws the game and handles keys and screens. `MoleMinerArt` loads the sprites, and `MoleMinerAudio` plays the sounds.
- **Grid:** the field is 14×15 cells of 16 px: 2 sky rows and 4 dirt layers, each a different color. A 2D array remembers which pixels have been dug, so tunnels have exact shapes.
- **Digging:** the miner clears dirt as he moves. He can only turn when he's lined up with the grid, so tunnels stay neat and straight.
- **Pump collision:** the pump line is checked pixel by pixel, so it can't pass through dirt or rocks. It hits the first critter it touches.
- **Critter states:** each critter is WALK, DRIFT, INFLATED, POPPED or CRUSHED. Walking in a tunnel, it turns toward the miner at junctions and doesn't turn back unless it's stuck. After a while it switches to DRIFT and floats through the dirt toward him (ghosts sooner). A drifting critter can't catch the miner until it's walking in a tunnel again.
- **Rock states:** each rock is in one state: SOLID, WOBBLE (40 ticks once the dirt under it is dug), FALL (until it lands on dirt) or BREAK. If the miner is standing right under a rock, it waits until he moves off before wobbling.
- **Collisions:** box-overlap checks between the miner, critters and rocks each tick.
- **Pixel art** is drawn with image smoothing off so it stays sharp when scaled up.

## Scores

- A local top-10 scoreboard with 3-letter arcade name entry (`MoleMinerScores`). The game over screen says **NEW HIGH SCORE!** only when you beat the best score, and **TOP 10 SCORE!** otherwise.
- When a player is signed in, their best score is also sent to the team database in the `dig_h` column. The database keeps only a higher score. It shows on the hub's Leaderboards page.
- Every finished game is also saved to the arcade's run history (`ArcadeRecords`), which feeds the Statistics and Profile pages.

## Files

`MoleMinerController`, `MoleMinerView`, `MoleMinerGame`, `MoleMinerArt`, `MoleMinerAudio`, `MoleMinerScores` and `MoleMinerLauncher` (runs the game on its own for testing), plus `moleminer-view.fxml` and `MoleMinerGraphics/`. Asset credits are in [MOLE-MINER-CREDITS.md](../src/main/java/edu/farmingdale/csc311capstone/MoleMiner/MOLE-MINER-CREDITS.md) and the team [CREDITS.md](../CREDITS.md).
