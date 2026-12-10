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

## Download and Install

Download the installer for your system from the latest available [GitHub release](https://github.com/LoganARay/CSC311-Capstone/releases). Pre-release builds can also be downloaded from a successful [Native desktop installers run](https://github.com/LoganARay/CSC311-Capstone/actions/workflows/native-installers.yml). Sign in to GitHub for Actions downloads, then extract the downloaded artifact zip to get the installer.

| System | Installer | Installation |
| --- | --- | --- |
| macOS on Apple Silicon (M-series) | `CSC311-Arcade-macOS-arm64.dmg` | Open the disk image and drag **Arcade Frenzy** to **Applications**. Open it from Finder. |
| macOS on Intel | `CSC311-Arcade-macOS-x64.dmg` | Open the disk image and drag **Arcade Frenzy** to **Applications**. Open it from Finder. |
| Windows x64 | `CSC311-Arcade-Windows-x64.exe` | Double-click the installer, then open **Arcade Frenzy** from Start or the desktop shortcut. Uninstall from **Settings → Apps → Installed apps**. |

On a Mac, **Apple menu → About This Mac** identifies the chip or Intel processor. On Windows, check **Settings → System → About → System type** for an x64-based processor. The installers contain Java and JavaFX. Java, Maven, and an IDE are only needed when developing from source.

These builds are unsigned and the macOS installers are not notarized. Gatekeeper or SmartScreen may show a warning. Verify that the file came from the team’s GitHub repository. On macOS, if your device permits it, try opening the app once, then use **System Settings → Privacy & Security → Open Anyway**. On Windows, if allowed and you trust the file, use **More info → Run anyway** when SmartScreen offers that choice. Leave your system security settings enabled.

Guest play and local saves work offline. Registration, sign-in, and online leaderboards require internet access to the hosted arcade API. If the service is unreachable, continue as a guest and retry online features when service returns.

Local records live in `~/.csc311-arcade` on macOS and `%USERPROFILE%\.csc311-arcade` on Windows. Snake uses `.csc311-capstone` and Space Invaders uses `.spaceinvaders-capstone` in the same home directory. Installer updates and uninstallation leave these directories alone. Back them up before moving to another computer.

If the app fails to start, check the installer architecture, extract the Actions artifact zip if applicable, and launch the installed copy from Applications or Start. If gameplay starts but account features fail, check your internet connection and try guest play.

## Getting Started

You need JDK 25, Maven, and an internet connection.

If this is your first clone:

```bash
git clone https://github.com/LoganARay/CSC311-Capstone.git
cd CSC311-Capstone
git switch master
mvn clean javafx:run
```

If you already have the repository:

```bash
git fetch origin
git switch master
git pull origin master
mvn clean javafx:run
```

JavaFX runs on your computer and connects over HTTPS to the Spring Boot backend hosted on Render. The backend uses the existing Azure SQL database. You can register or sign in without Azure credentials, a Render account, a local Spring Boot process, or an API URL override. Backend changes on `master` automatically trigger production deployments when applicable. See the [Render deployment guide](docs/RENDER_DEPLOYMENT.md) for service settings.

Run the frontend tests with `mvn clean test` and the backend verification with `mvn -f backend/pom.xml clean verify`.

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
- [Asset credits](CREDITS.md)

## Development

The team developed games and shared application features through individual Git branches, pull requests, testing, and integration. The project demonstrates object-oriented programming, event-driven interfaces, game loops, collision detection, and database integration.

**CSC311 — Advanced Programming | Farmingdale State College | Fall 2026**
