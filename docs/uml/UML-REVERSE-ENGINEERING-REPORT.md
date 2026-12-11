# UML Reverse-Engineering Report - The Labyrinth of Alexandria

Scope: `server/` (Spring Boot 3.5, Java 21) and `client/` (Angular 21, standalone components) of the repository snapshot dated 2026-12-10.
Principle used throughout: **the code is the source of truth**. Nothing was added, corrected or "improved" in the diagrams. No application source file was modified (verified by `diff -r` against the uploaded archive; the only additions are under `docs/uml/`).

## 1. Method and limits

| Item | Detail |
|---|---|
| What was read | Every production class under `server/src/main/java` (api, facade, config, domain.*, observer, infrastructure), `application.properties`, both maze resources, and every Angular component, service, model, template, route and proxy file. Method bodies were read, not just names. |
| Earlier audit boundary | The initial reverse-engineering pass was static and did not have the official course specification. Its test/requirements statements are historical and are superseded by section 10 below. |
| Requirements baseline | The official `2026-27 Project-Labyrinth-of-Alexandria.pdf` was later supplied and is the primary baseline. `PROJECT_REQUIREMENTS_CHECKLIST.md` records its requirements and current evidence. |
| Rendering | PlantUML 1.2025.4 + Graphviz; all 8 diagrams rendered to PNG without syntax errors. |

## 2. Diagrams produced

| File | Content |
|---|---|
| `use-case-diagram.puml` | One actor (Player), 9 UI/REST use cases (UC1-UC8 plus UC3a), 7 server-side consequence use cases, include/extend only where code branches justify them. |
| `class-diagram-backend.puml` | 91 types in 11 packages (counting `api.dto`) with verified attributes/methods; Spring `@Configuration` classes deliberately omitted (listed in a note and in section 4). |
| `component-diagram.puml` | Angular SPA, dev proxy, REST layer, facade, domain sub-packages, observer, infrastructure, config, in-memory state. |
| `sequence-start-game.puml` | From `SetupComponent.startGame()` to the HUD fetch on `GameComponent.ngOnInit`. |
| `sequence-move-hero.puml` | Full `GameEngine.play` order, client guards, response mapping, client refresh. |
| `sequence-gem-collection.puml` | Detection, state change, event, HUD projection, Angular rendering. |
| `sequence-life-loss.puml` | Well vs enemy contact (two sub-cases), shared `LifeLoss.apply`. |
| `sequence-hud-update.puml` | Backend observer push (in-process) vs Angular HTTP pull. |

## 3. Main architectural findings (verified)

1. **Layering on the server is `api -> facade -> domain`**, with `observer` and `infrastructure` as separate packages and `config` as the Spring composition root. Controllers (`GameController`, `LevelController`, `MazeController`) only hold a `GameFacade` and DTO records.
2. **`GameFacade` is a plain `final` class** (no Spring stereotype); it is created by `MazeCatalogueConfiguration.gameFacade(...)`. It depends on the concrete `HudProjector` (observer package), not on an interface.
3. **Two-step mapping to the wire format**: domain objects -> `*View` records inside `GameFacade` -> `*Response` records inside the controllers (`toResponse` static methods).
4. **`GameSession` is the aggregate** (hero, enemies, gems, maze, config, seeded `RandomSource`, status, turn). There is no server class named `GameState`; "game state" exists only as `GameStateView` / `GameStateResponse`.
5. **`GameEngine.play` order** (read from the code, lines 81-114): finished-check -> bounds/wall validation -> `incrementTurn` -> `hero.moveTo` + `HeroMoved` -> `applyHeroEffects` (cell effect, finished? return, contact resolution, else gem pickup) -> if not finished: `moveEnemies` then `resolveContact` -> if not finished: `trySpawn` -> if finished: `markEnded` + `GameEnded` -> **publish all collected events afterwards** (`events.forEach(publisher::publish)`).
6. **Events are batched, not published as they happen.** Observers always see a fully resolved turn.
7. **Life loss has one shared routine**: `LifeLoss.apply(session, cause, events)` is called from `WellEffect` (cause `"WELL"`) and from `CollisionResolver.resolveContact` (cause `"ENEMY_CONTACT"`); the engine invokes `resolveContact` up to twice per turn, once after the hero step and once after enemy movement. It decrements lives, returns the hero to the entrance, adds `LifeLost`, and finishes the game as LOST at 0 lives.
8. **Gem collection lives in `GameEngine.applyHeroEffects`** (a lambda), and `Hero.collectGem()` is the only method that raises lives (+1 up to `MAX_LIVES = 5`; the gem is counted even at the cap).
9. **The HUD is delivered by HTTP pull only.** `HudProjector` (an observer) keeps a `ConcurrentHashMap<String,Projection>`; Angular calls `GET /api/games/{id}/hud` on page entry, after every completed move, after restart and after a 409. No WebSocket, SSE or timer exists.
10. **The Angular HUD consumes the event projection after it refreshes.** Lives, position, turn, gems, level, status and bearing are rendered from `GameHudModel` when available; current `GameState` values are a fallback while the projection loads or if its request fails.
11. **State storage is in memory only**: `GameRegistry.sessions` and `HudProjector.projections`. No database; a JVM restart loses everything.
12. **Angular structure**: standalone components, routes `''` (SetupComponent), `game/:gameId` (GameComponent), `**` redirect; `GameApiService` (HTTP), `GameStateService` (three `BehaviorSubject`s). There is no `MazeComponent`; the maze is rendered by `BoardComponent`. There are no NgModules.
13. **Dev topology**: `proxy.conf.json` forwards `/api` to `http://localhost:8080`; `environment.apiBaseUrl` is `''` (relative URLs). `WebCorsConfiguration` configures `/api/**` for the configured origins (localhost and 127.0.0.1 on port 4200 by default).

## 4. Spring wiring (omitted from the class diagram)

| Configuration class | Beans |
|---|---|
| `GameEngineConfiguration` | `eventPublisher` (`SimpleEventBus`), `gameEngine` (`CellEffectRegistry.withDefaults()`, `new ProbabilisticGemSpawner()`, `new CollisionResolver()`, publisher, clock) |
| `LevelConfiguration` | `easyLevel`, `mediumLevel`, `hardLevel` (counts and sensing radius from properties), `levelRegistry(List<LevelDefinition>)` |
| `MazeCatalogueConfiguration` | `gameRegistry` (= `GameRegistry.getInstance()`), `mazeCatalogue`, `hudProjector` (also calls `eventPublisher.subscribe`), `gameFacade` |
| `RandomnessConfiguration` | `clock` (UTC), `randomSourceFactory`, `seedProvider`, `gameConfig` (probability 0.15, max 3), `sessionBuilderSupplier` |

## 5. Design pattern verification

Evidence is `file:line` relative to `server/src/main/java/com/alexu/cse223/labyrinth/`.

### 5.1 Factory Method - implemented, as a variant

| Aspect | Finding |
|---|---|
| Participants | Creator interface `LevelDefinition` (`createStrategy()`, `LevelDefinition.java:39`); abstract creator `AbstractLevel` (abstract `createStrategy()`, `AbstractLevel.java:72`); concrete creators `EasyLevel` (`new RandomWalkStrategy()`, line 20), `MediumLevel` (`new GreedyChaseStrategy(sensingRadius)`, line 31), `HardLevel` (`new ShortestPathChaseStrategy()`, line 20). Product interface `EnemyMovementStrategy`. |
| Client | `GameSessionBuilder.placeEnemies` calls `level.createStrategy()` once per enemy (`GameSessionBuilder.java:223`). |
| Responsibility | Chooses which enemy movement behaviour a level produces. |
| Deviation | In the classic GoF form the creator also owns a template operation that calls the factory method. Here the creator only exposes id/name/enemyCount plus the factory method, and an external class (the builder) is the caller. It is a polymorphic factory-method hierarchy without a template method. |

### 5.2 Builder - implemented, simplified (no Director, no Builder interface)

| Aspect | Finding |
|---|---|
| Participants | `GameSessionBuilder` (fluent `withId`, `withPlayerName`, `withMaze`, `withLevel`, `withSeed`, `withConfig`, `build()`), product `GameSession`. |
| Evidence | `GameSessionBuilder.java:155` `build()`: validates, resolves the seed via `SeedProvider` when null, creates the `RandomSource`, builds `GameSetup`, places enemies, calls `new GameSession(...)`. One-shot guard `built` / `ensureNotBuilt()`. A `Supplier<GameSessionBuilder>` bean (`RandomnessConfiguration`) hands out a fresh builder per game (used in `GameFacade.startGame` and `restart`). |
| Deviation | No Director class and no abstract builder interface; the facade acts as the director. |

### 5.3 Singleton - implemented

| Aspect | Finding |
|---|---|
| Participants | `GameRegistry` (private constructor `GameRegistry.java:27`, `private static volatile GameRegistry instance` line 22, double-checked-locking `getInstance()`). |
| Integration | `MazeCatalogueConfiguration.gameRegistry()` returns `GameRegistry.getInstance()` (line 23), so Spring exposes the instance but the singleton mechanism is the class itself. |
| Note | The singleton has two roles: session repository (`implements GameRepository`, line 20) and owner of the `MazeCatalogue`, which it builds in its private constructor with hard-coded `JsonMazeAdapter("mazes/maze-01.json")` and `LegacyTextMazeAdapter("mazes/maze-02.txt")`. |

### 5.4 Facade - implemented

| Aspect | Finding |
|---|---|
| Participants | `GameFacade` (`GameFacade.java:33`); clients `GameController` (`GameController.java:28`), `LevelController`, `MazeController`. |
| Evidence | Controllers import only facade views/exceptions and DTOs; all orchestration (catalogue lookup, builder, repository, engine, HUD query, event-to-view mapping) sits in `startGame` (line 83), `move` (line 107), `restart`, `deleteGame`, `getGame`, `getHud`. |
| Note | The facade depends on the concrete `HudProjector` class and on many domain types; it hides the engine/repository/builder from the REST layer but is not itself behind an interface. |

### 5.5 Observer - implemented

| Aspect | Finding |
|---|---|
| Participants | Subject interface `EventPublisher` (`subscribe`, `unsubscribe`, `publish`); concrete subject `SimpleEventBus` (`CopyOnWriteArrayList<GameObserver>`, `SimpleEventBus.java:16`, `publish` line 29, catches `RuntimeException` per observer); observer interface `GameObserver.onEvent(DomainEvent)`; concrete observer `HudProjector` (`HudProjector.java:27`, `onEvent` line 42). Event types: `GameStarted`, `HeroMoved`, `TeleportedThroughLoophole`, `LifeLost`, `GemCollected`, `GemSpawned`, `GameEnded`, `GameDeleted`. |
| Wiring | `eventPublisher.subscribe(projector)` in `MazeCatalogueConfiguration.java:37`. Publishers: `GameEngine.start`, `GameEngine.play` (line 113), `GameFacade.deleteGame`. |
| Notes | Push model, synchronous, same thread as the HTTP request. Only one production observer exists (test code adds a `RecordingObserver`). `EventPublisher.unsubscribe` is used only in a test. |

### 5.6 Strategy - implemented

| Aspect | Finding |
|---|---|
| Participants | Strategy interface `EnemyMovementStrategy.nextPosition(MovementContext)`; context `Enemy` (`Enemy.java:13` field, `chooseNext` line 52 delegates); concrete strategies `RandomWalkStrategy`, `GreedyChaseStrategy(radius)`, `ShortestPathChaseStrategy` (uses `PathFinder.shortestPath`). |
| Selection | Per level, at game creation, through `LevelDefinition.createStrategy()` (see 5.1). Strategies are instantiated per enemy. |
| Note | `Enemy.changeStrategy(...)` exists but is called only from tests; strategies are never swapped at runtime in production code. |

### 5.7 Adapter - implemented

| Aspect | Finding |
|---|---|
| Participants | Target port `MazeSource` (`sourceName()`, `load(): MazeDefinition`); adapters `JsonMazeAdapter` (`JsonMazeAdapter.java:23`, reads `EditorMazeFile` with Jackson, `load()` line 59) and `LegacyTextMazeAdapter` (`LegacyTextMazeAdapter.java:21`, delegates to `LegacyMazeTextReader.read`, `load()` line 52); client `MazeCatalogue` (`source.load()`, `MazeCatalogue.java:59`). |
| Responsibility | Convert two foreign maze formats (editor JSON with `portals`, legacy text with `LOOP` lines and 1-based coordinates) into the domain `MazeDefinition`. |
| Note | Adaptees are file formats read from the classpath; there is no network integration. |

Additional (not required) constructs observed: a registry-style `CellEffectRegistry` mapping `CellType` to `CellEffect` handlers, ports-and-adapters style interfaces (`RandomSource`, `RandomSourceFactory`, `SeedProvider`, `GameRepository`), static utility classes `LifeLoss` and `PathFinder`.

## 6. Requirements comparison (baseline: README + analysis brief)

### 6.1 Implemented

- Maze catalogue with two maze formats loaded through adapters (`maze-01` JSON, `maze-02` legacy text), validated by `MazeValidator` (size 8..40, reachable exits, loophole pairing).
- Level catalogue (easy/medium/hard), at least two enemies per level, level-specific movement strategy.
- Start game (name, maze, level, optional seed) with seeded randomness; omitted seed resolved by `ClockSeedProvider`.
- Hero starts with 3 lives, cap 5; wells and enemy contact remove a life and return the hero to the entrance; gems add a life (capped); loopholes teleport to the paired cell; exit wins; zero lives loses.
- Probabilistic gem spawning (probability 0.15, max 3 simultaneous, configurable).
- Event-driven HUD projection with a server-computed compass bearing.
- REST API: 8 endpoints, `ProblemDetail` errors (400/404/409).
- Angular client: setup page, game page, board, HUD, keyboard (arrows/WASD) and on-screen controls, one-request-at-a-time guard, restart, abandon.
- All seven required patterns present (section 5).

### 6.2 Partially implemented or implemented differently

| Topic | Observation |
|---|---|
| "Event-fed HUD" | The initial snapshot consumed only bearing and level. This completion updates Angular to consume the full event projection for HUD values, with state as a temporary fallback. |
| Factory Method | No template method on the creator (section 5.1). |
| Builder | No Director/interface (section 5.2). |
| Observer | One production observer; events delivered after the turn, not at the moment each change occurs. |
| Singleton | Combines session store and maze-catalogue ownership with hard-coded maze sources. |
| Gem collection event consumers | `GemCollected` updates projected lives and gem count; Angular now displays those projected fields when available. |
| Coverage gate | Initially unverified; the current execution result is recorded in section 10. |

### 6.3 Missing / not implemented (as stated by README or observed)

- Fog-of-war masking (README: not implemented; the complete grid is sent on every state response).
- Persistence, leaderboard, push notifications, maze editor.
- Persistence, leaderboard, push notifications, maze editor (outside the required core scope).

### 6.4 Differences between the brief's expectations and the actual architecture

| Brief wording | Actual |
|---|---|
| `MazeComponent` | `BoardComponent` (`features/game/board.component.ts`). |
| Angular modules | None; standalone components with `provideRouter`/`provideHttpClient`. |
| `GameState` model (backend) | `GameSession` aggregate; `GameStateView`/`GameStateResponse` are projections. |
| "Maze selection and loading" during start game | Mazes are loaded once at startup (`GameRegistry` constructor -> `MazeCatalogue.loadAll()`); start game only calls `MazeCatalogue.find(id)`. |
| "Strategy selection" in start game | Happens inside `GameSessionBuilder.placeEnemies` via `level.createStrategy()`, not in the facade. |
| HUD "update after events" | The projection is updated synchronously on the server; Angular re-fetches over HTTP. |
| Observer location | `HudProjector` is in package `observer`, not under `domain`. |

## 7. Behaviour that cannot be confidently determined or deserves attention

These are observations from reading the code; none was executed.

1. **Multiple life losses in one turn are possible by construction.** After a well or hero-step collision the hero is at `maze.entrance()`; `ENTRANCE` is enemy-passable, so an enemy may move onto it in the same turn and trigger a second `LifeLost`. Whether this occurs in practice depends on enemy positions and was not tested.
2. **Compass bearing and wells.** `HudProjector.bearing` runs a BFS over `isHeroWalkable()` cells, and `WELL` is hero-walkable, so the suggested direction can lead through a well. Loophole handling uses the partner as the destination. Correctness of the bearing in all mazes is not established.
3. **Unexpected server exceptions.** `GameFacade.getHud` can throw `IllegalStateException` if no projection exists, and `GameRegistry.save` throws it on an id collision. `ApiExceptionHandler.handleUnexpected` logs the cause and returns a generic structured 500 ProblemDetail without exposing a stack trace.
4. **Concurrency.** `GameRegistry` and `HudProjector` use concurrent maps, but `GameSession`/`GameEngine.play` are not synchronized. The Angular client blocks overlapping moves (`isMoving`); the API itself does not. Not covered by any requirement in the baseline.
5. **Production-unused methods** (only referenced by tests or not at all): `Enemy.changeStrategy`, `GameSession.contextFor` (the engine builds its own `MovementContext` in `moveEnemies`), `GameSession.finish(GameStatus, Instant)`, `Hero.isAlive`, `CellEffectRegistry.withDefaultsAnd`, `EventPublisher.unsubscribe`. They are shown in the class diagram because they exist; their lack of production use is only noted here.
6. **Restart semantics.** `GameFacade.restart` builds a new session with the same id, player, maze, level and seed, calls `GameRepository.replace`, then `GameEngine.start` (which republishes `GameStarted`). No "restart" event exists; the projection is simply overwritten.
7. **Test status.** Test sources exist for API, creation, engine, events, model, strategy, infrastructure and observer packages, and for Angular services/components, but no run results were available.

## 8. Consistency check performed

| Check | Result |
|---|---|
| Every type in the class diagram exists as `class`/`interface`/`enum`/`record` in `server/src/main/java` | 91 of 91 found (script-checked) |
| Every method and attribute listed per class exists in that class's source | 0 mismatches (script-checked) |
| Every method name used in the five sequence diagrams exists in the Java or TypeScript sources | All resolved (two reported tokens were `\n` artefacts of label text, not names) |
| Relationship claims | Checked by reading constructors/fields (associations, compositions) and method bodies (dependencies, `<<create>>`). Multiplicities: `0..*`/`1` taken from collection vs single fields; `GameSession -> Enemy` is `0..*` because the session constructor does not enforce the level's minimum of two. |
| Frontend/backend boundary | Only HTTP/JSON crosses it; sequence diagrams show the Angular service -> controller hop explicitly. |
| Diagram-to-diagram consistency | Event names, method names and flow order are identical across move, gem, life-loss and HUD diagrams. |
| Source unchanged | `diff -r` of the extracted archive versus the working tree shows only the new files under `docs/uml/`. |
| PlantUML syntax | All 8 `.puml` files render with PlantUML 1.2025.4 without errors; each contains exactly one `@startuml/@enduml` pair. |

## 10. Re-audit against the official specification and current execution

The source archive and official 10-page college specification were available for this pass. The original project source was preserved; the existing `client/package-lock.json` delta was present in the supplied archive and left intact.

| Check | Current result |
|---|---|
| Backend compile and `mvn verify` | **Passed** on JDK 25 (the project targets Java 21): 278 tests, 0 failures, 0 errors, 0 skipped; packaged JAR built; configured JaCoCo gate passed. |
| Server line coverage | **97.01%**: 1,265 of 1,304 lines covered in `server/target/site/jacoco/jacoco.xml` . |
| Angular unit tests | **Passed**: 8 spec files and 40 tests. |
| Javadoc | `mvn javadoc:javadoc` completed successfully after documenting all public declarations. A source scan found 0 of 190 public declarations without a Javadoc block. |
| CORS description | README corrected to match `WebCorsConfiguration`: `/api/**`, configurable allowlist, local defaults. |
| Angular HUD integration | HUD consumes projected lives, position, turn, gems, level and status, with authoritative game state as a temporary fallback. |
| Error response description | HUD-projection failures are mapped by `handleUnexpected` to a structured generic 500 response; the older sequence note was corrected. |
| Compass description | `HudProjector` searches safe walkable cells, excludes wells and follows loophole partners; the sequence note was corrected. |
| Use-case detail | `use-case-diagram.puml` is accompanied by `USE_CASE_SCENARIO.md`, which records the play-one-turn flow and alternatives without crowding the diagram. |

The above execution results establish the current baseline. Coverage and tests must be rerun after any subsequent executable-code change. The user explicitly excluded the final PDF report and presentation/demo video; neither is generated by this work.

## 9. Generated files

```
docs/uml/
  use-case-diagram.puml            rendered/use-case-diagram.png
  class-diagram-backend.puml       rendered/class-diagram-backend.png   (approx. 6100 x 4600 px)
  component-diagram.puml           rendered/component-diagram.png
  sequence-start-game.puml         rendered/sequence-start-game.png
  sequence-move-hero.puml          rendered/sequence-move-hero.png
  sequence-gem-collection.puml     rendered/sequence-gem-collection.png
  sequence-life-loss.puml          rendered/sequence-life-loss.png
  sequence-hud-update.puml         rendered/sequence-hud-update.png
  UML-REVERSE-ENGINEERING-REPORT.md
```

To re-render: `java -DPLANTUML_LIMIT_SIZE=32000 -jar plantuml.jar -tpng -o rendered *.puml` from `docs/uml/` (needs Graphviz `dot` for the class and component diagrams).
