import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { GameHudModel, GameState } from '../../core/models/game-state.model';
import { HudComponent } from './hud.component';

const state: GameState = {
  gameId: 'game-1', playerName: 'Explorer', levelId: 'medium', seed: 1,
  status: 'IN_PROGRESS', turn: 14,
  hero: { x: 4, y: 6, lives: 2, gemsCollected: 3 },
  enemies: [], gems: [],
  maze: { id: 'maze-1', name: 'Test Maze', width: 8, height: 8,
    tiles: Array.from({ length: 8 }, () => Array.from({ length: 8 }, () => 'FLOOR' as const)) }
};

const hud: GameHudModel = {
  gameId: 'game-1', playerName: 'Explorer', levelId: 'medium', status: 'IN_PROGRESS',
  lives: 2, position: { x: 4, y: 6 }, bearing: 'NORTH', gems: 3, turns: 14,
  score: { gemsCollected: 3, turns: 14, livesRemaining: 2, elapsedSeconds: 18 }
};

describe('HudComponent', () => {
  it('renders lives, position, turn, gems, level and server status', async () => {
    await TestBed.configureTestingModule({ imports: [HudComponent] }).compileComponents();
    const fixture = TestBed.createComponent(HudComponent);
    fixture.componentRef.setInput('state', state);
    fixture.detectChanges();
    const content = fixture.nativeElement.textContent as string;

    expect(content).toContain('2');
    expect(content).toContain('(4, 6)');
    expect(content).toContain('14');
    expect(content).toContain('3');
    expect(content).toContain('medium');
    expect(content).toContain('IN PROGRESS');
  });

  it('uses the server-projected level id when the HUD is available', async () => {
    await TestBed.configureTestingModule({ imports: [HudComponent] }).compileComponents();
    const fixture = TestBed.createComponent(HudComponent);
    fixture.componentRef.setInput('state', state);
    fixture.componentRef.setInput('hud', { ...hud, levelId: 'hard' });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('hard');
    expect(fixture.nativeElement.textContent).not.toContain('medium');
  });

  it('uses event-projected HUD values when the projection is available', async () => {
    await TestBed.configureTestingModule({ imports: [HudComponent] }).compileComponents();
    const fixture = TestBed.createComponent(HudComponent);
    fixture.componentRef.setInput('state', state);
    fixture.componentRef.setInput('hud', {
      ...hud,
      status: 'LOST',
      lives: 1,
      position: { x: 1, y: 2 },
      turns: 9,
      gems: 4
    });
    fixture.detectChanges();

    const content = fixture.nativeElement.textContent as string;
    expect(content).toContain('EXPEDITION ENDED');
    expect(fixture.nativeElement.querySelector('.lives-display')?.getAttribute('aria-label'))
      .toBe('Lives remaining: 1');
    expect(content).toContain('(1, 2)');
    expect(content).toContain('9');
    expect(content).toContain('4');
    expect(content).not.toContain('(4, 6)');
  });

  it('shows a clear terminal result for a win', async () => {
    await TestBed.configureTestingModule({ imports: [HudComponent] }).compileComponents();
    const fixture = TestBed.createComponent(HudComponent);
    fixture.componentRef.setInput('state', { ...state, status: 'WON' });
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('EXPEDITION COMPLETE');
  });
});
