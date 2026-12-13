# The Labyrinth of Alexandria

CSE 223 - Programming II - Alexandria University

A turn-based maze-escape game. The Spring Boot server owns the game rules and authoritative state; the Angular single-page client renders the maze, controls and event-fed HUD.

## Current project state

The repository contains the Spring Boot domain/engine, REST API, registered levels and maze adapters, plus the Angular setup/game/board/HUD application. On 2026-12-11, backend verification passed 278 tests with 97.01% line coverage; all 40 Angular tests passed, and the production client build completed. See `IMPLEMENTATION_PROGRESS.md` for command evidence and current limitations.

## Technology and prerequisites

| Area | Version / tool |
|---|---|
| Server runtime/compiler | **JDK 21 or newer** (the Maven compiler uses `--release 21`) |
| Spring Boot | 3.5.0 |
| Maven | Maven Wrapper 3.3.4; downloads Maven 3.10.2 when first run |
| Client runtime | Node.js 20.19+, 22.12+, or 24.x; npm 10+ |
| Angular | 21.2.27 |
| TypeScript | 5.9.3 |
| Tests | JUnit 5, Spring Test/MockMvc, Mockito, JaCoCo; Angular tests use Vitest |

**Java compatibility note:** the course requires Java 17 or newer, while this repository compiles with `maven.compiler.release=21`; use JDK 21 or newer. Confirm that `java` and `javac` resolve to the selected JDK before building.

You do not need a separately installed Maven distribution. The wrapper obtains Maven 3.10.2. The first wrapper run requires access to Maven Central. On Windows use `mvnw.cmd`; on macOS/Linux use `./mvnw` from the `server` directory.

## Run the application

After cloning the repository, start the server and client in separate terminals with these two commands. The Angular command installs the locked dependencies before starting the dev server.

```bash
# Terminal A, from the repository root (macOS/Linux)
./server/mvnw -f server/pom.xml spring-boot:run

# Terminal B, from the repository root
npm --prefix client ci && npm --prefix client start
```

Windows PowerShell equivalents:

```powershell
# Terminal A, from the repository root
.\server\mvnw.cmd -f server\pom.xml spring-boot:run

# Terminal B, from the repository root
npm --prefix client ci; if ($LASTEXITCODE -eq 0) { npm --prefix client start }
```

Open `http://localhost:4200`. The server listens on `http://localhost:8080` by default. `client/proxy.conf.json` forwards `/api` during Angular development. The server also configures CORS for `/api/**`; the default allowed origins are `http://localhost:4200` and `http://127.0.0.1:4200`. Set `labyrinth.cors.allowed-origins` to the exact origins used by another deployment.

The client links Google Fonts from `client/src/index.html`. Font files are not fetched during the production build; if they are unavailable in the browser, the CSS uses system sans-serif and monospace fallbacks.

## Build and test

Server, from `server/`:

```bash
./mvnw -B clean verify
./mvnw javadoc:javadoc
```

The Maven `verify` lifecycle runs the JUnit suite and JaCoCo report/check. The configured minimum is 80% line coverage. The latest measured result is **97.01% (1,265/1,304 lines)**. The submitted HTML report is in `docs/coverage/index.html`; regenerate it with `./mvnw -B verify` from `server/`. Generated Javadoc is in `docs/javadoc/index.html`; rebuild it with `./mvnw javadoc:javadoc`.

Client, from `client/`:

```bash
npm ci
npm run build
npm test
```

Use the committed `package-lock.json` with `npm ci` so all developers install the same dependency versions. Do not copy `node_modules` between Windows, macOS and Linux; native packages such as esbuild must be installed for the target operating system.

## Gameplay flow

1. The setup page loads the maze and level catalogues from the server.
2. Choose a player name, maze and level. A numeric seed is optional; omitting it lets the server choose the seed.
3. The server creates the session and returns its `gameId` and initial state.
4. Move with the arrow keys or WASD. The client sends one direction to the REST API and renders only the returned state; overlapping move requests are blocked while a turn is in progress.
5. The HUD shows lives, hero position `(x,y)`, turn, compass bearing, gems, level and game status. A WON or LOST state disables movement and displays a terminal result.
6. Restart reuses the current session and its original setup/seed. Abandoning the expedition deletes the session.

## REST API

All endpoints are rooted at `/api`.

| Method | Endpoint | Purpose |
|---|---|---|
| `GET` | `/api/mazes` | List available mazes (`id`, `name`, `width`, `height`). |
| `GET` | `/api/levels` | List registered levels (`id`, `name`, `enemyCount`). |
| `POST` | `/api/games` | Create a game. Request fields: `playerName`, `mazeId`, `level`, optional `seed`. Returns `201 Created` and the initial state. |
| `GET` | `/api/games/{id}` | Retrieve the authoritative game state and complete maze grid. |
| `GET` | `/api/games/{id}/hud` | Retrieve the event-projected HUD, including `levelId` and compass bearing. |
| `POST` | `/api/games/{id}/moves` | Submit one direction (`UP`, `DOWN`, `LEFT`, `RIGHT`); returns the resulting state and ordered turn events. |
| `POST` | `/api/games/{id}/restart` | Restart the session using its original setup and seed. |
| `DELETE` | `/api/games/{id}` | Delete a session; returns `204 No Content`. |

Create-game request example:

```json
{
  "playerName": "Ada",
  "mazeId": "maze-01",
  "level": "easy",
  "seed": 123
}
```

Move request example:

```json
{ "direction": "RIGHT" }
```

The move response contains `state` and `events`. The `state` object is authoritative for the board, lives, position, collected gems, turn and status. Event records are retained for turn feedback; the client does not reapply game rules from those events. The server's HUD projection is available through `GET /api/games/{id}/hud` and carries the server-computed compass `bearing` (`NORTH`, `SOUTH`, `EAST`, `WEST`, or `ARRIVED`).

Invalid moves and malformed requests return HTTP 400; unknown game, maze or level identifiers return 404; moves on a finished game return 409. Errors use Spring Problem Details with a useful `detail` when available.

## Architecture and design patterns

The server dependency direction is `api -> facade -> domain`, with infrastructure and Spring configuration wired at the composition root. Controllers call `GameFacade`, not domain objects directly. The `domain` package does not depend on Spring Web.

| Pattern | Implemented classes | What it makes easier to change |
|---|---|---|
| Builder | `GameSessionBuilder` | Assembling a validated session from player, maze, level, seed, clock and configuration inputs without a long constructor at the call site. |
| Factory Method | `AbstractLevel.createStrategy()` with `EasyLevel`, `MediumLevel`, `HardLevel` | Adding a level-specific enemy strategy by adding a concrete level creator rather than editing the engine. |
| Singleton | `GameRegistry` | Providing one explicit in-memory registry for sessions and the maze catalogue; the Spring bean exposes this instance rather than being the singleton mechanism itself. |
| Facade | `GameFacade` | Keeping REST controllers independent of engine, repository, observer and strategy details. |
| Observer | `EventPublisher`, `SimpleEventBus`, `GameObserver`, `HudProjector` | Adding an event consumer, such as HUD projection, without coupling the game engine to that consumer. |
| Strategy | `EnemyMovementStrategy`, `RandomWalkStrategy`, `GreedyChaseStrategy`, `ShortestPathChaseStrategy` | Swapping enemy movement behavior by selecting a level at game creation. |
| Adapter | `JsonMazeAdapter`, `LegacyTextMazeAdapter`, `LegacyMazeTextReader` | Loading both editor JSON mazes and the legacy text format through the `MazeSource` port. |

`GameRegistry` implements `GameRepository` directly in the delivered implementation; there is no separate in-memory repository wrapper.

## Accepted behavior and assumptions

- The full maze grid is sent to the client and rendered; fog-of-war masking is not implemented.
- All gameplay rules, enemy movement, collision handling, life changes, gem collection, win/loss decisions and compass pathfinding are server-side.
- A newly created session starts with three lives. Gem collection can increase lives, subject to the five-life cap in the game rules.
- The compass bearing is calculated by the server from a shortest walkable route to an exit. `ARRIVED` is rendered as a distinct reached-exit state, not as a rotation.
- The HUD projection is fed by domain events. The Angular client does not run a polling timer; it retrieves the projection on entry and after a completed move/restart so that the compass remains synchronized with the server projection.
- The server applies CORS only to `/api/**`, allowing the configured origins and the methods `GET`, `POST`, `DELETE` and `OPTIONS`. The default list is intended for local Angular development; production deployments should set `labyrinth.cors.allowed-origins` to their actual client origins.

## Submission artifacts

The repository uses `docs/uml/`, `docs/javadoc/` and `docs/coverage/` for editable diagrams, their exports and generated HTML reports. The course specification also asks for `docs/report.pdf` and a presentation video; those two artifacts are excluded from this technical completion package. The project requirements checklist and implementation progress log record the verified gates and any remaining blockers.

## Team

The official course team contains exactly four registered students. The five engineering workstreams used in the project handoff are not five team members.

| Member | Name | Student ID |
|---|---|---|
| 1 | Anas alaa abdo | 24010004 |
| 2 | omar atia mohamed | 24010457 |
| 3 | omar mohamed abd el mohsen | 24010467 |
| 4 | Amr ahmed mahmoud | 24010479 |

**Presentation video:** not included in this technical completion package; the official course submission asks the team to provide a video of no more than 10 minutes with each member presenting.


## Procedural maze patterns

The maze catalogue now includes three deterministic generated layouts in addition to the two
file-backed mazes:

- **The Forgotten Passage** — randomized depth-first backtracking.
- **The Shifting Galleries** — randomized Prim's algorithm.
- **The Chamber Complex** — connected rooms separated by walls and doorways.

Each generated source uses a fixed seed, so the same layout is reproduced on every application
start. Generated mazes pass through the same `MazeValidator` as JSON and legacy-text mazes;
they do not bypass the required dimensions, entrance/exit, or reachability checks. The game
still uses the existing turn-based engine and server-authoritative movement rules.

### Enemy movement edge case

For Medium difficulty, when the hero is inside the sensing radius, the guardian chooses the
legal neighbouring cell with the smallest Manhattan distance to the hero. If every legal
neighbour is farther away (for example, the direct approach is blocked), it still chooses
the least-distant legal neighbour rather than remaining stationary. Equal-distance choices
use the maze's stable neighbour order. If there are no legal neighbouring cells, it stays put.
This edge-case policy is deterministic and does not introduce any new random draws.
