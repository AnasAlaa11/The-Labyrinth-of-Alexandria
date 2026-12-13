import { GameState, Position } from '../../../core/models/game-state.model';

export interface GemTransitions {
  spawned: ReadonlySet<string>;
  collected: ReadonlySet<string>;
}

export const gemKey = ({ x, y }: Position): string => `${x},${y}`;

/**
 * Compares two server-confirmed states. Only a later turn of the same game and maze counts, so the
 * initial load, a restart (turn goes back to 0) and a re-fetch of the same turn produce no effects.
 */
export function gemTransitions(previous: GameState | undefined, next: GameState): GemTransitions {
  if (!previous || previous.gameId !== next.gameId || previous.maze.id !== next.maze.id || !(next.turn > previous.turn)) {
    return { spawned: new Set(), collected: new Set() };
  }
  const before = new Set(previous.gems.map(gemKey));
  const after = new Set(next.gems.map(gemKey));
  return {
    spawned: new Set([...after].filter(key => !before.has(key))),
    collected: new Set([...before].filter(key => !after.has(key)))
  };
}
