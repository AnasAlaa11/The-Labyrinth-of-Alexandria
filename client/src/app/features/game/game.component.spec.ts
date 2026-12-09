import { TestBed, ComponentFixture } from '@angular/core/testing';
import { ActivatedRoute, Router } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { of, Subject, throwError } from 'rxjs';
import { GameComponent } from './game.component';
import { GameApiService } from '../../core/services/game-api.service';
import { GameStateService } from '../../core/services/game-state.service';
import { GameHudModel, GameState, MoveResponse } from '../../core/models/game-state.model';

describe('GameComponent', () => {
  let fixture: ComponentFixture<GameComponent>;
  let api: {
    getGame: ReturnType<typeof vi.fn>;
    getHud: ReturnType<typeof vi.fn>;
    move: ReturnType<typeof vi.fn>;
    restartGame: ReturnType<typeof vi.fn>;
    deleteGame: ReturnType<typeof vi.fn>;
  };
  let stateService: GameStateService;

  const state: GameState = {
    gameId: 'game-1', playerName: 'Explorer', levelId: 'easy', seed: 5,
    status: 'IN_PROGRESS', turn: 1,
    hero: { x: 1, y: 1, lives: 3, gemsCollected: 0 },
    enemies: [], gems: [],
    maze: { id: 'maze-1', name: 'Test Maze', width: 2, height: 2,
      tiles: [['ENTRANCE', 'FLOOR'], ['FLOOR', 'EXIT']] }
  };
  const hud: GameHudModel = {
    gameId: 'game-1', playerName: 'Explorer', levelId: 'easy', status: 'IN_PROGRESS', lives: 3,
    position: { x: 1, y: 1 }, bearing: 'EAST', gems: 0, turns: 1,
    score: { gemsCollected: 0, turns: 1, livesRemaining: 3, elapsedSeconds: 2 }
  };

  beforeEach(async () => {
    api = {
      getGame: vi.fn().mockReturnValue(of(state)),
      getHud: vi.fn().mockReturnValue(of(hud)),
      move: vi.fn(),
      restartGame: vi.fn(),
      deleteGame: vi.fn()
    };

    await TestBed.configureTestingModule({
      imports: [GameComponent],
      providers: [
        { provide: GameApiService, useValue: api },
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: { get: () => 'game-1' } } } },
        { provide: Router, useValue: { navigate: vi.fn() } },
        GameStateService
      ]
    }).compileComponents();

    stateService = TestBed.inject(GameStateService);
    stateService.setState(state);
    fixture = TestBed.createComponent(GameComponent);
    fixture.detectChanges();
  });

  it('loads the event-fed HUD projection once when entering an existing session', () => {
    expect(api.getHud).toHaveBeenCalledOnce();
    expect(stateService.currentHud?.bearing).toBe('EAST');
  });

  it('applies the confirmed move state and retains events', () => {
    const nextState: GameState = {
      ...state, turn: 2, hero: { ...state.hero, x: 2, gemsCollected: 1 }
    };
    const response: MoveResponse = {
      state: nextState,
      events: [{ type: 'GemCollected', turn: 2, data: { gemsCollected: 1 } }]
    };
    api.move.mockReturnValue(of(response));
    api.getHud.mockReturnValue(of({ ...hud, position: { x: 2, y: 1 }, turns: 2, gems: 1, bearing: 'NORTH' }));

    fixture.componentInstance.requestMove('RIGHT');

    expect(api.move).toHaveBeenCalledOnce();
    expect(api.move).toHaveBeenCalledWith('game-1', 'RIGHT');
    expect(stateService.currentState).toBe(nextState);
    expect(stateService.currentHud?.bearing).toBe('NORTH');
  });


  it('maps an arrow-key event to one server direction request', () => {
    const response: MoveResponse = { state, events: [] };
    api.move.mockReturnValue(of(response));
    const preventDefault = vi.fn();

    fixture.componentInstance.onWindowKeydown({
      key: 'ArrowUp', target: document.body, preventDefault
    } as unknown as KeyboardEvent);

    expect(preventDefault).toHaveBeenCalledOnce();
    expect(api.move).toHaveBeenCalledOnce();
    expect(api.move).toHaveBeenCalledWith('game-1', 'UP');
  });

  it('ignores auto-repeat keydown events so holding a key does not queue turns', () => {
    fixture.componentInstance.onWindowKeydown({
      key: 'ArrowRight', repeat: true, target: document.body, preventDefault: vi.fn()
    } as unknown as KeyboardEvent);
    expect(api.move).not.toHaveBeenCalled();
  });

  it('prevents overlapping move requests while the server is processing a turn', () => {
    const pending = new Subject<MoveResponse>();
    api.move.mockReturnValue(pending.asObservable());

    fixture.componentInstance.requestMove('LEFT');
    fixture.componentInstance.requestMove('RIGHT');

    expect(api.move).toHaveBeenCalledOnce();
    expect(fixture.componentInstance.isMoving).toBe(true);
    pending.next({ state, events: [] });
    pending.complete();
    expect(fixture.componentInstance.isMoving).toBe(false);
  });

  it('preserves the last confirmed state when the server rejects a move', () => {
    api.move.mockReturnValue(throwError(() => new HttpErrorResponse({
      status: 400, error: { title: 'Bad Request', detail: 'Move into wall is not allowed' }
    })));

    fixture.componentInstance.requestMove('UP');

    expect(stateService.currentState).toBe(state);
    expect(fixture.componentInstance.errorMessage).toContain('Move into wall');
    expect(api.getHud).toHaveBeenCalledOnce();
  });

  it('does not send moves after the server marks the game terminal', () => {
    stateService.setState({ ...state, status: 'WON' });
    fixture.componentInstance.requestMove('RIGHT');
    expect(api.move).not.toHaveBeenCalled();
  });
});
