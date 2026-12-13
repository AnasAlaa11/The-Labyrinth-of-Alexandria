import { TestBed } from '@angular/core/testing';
import { describe, expect, it, vi } from 'vitest';
import { GameState } from '../../core/models/game-state.model';
import { BoardComponent } from './board.component';

const state: GameState = {
  gameId: 'game-1', playerName: 'Explorer', levelId: 'easy', seed: 1,
  status: 'IN_PROGRESS', turn: 0,
  hero: { x: 1, y: 0, lives: 3, gemsCollected: 0 },
  enemies: [{ id: 1, position: { x: 0, y: 1 } }],
  gems: [{ x: 2, y: 1 }],
  maze: {
    id: 'maze-1', name: 'Test Maze', width: 3, height: 2,
    tiles: [
      ['WALL', 'ENTRANCE', 'FLOOR'],
      ['EXIT', 'WELL', 'LOOPHOLE']
    ]
  }
};

describe('BoardComponent', () => {
  it('renders all server tile types and places entities at their (x, y) coordinates', async () => {
    await TestBed.configureTestingModule({ imports: [BoardComponent] }).compileComponents();
    const fixture = TestBed.createComponent(BoardComponent);
    fixture.componentRef.setInput('state', state);
    fixture.detectChanges();

    const cells = fixture.nativeElement.querySelectorAll('.maze-cell') as NodeListOf<HTMLElement>;
    expect(cells).toHaveLength(6);
    expect(cells[0].classList.contains('cell--wall')).toBe(true);
    expect(cells[1].classList.contains('cell--entrance')).toBe(true);
    expect(cells[2].classList.contains('cell--floor')).toBe(true);
    expect(cells[3].classList.contains('cell--exit')).toBe(true);
    expect(cells[4].classList.contains('cell--well')).toBe(true);
    expect(cells[5].classList.contains('cell--loophole')).toBe(true);
    expect(cells[1].querySelector('.hero-marker')).not.toBeNull();
    expect(cells[3].querySelector('.enemy-marker')).not.toBeNull();
    expect(cells[5].querySelector('.gem-marker')).not.toBeNull();
  });

  it('keeps an enemy visible when it shares the entrance with a respawned hero', async () => {
    await TestBed.configureTestingModule({ imports: [BoardComponent] }).compileComponents();
    const fixture = TestBed.createComponent(BoardComponent);
    const overlappingState: GameState = {
      ...state,
      hero: { ...state.hero, x: 1, y: 0 },
      enemies: [{ id: 1, position: { x: 1, y: 0 } }]
    };
    fixture.componentRef.setInput('state', overlappingState);
    fixture.detectChanges();

    const entranceCell = fixture.nativeElement.querySelectorAll('.maze-cell')[1] as HTMLElement;
    expect(entranceCell.querySelector('.collision-marker')).not.toBeNull();
    expect(entranceCell.querySelector('.enemy-marker')).toBeNull();
    expect(entranceCell.querySelector('.hero-marker')).toBeNull();
  });

  it('does not emit movement intent while disabled', async () => {
    await TestBed.configureTestingModule({ imports: [BoardComponent] }).compileComponents();
    const fixture = TestBed.createComponent(BoardComponent);
    fixture.componentRef.setInput('state', state);
    fixture.componentRef.setInput('disabled', true);
    fixture.detectChanges();
    const moveRequested = vi.fn();
    fixture.componentInstance.moveRequested.subscribe(moveRequested);

    fixture.componentInstance.requestMove('UP');
    expect(moveRequested).not.toHaveBeenCalled();
  });
});
