# Main Use Case: Play One Turn

## Primary flow

1. The player chooses one direction in the Angular game view.
2. The client sends the move to the REST API.
3. The server validates the destination. If accepted, the engine advances one turn: it moves the hero, applies the destination effect, moves enemies, checks contact again, may spawn a gem, and publishes the turn events to the HUD observer.
4. The client receives the authoritative state and emitted events, then retrieves the observer's latest HUD projection.

## Alternative flows

- **Wall or edge:** the server returns 400; the turn and random state do not advance.
- **Well or enemy contact:** the hero loses a life and returns to the entrance. If lives reach zero, the game ends as `LOST`.
- **Loophole:** the hero teleports to the paired cell without losing a life or triggering the partner again.
- **Gem:** the hero collects it, gains one life up to the five-life cap, and the gem disappears.
- **Exit:** the game ends as `WON`; enemies do not move after the hero wins.
- **Move after completion:** the server returns 409 Conflict.

The corresponding diagram is `use-case-diagram.puml`; its use cases and relationships were checked against the Spring controllers, facade, and engine.
