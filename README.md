# The Labyrinth of Alexandria

CSE 223 – Programming II · Programming Project · Alexandria University

A turn-based maze-escape game: a **Spring Boot** REST server holds all the game rules,
and an **Angular** single-page client only renders what the server tells it.

> **Status:** project skeleton. The Spring Boot application starts and the package
> structure follows the UML package diagram. Domain logic, REST API and the Angular
> client are being added on top of it.

---

## Tech stack

| Part   | Technology                                                  |
|--------|-------------------------------------------------------------|
| Server | Java 21, Spring Boot (Spring Web MVC), Maven (wrapper included) |
| Client | Angular (SPA, MVC: components / services / typed models)    |
| Tests  | JUnit 5, Mockito, MockMvc, JaCoCo (target ≥ 80 % line coverage) |
| Docs   | UML (draw.io), Javadoc, report PDF                          |

## Prerequisites

- **JDK 17+** (`java -version`)
- **Node.js LTS + npm** (only for the client)
- Git

You do **not** need to install Maven: use the wrapper (`mvnw` / `mvnw.cmd`).

## Build and run (three commands)

```bash
# 1. get the code
git clone <repo-url> && cd labyrinth-of-alexandria

# 2. start the server  ->  http://localhost:8080
cd server && .\mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run

# 3. start the client  ->  http://localhost:4200   (in a second terminal)
cd client && npm install && npm start
```

Run the server tests and the coverage report:

```bash
cd server && .\mvnw verify
# JaCoCo HTML report: server/target/site/jacoco/index.html
```

Generate the Javadoc:

```bash
cd server && .\mvnw javadoc:javadoc
# output: server/target/reports/apidocs/index.html
```

---

## Repository layout

```
labyrinth-of-alexandria/
├── README.md
├── server/                  Spring Boot project (Maven)
│   ├── pom.xml
│   ├── mvnw, mvnw.cmd, .mvn/
│   └── src/
│       ├── main/java/com/alexu/cse223/labyrinth/
│       │   ├── ServerApplication.java
│       │   ├── api/             REST controllers, exception handler, assembler
│       │   │   └── dto/         request / response DTOs
│       │   ├── facade/          GameFacade – the only entry point into the domain
│       │   ├── observer/        HudProjector, EventLogObserver
│       │   ├── domain/          (no Spring Web imports allowed)
│       │   │   ├── model/       Maze, Hero, Enemy, Position, GameSession, ...
│       │   │   ├── engine/      GameEngine, turn rules, cell effects, gem spawner
│       │   │   ├── creation/    GameSessionBuilder, MazeCatalogue, MazeValidator
│       │   │   ├── strategy/    level + enemy movement strategies
│       │   │   ├── events/      domain events + event bus
│       │   │   └── port/        interfaces implemented outside the domain
│       │   ├── infrastructure/  adapters, in-memory repository, seeded random
│       │   └── config/          Spring wiring (composition root), properties, CORS
│       ├── main/resources/
│       │   ├── application.properties
│       │   └── mazes/           shipped mazes (at least two)
│       └── test/
│           ├── java/...         mirrors the main package structure
│           └── resources/       fixed, seeded test mazes
├── client/                  Angular application
└── docs/
    ├── uml/                 diagrams (PDF/PNG + editable .drawio sources)
    ├── javadoc/             generated Javadoc HTML (submission)
    ├── coverage/            JaCoCo HTML report (submission)
    └── report.pdf
```

## Architecture and package rules

Three layers on the server: **api → facade → domain**. Dependencies point inwards only.

| Package                | Layer          | Responsibility                                                    |
|------------------------|----------------|-------------------------------------------------------------------|
| `api`, `api.dto`       | Presentation   | HTTP only: controllers, DTOs, error mapping. Talks to `facade` only, never to `domain`. |
| `facade`               | Application    | `GameFacade`: `startGame()`, `move()`, `getHud()`, `restart()`. Returns views, never domain objects; translates domain exceptions. |
| `observer`             | Application    | Observers of domain events (HUD projection, event log).           |
| `domain.model`         | Domain         | Entities and value objects. Depends on nothing.                   |
| `domain.engine`        | Domain         | The turn loop and the rules.                                      |
| `domain.creation`      | Domain         | Builders / catalogue / maze validation (creational patterns).     |
| `domain.strategy`      | Domain         | Levels and interchangeable enemy-movement strategies.             |
| `domain.events`        | Domain         | Domain events and the publisher the engine depends on.            |
| `domain.port`          | Domain         | Interfaces (`RandomSource`, `MazeSource`, `GameRepository`, ...). |
| `infrastructure`       | Infrastructure | Implements the ports: seeded random, maze file adapters, in-memory store. |
| `config`               | Infrastructure | Composition root: wires everything; nothing depends on it.        |

Ground rules for everyone on the team:

1. `domain.*` must never import `org.springframework.web` (the domain must be playable with no server).
2. **No `Math.random()`** anywhere. Randomness comes through the `RandomSource` port so that a seed replays a game identically.
3. No game rule in TypeScript. The client only displays what the server returns.
4. The engine knows nothing about the HUD; it only publishes events.
5. New code comes with tests, written as we go.

## API documentation

### `GET /api/mazes`

Returns the available mazes in catalogue order. Each item contains `id`, `name`, `width`, and `height`; the
maze grid is not included in this catalogue summary.

### Game resources

- `POST /api/games` starts a game. The JSON body requires `playerName`, `mazeId`, and `levelId`; `seed` is
  optional. Returns `201 Created`, a `Location` header, and the generated game `id`.
- `GET /api/games/{id}` returns the current game state, including the maze tiles, hero, enemies, and gems.
- `POST /api/games/{id}/moves` accepts `{"direction":"UP"}` (also `DOWN`, `LEFT`, or `RIGHT`) and returns the
  updated game state. An illegal move returns `400` without advancing the turn; a move after the game ends
  returns `409`.
- `GET /api/games/{id}/hud` returns the player, status, and current score summary, including elapsed seconds.
- `POST /api/games/{id}/restart` restarts the same game with its original setup and seed, returning its initial
  state.
- `DELETE /api/games/{id}` removes the game and returns `204 No Content`.

Errors use Spring's structured Problem Details response with `400` for invalid input, `404` for unknown maze,
level, or game IDs, and `409` for operations that conflict with a finished game.

## Assumptions and design decisions

_To be completed (e.g. fog-of-war or not, compass bearing type, number of enemies per level)._

## Team

| Member | Name | Student ID |
|--------|------------|------------|
| 1  | Anas alaa abdo | 24010004 |
| 2  | omar atia mohamed | 24010457 |
| 3  | omar mohamed abd el mohsen | 24010467 |
| 4  | Amr ahmed mahmoud | 24010479 |
