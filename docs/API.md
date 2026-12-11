# The Labyrinth of Alexandria - REST API

All rules of the game live on the server. The Angular client only sends moves and draws what the server returns.

* Base URL (development): `http://localhost:8080`. With `npm start` the Angular dev server forwards `/api/**` to it (`client/proxy.conf.json`), so the client simply calls `/api/...`.
* Bodies are JSON (`Content-Type: application/json`, UTF-8). Resources are under `/api`.
* There is no login. A game is identified by the `gameId` returned when it is created.
* The server keeps games in memory; restarting the server forgets them.
* Coordinates: `x` is the column and `y` the row, both 0-based. `(0,0)` is the top-left cell, `y` grows downwards. `maze.tiles[y][x]` is the cell at `(x, y)`.
* Enumerations (always upper case):
  * cell type: `WALL`, `FLOOR`, `ENTRANCE`, `EXIT`, `WELL`, `LOOPHOLE`
  * game status: `IN_PROGRESS`, `WON`, `LOST`
  * direction: `UP`, `DOWN`, `LEFT`, `RIGHT` (the server accepts any letter case)
  * compass bearing in the HUD: `NORTH`, `SOUTH`, `EAST`, `WEST`, `ARRIVED`
* CORS: browser pages served from the origins in `labyrinth.cors.allowed-origins` (default `http://localhost:4200` and `http://127.0.0.1:4200`) may call the API. Methods: GET, POST, DELETE, OPTIONS. The `Location` header is readable by the browser.

| # | Method and path | Purpose | Success |
|---|-----------------|---------|---------|
| 1 | `GET /api/mazes` | list the mazes | 200 |
| 2 | `GET /api/levels` | list the difficulty levels | 200 |
| 3 | `POST /api/games` | start a game | 201 |
| 4 | `GET /api/games/{id}` | read the current state of a game | 200 |
| 5 | `POST /api/games/{id}/moves` | play one turn | 200 |
| 6 | `GET /api/games/{id}/hud` | read the HUD (lives, compass, score) | 200 |
| 7 | `POST /api/games/{id}/restart` | restart a game | 200 |
| 8 | `DELETE /api/games/{id}` | delete a game | 204 |

## Error responses

Every error has the same JSON body (RFC 9457 "problem detail"). Clients should show `detail`.

```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "Game 'zzz' was not found",
  "instance": "/api/games/zzz"
}
```

| Status | When | Example `detail` |
|--------|------|------------------|
| 400 Bad Request | blank or missing field, unknown direction, move into a wall or off the grid, malformed or missing JSON body | `playerName must not be blank`, `unknown direction: 'sideways'`, `cannot move UP from Position[x=1, y=1]: wall`, `Request body is missing or malformed` |
| 404 Not Found | unknown game, maze or level; unknown URL | `Game 'zzz' was not found`, `Maze 'nope' was not found`, `Level 'insane' was not found` |
| 405 Method Not Allowed | wrong HTTP method for a URL (text written by Spring) | |
| 409 Conflict | a move on a game that is already `WON` or `LOST` | `game bff07de9-b34a-47a2-890c-01d6570e69e2 is already finished: WON` |
| 415 Unsupported Media Type | body is not JSON (text written by Spring) | |
| 500 Internal Server Error | unexpected server problem; the message is always generic, the real cause is only in the server log | `Unexpected server error` |

A rejected move (400) or a move on a finished game (409) never changes the game: the turn counter stays the same and no random number is drawn.

---

## 1. GET /api/mazes

Lists the mazes a game can be played on. The tiles are not included; they come with the game state.

**Request body:** none

**Response 200:**

```json
[
  {
    "id": "maze-01",
    "name": "The Great Library",
    "width": 15,
    "height": 11
  },
  {
    "id": "maze-02",
    "name": "The Old Cistern",
    "width": 12,
    "height": 11
  }
]
```

## 2. GET /api/levels

Lists the difficulty levels. `id` is the value to send as `level` when starting a game; `enemyCount` is the number of enemies.

**Request body:** none

**Response 200:**

```json
[
  {
    "id": "easy",
    "name": "Easy",
    "enemyCount": 2
  },
  {
    "id": "hard",
    "name": "Hard",
    "enemyCount": 4
  },
  {
    "id": "medium",
    "name": "Medium",
    "enemyCount": 3
  }
]
```

## 3. POST /api/games

Starts a new game: the hero stands on the maze entrance with 3 lives, the turn counter is 0 and the enemies are placed by the server.

**Request body:**

| Field | Type | Required | Meaning |
|-------|------|----------|---------|
| `playerName` | string | yes | not blank |
| `mazeId` | string | yes | an `id` from `GET /api/mazes` |
| `level` | string | yes | an `id` from `GET /api/levels` (the server also accepts the name `levelId`) |
| `seed` | integer | no | same seed + same moves = same game. If omitted, the server chooses one and returns it. Keep it below 2^53 so JavaScript can hold it exactly. |

```json
{
  "playerName": "Omar",
  "mazeId": "maze-01",
  "level": "easy",
  "seed": 1
}
```

**Response 201 Created** (header `Location: /api/games/{gameId}`):

```json
{
  "gameId": "89cd8a37-a517-4e2e-95c1-86127e0a8467",
  "playerName": "Omar",
  "levelId": "easy",
  "seed": 1,
  "status": "IN_PROGRESS",
  "turn": 0,
  "hero": {
    "x": 1,
    "y": 1,
    "lives": 3,
    "gemsCollected": 0
  },
  "enemies": [
    {
      "id": 1,
      "position": {
        "x": 4,
        "y": 3
      }
    },
    {
      "id": 2,
      "position": {
        "x": 13,
        "y": 4
      }
    }
  ],
  "gems": [],
  "maze": {
    "id": "maze-01",
    "name": "The Great Library",
    "width": 15,
    "height": 11,
    "tiles": [
      ["WALL", "WALL", "WALL", "WALL", "WALL", "WALL", "WALL", "WALL", "WALL", "WALL", "WALL", "WALL", "WALL", "WALL", "WALL"],
      ["WALL", "ENTRANCE", "FLOOR", "FLOOR", "FLOOR", "FLOOR", "WALL", "FLOOR", "FLOOR", "FLOOR", "FLOOR", "FLOOR", "FLOOR", "FLOOR", "WALL"],
      ["WALL", "FLOOR", "WALL", "WALL", "WALL", "FLOOR", "WALL", "FLOOR", "WALL", "WALL", "WALL", "WALL", "WALL", "FLOOR", "WALL"],
      ["WALL", "FLOOR", "WALL", "FLOOR", "FLOOR", "FLOOR", "WALL", "FLOOR", "WALL", "FLOOR", "FLOOR", "FLOOR", "WALL", "FLOOR", "WALL"],
      ["WALL", "FLOOR", "WALL", "FLOOR", "WALL", "WALL", "WALL", "FLOOR", "WALL", "FLOOR", "WALL", "FLOOR", "WALL", "FLOOR", "WALL"],
      ["WALL", "FLOOR", "WALL", "FLOOR", "FLOOR", "FLOOR", "FLOOR", "FLOOR", "WALL", "FLOOR", "WALL", "FLOOR", "LOOPHOLE", "FLOOR", "WALL"],
      ["WALL", "FLOOR", "WALL", "WALL", "WALL", "WALL", "WALL", "WALL", "WALL", "FLOOR", "WALL", "WALL", "WALL", "FLOOR", "WALL"],
      ["WALL", "FLOOR", "FLOOR", "FLOOR", "WELL", "FLOOR", "FLOOR", "FLOOR", "FLOOR", "FLOOR", "WALL", "FLOOR", "FLOOR", "FLOOR", "WALL"],
      ["WALL", "WALL", "WALL", "FLOOR", "WALL", "WALL", "WALL", "WALL", "WALL", "FLOOR", "WALL", "FLOOR", "WALL", "FLOOR", "WALL"],
      ["WALL", "LOOPHOLE", "FLOOR", "FLOOR", "WALL", "FLOOR", "FLOOR", "FLOOR", "FLOOR", "FLOOR", "WALL", "FLOOR", "FLOOR", "EXIT", "WALL"],
      ["WALL", "WALL", "WALL", "WALL", "WALL", "WALL", "WALL", "WALL", "WALL", "WALL", "WALL", "WALL", "WALL", "WALL", "WALL"]
    ]
  }
}
```

Fields: `hero.lives` is 0-5, `enemies[].position` and `gems[]` are cells, `turn` counts accepted moves, `status` is the game status. `levelId` is the level that was chosen.

**Errors:** 400 (blank `playerName`, `mazeId` or `level`, bad JSON), 404 (unknown maze or level).

## 4. GET /api/games/{id}

Returns the current state of a game. The body has exactly the same shape as the 201 response above. Example after the hero moved one step down (the `maze` block is shortened here; it is the same as in the `POST /api/games` example):

**Request body:** none

**Response 200:**

```json
{
  "gameId": "89cd8a37-a517-4e2e-95c1-86127e0a8467",
  "playerName": "Omar",
  "levelId": "easy",
  "seed": 1,
  "status": "IN_PROGRESS",
  "turn": 1,
  "hero": {
    "x": 1,
    "y": 2,
    "lives": 3,
    "gemsCollected": 0
  },
  "enemies": [
    {
      "id": 1,
      "position": {
        "x": 3,
        "y": 3
      }
    },
    {
      "id": 2,
      "position": {
        "x": 13,
        "y": 3
      }
    }
  ],
  "gems": [],
  "maze": { "...": "same maze block as in the POST /api/games example" }
}
```

**Errors:** 404 (unknown game).

## 5. POST /api/games/{id}/moves

Plays one turn: the hero steps, the cell effect is applied, the enemies move, and a gem may appear. Returns the new state and the events of this turn in the order they happened.

**Request body:**

```json
{ "direction": "DOWN" }
```

**Response 200** (the example is a plain step; `maze` is shortened here, it is the same as in the POST /api/games example):

```json
{
  "state": {
    "gameId": "89cd8a37-a517-4e2e-95c1-86127e0a8467",
    "playerName": "Omar",
    "levelId": "easy",
    "seed": 1,
    "status": "IN_PROGRESS",
    "turn": 1,
    "hero": {
      "x": 1,
      "y": 2,
      "lives": 3,
      "gemsCollected": 0
    },
    "enemies": [
      {
        "id": 1,
        "position": {
          "x": 3,
          "y": 3
        }
      },
      {
        "id": 2,
        "position": {
          "x": 13,
          "y": 3
        }
      }
    ],
    "gems": [],
    "maze": { "...": "same maze block as in the POST /api/games example" }
  },
  "events": [
    {
      "type": "HeroMoved",
      "turn": 1,
      "data": {
        "from": {
          "x": 1,
          "y": 1
        },
        "to": {
          "x": 1,
          "y": 2
        }
      }
    }
  ]
}
```

`events[].data` depends on `type`:

| `type` | `data` |
|--------|--------|
| `HeroMoved` | `from {x,y}`, `to {x,y}` |
| `TeleportedThroughLoophole` | `from {x,y}`, `to {x,y}` |
| `LifeLost` | `cause` (`WELL` or `ENEMY_CONTACT`), `livesRemaining`, `respawn {x,y}` |
| `GemCollected` | `at {x,y}`, `livesRemaining`, `gemsCollected` |
| `GemSpawned` | `at {x,y}` |
| `GameEnded` | `result` (`WON` or `LOST`), `score {gemsCollected, turns, livesRemaining, elapsedSeconds}` |

Real `events` arrays (the `state` part is left out):

*Stepping into the well* (seed 1, turn 9): the hero loses a life and returns to the entrance; a gem spawned at the end of the turn.

```json
[
  {
    "type": "HeroMoved",
    "turn": 9,
    "data": {
      "from": {
        "x": 3,
        "y": 7
      },
      "to": {
        "x": 4,
        "y": 7
      }
    }
  },
  {
    "type": "LifeLost",
    "turn": 9,
    "data": {
      "cause": "WELL",
      "livesRemaining": 2,
      "respawn": {
        "x": 1,
        "y": 1
      }
    }
  },
  {
    "type": "GemSpawned",
    "turn": 9,
    "data": {
      "at": {
        "x": 3,
        "y": 1
      }
    }
  }
]
```

*Walking through a loophole* (seed 2, turn 12): the hero ends on the partner loophole.

```json
[
  {
    "type": "HeroMoved",
    "turn": 12,
    "data": {
      "from": {
        "x": 2,
        "y": 9
      },
      "to": {
        "x": 1,
        "y": 9
      }
    }
  },
  {
    "type": "TeleportedThroughLoophole",
    "turn": 12,
    "data": {
      "from": {
        "x": 1,
        "y": 9
      },
      "to": {
        "x": 12,
        "y": 5
      }
    }
  }
]
```

*Meeting an enemy* (seed 5, turn 13):

```json
[
  {
    "type": "HeroMoved",
    "turn": 13,
    "data": {
      "from": {
        "x": 12,
        "y": 5
      },
      "to": {
        "x": 13,
        "y": 5
      }
    }
  },
  {
    "type": "LifeLost",
    "turn": 13,
    "data": {
      "cause": "ENEMY_CONTACT",
      "livesRemaining": 2,
      "respawn": {
        "x": 1,
        "y": 1
      }
    }
  }
]
```

*Reaching the exit* (seed 2, turn 17): `GameEnded` is always the last event, and the game status becomes `WON`.

```json
[
  {
    "type": "HeroMoved",
    "turn": 17,
    "data": {
      "from": {
        "x": 13,
        "y": 8
      },
      "to": {
        "x": 13,
        "y": 9
      }
    }
  },
  {
    "type": "GameEnded",
    "turn": 17,
    "data": {
      "result": "WON",
      "score": {
        "gemsCollected": 0,
        "turns": 17,
        "livesRemaining": 3,
        "elapsedSeconds": 0
      }
    }
  }
]
```

**Errors:**

* 400 - unknown direction, or the target cell is a wall or outside the maze (nothing changes).
* 404 - unknown game.
* 409 - the game is already finished.

```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "game bff07de9-b34a-47a2-890c-01d6570e69e2 is already finished: WON",
  "instance": "/api/games/bff07de9-b34a-47a2-890c-01d6570e69e2/moves"
}
```

## 6. GET /api/games/{id}/hud

Returns the HUD that the server keeps up to date from the game events: lives, gems, the hero position, the turn counter, the compass and the score. Call it after every move.

`bearing` is the first step of the shortest safe route to the nearest exit (walls and wells are never part of the route; a loophole counts as a shortcut): `NORTH`, `SOUTH`, `EAST` or `WEST`; `ARRIVED` when the hero stands on an exit. `levelId` is the level of the game. `score.elapsedSeconds` is the game time in whole seconds.

**Request body:** none

**Response 200** (after the well example above):

```json
{
  "gameId": "89cd8a37-a517-4e2e-95c1-86127e0a8467",
  "playerName": "Omar",
  "levelId": "easy",
  "status": "IN_PROGRESS",
  "lives": 2,
  "position": {
    "x": 1,
    "y": 1
  },
  "bearing": "SOUTH",
  "gems": 0,
  "turns": 9,
  "score": {
    "gemsCollected": 0,
    "turns": 9,
    "livesRemaining": 2,
    "elapsedSeconds": 0
  }
}
```

After winning:

```json
{
  "gameId": "bff07de9-b34a-47a2-890c-01d6570e69e2",
  "playerName": "Omar",
  "levelId": "easy",
  "status": "WON",
  "lives": 3,
  "position": {
    "x": 13,
    "y": 9
  },
  "bearing": "ARRIVED",
  "gems": 0,
  "turns": 17,
  "score": {
    "gemsCollected": 0,
    "turns": 17,
    "livesRemaining": 3,
    "elapsedSeconds": 0
  }
}
```

**Errors:** 404 (unknown game).

## 7. POST /api/games/{id}/restart

Puts the same game (same `gameId`, same `seed`, same maze and level) back to its start: turn 0, 3 lives, no gems, the same enemy start cells. Returns the new state, which has the same shape as the response of `POST /api/games` (same seed means same enemy positions). Read the HUD again afterwards.

**Request body:** none

**Response 200:** the game state (shortened to the changed values):

```json
{
  "turn": 0,
  "hero": {
    "x": 1,
    "y": 1,
    "lives": 3
  },
  "seed": 1
}
```

**Errors:** 404 (unknown game).

## 8. DELETE /api/games/{id}

Deletes the game and its HUD.

**Request body:** none

**Response 204 No Content** (empty body).

**Errors:** 404 (unknown game; the client treats it as "already gone").

---

## Ready-made scenarios for testing the screens

All of them use `maze-01`, level `easy`. The moves are sent one by one to `POST /api/games/{id}/moves`. `xN` means "N times in a row". The same seed always gives the same game.

| What to see | Seed | Moves | Result |
|-------------|------|-------|--------|
| Compass and plain steps | any | `DOWN x6` | hero walks down the left corridor, `bearing` stays `SOUTH` |
| Well: life lost, back to entrance | 1 | `DOWN x6, RIGHT x3` | turn 9: `LifeLost` with `cause: WELL`, lives 2, hero on `(1,1)` |
| Loophole teleport | 1 | `DOWN x6, RIGHT x2, DOWN x2, LEFT x2` | turn 12: `TeleportedThroughLoophole` from `(1,9)` to `(12,5)` |
| Win | 2 (also 4, 6) | `DOWN x6, RIGHT x2, DOWN x2, LEFT x2, RIGHT, DOWN x4` | turn 17: `GameEnded` with `result: WON`, status `WON`, bearing `ARRIVED` |
| Win with a gem | 7 (also 13, 17) | same moves as the win | a `GemCollected` event on the way, then `WON` |
| Enemy contact | 5 | same moves as the win | turn 13: `LifeLost` with `cause: ENEMY_CONTACT` at `(13,5)` |
| Lose | 1 | `DOWN x6, RIGHT x3` three times in a row | after 27 moves: three `LifeLost` (`WELL`), status `LOST`; one more move gives 409 |
| Restart / delete | any | `POST .../restart`, then `DELETE ...` | state back to turn 0; then 204 and later 404 |

Gems appear at random cells with a probability of 0.15 per turn (at most 3 on the board), so a gem on screen needs only a few moves. Every other cell type of `maze-02` (`The Old Cistern`) can be tried the same way: the well is at `(4,5)`, the loophole pair is `(2,7)` and `(7,8)`, the exit is at `(10,9)`.
