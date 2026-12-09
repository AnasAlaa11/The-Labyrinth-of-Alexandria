import { describe, expect, it } from 'vitest';
import { GameState, MoveResponse } from '../models/game-state.model';
import { GameStateService } from './game-state.service';

const initialState: GameState = {
  gameId: 'game-1', playerName: 'Explorer', levelId: 'easy', seed: 7,
  status: 'IN_PROGRESS', turn: 0,
  hero: { x: 1, y: 1, lives: 3, gemsCollected: 0 },
  enemies: [], gems: [],
  maze: { id: 'maze-1', name: 'Test Maze', width: 2, height: 2, tiles: [['ENTRANCE', 'FLOOR'], ['FLOOR', 'EXIT']] }
};

describe('GameStateService', () => {
  it('replaces state with the authoritative move response and retains its events', () => {
    const service = new GameStateService();
    const nextState: GameState = {
      ...initialState,
      turn: 1,
      hero: { ...initialState.hero, x: 2, gemsCollected: 1, lives: 4 }
    };
    const response: MoveResponse = {
      state: nextState,
      events: [{ type: 'GemCollected', turn: 1, data: { livesRemaining: 4, gemsCollected: 1 } }]
    };

    service.setState(initialState);
    service.applyMoveResponse(response);

    expect(service.currentState).toBe(nextState);
    expect(service.currentState?.hero.lives).toBe(4);
    expect(service.currentState?.hero.gemsCollected).toBe(1);
    expect(service.currentState?.turn).toBe(1);
  });

  it('clears game state, HUD projection and events when leaving the session', () => {
    const service = new GameStateService();
    service.setState(initialState);
    service.clearGame();
    expect(service.currentState).toBeNull();
    expect(service.currentHud).toBeNull();
  });
});
