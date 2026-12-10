# Arcade Frenzy

Arcade Frenzy is a JavaFX desktop arcade application developed for CSC311 Advanced Programming at Farmingdale State College. It brings nine arcade-style games into a single retro-inspired platform with player accounts, game modes, high scores, and player statistics.

## Games

| Game | Objective |
| --- | --- |
| Pong | Return the ball with a paddle and outscore the opponent. |
| Pac-Man | Collect pellets, avoid ghosts, and progress through mazes. |
| Tetris | Rotate and arrange falling blocks to clear rows. |
| Snake | Collect food, grow, and avoid collisions. |
| Space Invaders | Defeat enemy formations using a spaceship. |
| Breakout | Bounce a ball to destroy bricks. |
| Bomberman | Place bombs strategically to overcome obstacles and enemies. |
| Blackjack | Build a hand close to 21 without exceeding it. |
| Mole Miner | Navigate a digging arcade game. |

## Technology Stack

- Java 25 and JavaFX 25
- FXML and CSS for application layouts and styling
- Maven for dependency management and builds
- Azure SQL for player data and high-score persistence
- JUnit 5 for automated testing
- Git and GitHub for version control and collaboration

## Getting Started

Install JDK 25 and clone the repository:

```bash
git clone https://github.com/LoganARay/CSC311-Capstone.git
cd CSC311-Capstone
```

Run the application with the Maven wrapper:

```bash
./mvnw clean javafx:run
```

On Windows, use `mvnw.cmd clean javafx:run`.

Run automated tests with `./mvnw test` (or `mvnw.cmd test` on Windows).

Database-dependent features require the appropriate database configuration. Do not commit database credentials to the repository.

## Project Structure

- `src/main/java/` — application controllers, game logic, and supporting Java classes.
- `src/main/resources/` — FXML layouts, CSS, graphics, and audio assets.
- `src/test/` — automated tests.
- `docs/` — implementation and design documentation.

## Documentation

- [Homepage redesign](docs/HOMEPAGE_REDESIGN.md)
- [Retro arcade redesign](docs/RETRO_ARCADE_REDESIGN.md)
- [Pong finalization](docs/PONG_FINALIZATION.md)
- [Pac-Man finalization](docs/PACMAN_FINALIZATION.md)
- [Space Invaders](docs/SPACE_INVADERS.md)
- [Mole Miner](docs/MOLE_MINER.md)
- [Asset credits](CREDITS.md)

## Development

The team developed games and shared application features through individual Git branches, pull requests, testing, and integration. The project demonstrates object-oriented programming, event-driven interfaces, game loops, collision detection, and database integration.

**CSC311 — Advanced Programming | Farmingdale State College | Fall 2026**
