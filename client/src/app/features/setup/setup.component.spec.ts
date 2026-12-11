import { TestBed, ComponentFixture } from '@angular/core/testing';
import { Router } from '@angular/router';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { of } from 'rxjs';
import { SetupComponent } from './setup.component';
import { GameApiService } from '../../core/services/game-api.service';
import { GameStateService } from '../../core/services/game-state.service';
import { GameState } from '../../core/models/game-state.model';

describe('SetupComponent', () => {
  let fixture: ComponentFixture<SetupComponent>;
  let api: {
    listMazes: ReturnType<typeof vi.fn>;
    listLevels: ReturnType<typeof vi.fn>;
    startGame: ReturnType<typeof vi.fn>;
  };
  let router: { navigate: ReturnType<typeof vi.fn> };

  const state: GameState = {
    gameId: 'game-1', playerName: 'Anas', levelId: 'easy', seed: 9,
    status: 'IN_PROGRESS', turn: 0,
    hero: { x: 1, y: 1, lives: 3, gemsCollected: 0 },
    enemies: [], gems: [],
    maze: { id: 'maze-1', name: 'Eastern Gate', width: 8, height: 8,
      tiles: Array.from({ length: 8 }, () => Array.from({ length: 8 }, () => 'FLOOR' as const)) }
  };

  beforeEach(async () => {
    api = {
      listMazes: vi.fn().mockReturnValue(of([{ id: 'maze-1', name: 'Eastern Gate', width: 8, height: 8 }])),
      listLevels: vi.fn().mockReturnValue(of([{ id: 'easy', name: 'Easy', enemyCount: 2 }])),
      startGame: vi.fn().mockReturnValue(of(state))
    };
    router = { navigate: vi.fn() };

    await TestBed.configureTestingModule({
      imports: [SetupComponent],
      providers: [
        { provide: GameApiService, useValue: api },
        { provide: GameStateService, useClass: GameStateService },
        { provide: Router, useValue: router }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(SetupComponent);
    fixture.detectChanges();
  });

  it('loads mazes and levels from the API', () => {
    expect(api.listMazes).toHaveBeenCalledOnce();
    expect(api.listLevels).toHaveBeenCalledOnce();
    expect(fixture.componentInstance.mazes).toHaveLength(1);
    expect(fixture.componentInstance.levels[0].enemyCount).toBe(2);
  });

  it('rejects a player name containing only whitespace', () => {
    const component = fixture.componentInstance;
    component.form.setValue({ playerName: '   ', mazeId: 'maze-1', level: 'easy', seed: null });

    component.startGame();

    expect(component.form.controls.playerName.hasError('whitespace')).toBe(true);
    expect(api.startGame).not.toHaveBeenCalled();
  });

  it('starts a game with the numeric value from the seed input and stores the returned state', () => {
    const component = fixture.componentInstance;
    component.form.patchValue({ playerName: ' Anas ' });
    const seedInput = fixture.nativeElement.querySelector('#seed-input') as HTMLInputElement;
    seedInput.value = '123';
    seedInput.dispatchEvent(new Event('input'));
    fixture.detectChanges();

    expect(component.form.controls.seed.value).toBe(123);
    component.startGame();

    expect(api.startGame).toHaveBeenCalledWith({
      playerName: 'Anas', mazeId: 'maze-1', level: 'easy', seed: 123
    });
    expect(router.navigate).toHaveBeenCalledWith(['/game', 'game-1']);
    expect(TestBed.inject(GameStateService).currentState?.gameId).toBe('game-1');
  });
});
