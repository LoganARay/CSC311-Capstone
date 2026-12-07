# Arcade Frenzy retro redesign

The arcade uses one native JavaFX shell for browsing games, reviewing player information, and managing preferences. The design follows the supplied reference boards with a pixel masthead, an always-visible sidebar, muted cabinet art, layered stepped frames, and square controls.

## Design system

| Role | Color |
| --- | --- |
| Background | `#141424` |
| Panel | `#1E2038` |
| Border | `#515A7A` |
| Selected and primary accent | `#86B7B4` |
| Secondary accent | `#AA9AC4` |
| Scores and highlights | `#D3B670` |
| Artwork accent | `#C088A7` |
| Primary text | `#E8E5EF` |

The existing Press Start 2P resource supplies the masthead, page headings, cabinet titles, and large values. Monospaced system text keeps forms, controls, and rankings readable. `arcade-theme.css` owns the palette, focus and selection states, tables, form fields, chart axes and plot, notifications, and shared panels. Layered JavaFX backgrounds form fixed-size pixel steps on cards, panels, and controls as the window resizes. Game cards use a three-pixel outer frame. `ArcadeArt` paints the cabinet, feature banner, and original game-specific library illustrations on JavaFX Canvas. `Icons` and `Ui` provide reusable pixel masks, player avatars, branding, and shared controls.

The stylesheet is loaded through the dashboard and account FXML roots. The shell uses its theme for its owned launch-error alert. The existing scene switcher restores the dashboard and window geometry after a game.

## Screens

| Screen | Redesign | JavaFX capture |
| --- | --- | --- |
| Home | Featured Pac-Man, Surprise Me, searchable and sortable cabinet grid, categories, arcade summary, recent activity | [Home](screenshots/retro-arcade-redesign/home.png) |
| Leaderboards | Game selector, per-game podium, rankings, personal standing, and unavailable states | [Leaderboards](screenshots/retro-arcade-redesign/leaderboards.png) |
| Statistics | Summary cards, score plot, category ring, records, game filters, and match history | [Statistics](screenshots/retro-arcade-redesign/statistics.png) |
| Profile | Pixel avatar, guest and signed-in identity, personal records, favorites, and activity | [Profile](screenshots/retro-arcade-redesign/profile.png) |
| Settings | General, Account, Display, and About tabs, square switches, save and reset feedback | [Settings](screenshots/retro-arcade-redesign/settings.png) |
| Login | Split cabinet and account form, visibility toggle, guest access, validation, and progress feedback | [Login](screenshots/retro-arcade-redesign/login.png) |
| Registration | Matching split form, two visibility controls, account validation, and return to login | [Registration](screenshots/retro-arcade-redesign/registration.png) |

The cabinet grid renders the nine catalog games, including Mole Miner, in three rows of three at standard desktop widths. At 900 × 650 it reflows to two columns. Local launch and return paths, account session state, password hashing and Azure SQL integration, existing game-score mappings, and Java Preferences persistence retain their existing implementations. Dashboard summaries and history show their current unavailable states where production sources are disconnected. Overall rankings still require a shared scoring contract. Mode and period filters that depend on an unavailable leaderboard source and the dormant pagination controls remain disabled. Podium placement and current-player standing use the entries supplied for the selected game.

The upstream Tetris menu currently has no Arcade return button. The probe exercises its gameplay and game-over menu action, then uses the shared scene switcher to check dashboard restoration.

## Source files

- `src/main/resources/edu/farmingdale/csc311capstone/hello-view.fxml` and the seven page resources and `arcade-theme.css` in its `dashboard/` subdirectory.
- `src/main/java/edu/farmingdale/csc311capstone/dashboard/` contains the changes to `ArcadeShellController`, `HomeController`, `LeaderboardController`, `StatisticsController`, `ProfileController`, `SettingsController`, `AuthController`, `ArcadeArt`, `Icons`, `Ui`, `GameCard`, and the visual accents in `GameCatalog`.
- `src/test/java/edu/farmingdale/csc311capstone/dashboard/` contains the updates to `DashboardSceneProbe`, `DashboardSceneTest`, and `GameCatalogTest`.

## Run and reproduce

Use Java 25 and Maven. Start the application with `mvn clean javafx:run`. It opens on Player Login. Continue as a guest to explore the arcade without configuring the account service.

To render fresh JavaFX screenshots on a desktop, run:

```sh
mvn clean test -Darcade.screenshots=/absolute/path/to/screenshots
```

## Verification

The fetched `origin/master` baseline at `dbb8a5f` ran 228 tests. Three failed on outdated eight-game expectations after Mole Miner was merged. The route probe also still expected the old Tetris wrapper removed in `e6b93ad`. Its updated checks cover the current catalog, the Tetris gameplay and game-over path, and dashboard restoration.

`mvn clean compile`, `mvn clean test` with screenshot output, and `mvn clean verify` succeeded. The desktop `mvn clean javafx:run` smoke test started the application JVM and ended successfully after closing it. The final Maven test run passed all 228 tests, with 217 checks in the JavaFX scene probe. The probe exercised the seven screens at 1440 × 900, 1280 × 800, 1024 × 768, and 900 × 650. It also checked all four Settings tabs, save and reset, input validation, password visibility, test-injected authentication responses, game selection and standings, search and sorting, and launch and restoration across all nine games. It checks that game scenes exclude the dashboard stylesheet. The screenshots are actual JavaFX snapshots and the seven representative captures were visually inspected.

Live Azure SQL authentication and physical gameplay sessions were outside this verification. Dashboard tests use controlled authentication responses and exercise game launch and return through JavaFX actions.
