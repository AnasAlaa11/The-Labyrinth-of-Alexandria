# The Labyrinth of Alexandria

CSE 223 - Programming II - Alexandria University

A turn-based maze-escape game. The Spring Boot server owns the game rules and authoritative state; the Angular single-page client renders the maze, controls and event-fed HUD.

## Current project state

The repository contains the Spring Boot domain/engine, REST API, registered levels and maze adapters, plus the Angular setup/game/board/HUD application. Automated server and client verification must be run on a machine with Maven Central and npm registry access; see the engineer handoff/release test report for the exact verification status of this snapshot. The JaCoCo 80% line-coverage gate is configured, but a configured gate is not evidence that the threshold has passed.

## Technology and prerequisites

| Area | Version / tool |
|---|---|
| Server runtime/compiler | **JDK 21** (the Maven compiler uses `--release 21`) |
| Spring Boot | 3.5.0 |
| Maven | Maven Wrapper 3.3.4; downloads Maven 3.10.2 when first run |
| Client runtime | Node.js 20.19+, 22.12+, or 24.x; npm 10+ |
| Angular | 21.2.27 |
| TypeScript | 5.9.3 |
| Tests | JUnit 5, Spring Test/MockMvc, Mockito, JaCoCo; Angular tests use Vitest |

**Java compatibility note:** the course requires Java 17 or newer, and JDK 21 satisfies that requirement. This repository currently compiles with `maven.compiler.release=21`, so JDK 17 alone is not sufficient. Install and select JDK 21 for both `java` and `javac`; do not change only the IDE runtime while leaving Maven on another JDK. Confirm with `java -version` and `javac -version` before building.

You do not need a separately installed Maven distribution. The wrapper obtains Maven 3.10.2. The first wrapper run requires access to Maven Central. On Windows use `mvnw.cmd`; on macOS/Linux use `./mvnw` from the `server` directory.

## Run the application

After cloning the repository, use three commands. Run the server and client in separate terminals; the client command is the third command.

```bash
# 1. Clone the project
 git clone <repository-url> && cd labyrinth-of-alexandria

# 2. Terminal A: start Spring Boot (macOS/Linux)
 cd server && ./mvnw spring-boot:run

# 3. Terminal B, from the repository root: install and start Angular
 cd client && npm ci && npm start
```

Windows PowerShell equivalents:

```powershell
# Terminal A, from the repository root
cd server
.\mvnw.cmd spring-boot:run

# Terminal B, from the repository root
cd client
npm ci
npm start
```

Open `http://localhost:4200`. The server listens on `http://localhost:8080` by default. `client/proxy.conf.json` proxies `/api` to the local server for Angular development. The proxy is configured for the development serve target; no production CORS policy is declared in the server. A separately hosted production client therefore needs a same-origin reverse proxy or an explicitly configured server CORS policy.

## Build and test

Server, from `server/`:

```bash
./mvnw -B clean verify
./mvnw javadoc:javadoc
```

The Maven `verify` lifecycle runs the JUnit suite and JaCoCo report/check. The configured line-coverage minimum is 80%. The generated HTML report is `server/target/site/jacoco/index.html`; the Javadoc output is `server/target/reports/apidocs/index.html`.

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
- The dev proxy is the only cross-origin development configuration. Production hosting must provide same-origin routing or a CORS policy.

## Submission artifacts

The repository reserves `docs/uml/`, `docs/javadoc/` and `docs/coverage/` for their editable/exported diagrams and generated HTML reports. The final report belongs at `docs/report.pdf`. These generated artifacts must be produced from the final source revision; do not copy stale `target/` output into the submission. The independent Engineer 5 handoff/release evidence records which gates were actually run and which remain blocked.

## Team

The official course team contains exactly four registered students. The five engineering workstreams used in the project handoff are not five team members.

| Member | Name | Student ID |
|---|---|---|
| 1 | Anas alaa abdo | 24010004 |
| 2 | omar atia mohamed | 24010457 |
| 3 | omar mohamed abd el mohsen | 24010467 |
| 4 | Amr ahmed mahmoud | 24010479 |

**Presentation video:** pending - replace this placeholder with the team's submitted video link when available. The official deliverable is a video of no more than 10 minutes with every member presenting.
