import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { GameState } from '../../core/models/game-state.model';
import { HudComponent } from './hud.component';

const state: GameState = {
  gameId: 'game-1', playerName: 'Explorer', levelId: 'medium', seed: 1,
  status: 'IN_PROGRESS', turn: 14,
  hero: { x: 4, y: 6, lives: 2, gemsCollected: 3 },
  enemies: [], gems: [],
  maze: { id: 'maze-1', name: 'Test Maze', width: 8, height: 8,
    tiles: Array.from({ length: 8 }, () => Array.from({ length: 8 }, () => 'FLOOR' as const)) }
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

  it('shows a clear terminal result for a win', async () => {
    await TestBed.configureTestingModule({ imports: [HudComponent] }).compileComponents();
    const fixture = TestBed.createComponent(HudComponent);
    fixture.componentRef.setInput('state', { ...state, status: 'WON' });
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('EXPEDITION COMPLETE');
  });
});
