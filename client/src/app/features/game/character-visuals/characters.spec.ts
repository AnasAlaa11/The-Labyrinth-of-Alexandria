import { TestBed } from '@angular/core/testing';
import { GameState } from '../../../core/models/game-state.model';
import { BoardComponent } from '../board.component';

function state(levelId: string, enemies: [string, number, number][], hero = { x: 0, y: 0 }): GameState {
  const tiles = Array.from({ length: 8 }, () => Array(12).fill('FLOOR'));
  return {
    levelId, hero, gems: [],
    maze: { id: 't', name: 't', width: 12, height: 8, tiles },
    enemies: enemies.map(([id, x, y]) => ({ id, position: { x, y } }))
  } as unknown as GameState;
}

describe('board characters', () => {
  function render(value: GameState) {
    const fixture = TestBed.createComponent(BoardComponent);
    const show = (next: GameState) => { fixture.componentRef.setInput('state', next); fixture.detectChanges(); };
    show(value);
    const root: HTMLElement = fixture.nativeElement;
    const cell = (x: number, y: number) => root.querySelectorAll('.maze-row')[y].children[x];
    const alerts = () => Array.from(root.querySelectorAll('.enemy-marker')).map(e => e.classList.contains('is-alert'));
    return { root, cell, alerts, show };
  }

  it('places hero and every enemy, then leaves no stale marker', () => {
    const view = render(state('easy', [['a', 11, 0], ['b', 3, 7]]));
    expect(view.cell(0, 0).querySelector('.hero-marker')).not.toBeNull();
    expect(view.cell(11, 0).querySelector('.enemy-marker')).not.toBeNull();
    expect(view.cell(3, 7).querySelector('.enemy-marker')).not.toBeNull();
    view.show(state('easy', [['a', 10, 0]], { x: 5, y: 5 }));
    expect(view.root.querySelectorAll('.hero-marker, .enemy-marker').length).toBe(2);
    expect(view.cell(5, 5).querySelector('.hero-marker')).not.toBeNull();
  });

  it('keeps a stable variant per id', () => {
    const view = render(state('easy', [['enemy-1', 1, 0], ['enemy-2', 2, 0]]));
    const variant = (x: number) => view.cell(x, 0).querySelector('.enemy-marker')!.getAttribute('data-variant');
    const first = variant(1);
    expect(variant(2)).not.toBe(first);
    view.show(state('easy', [['enemy-1', 4, 0]]));
    expect(variant(4)).toBe(first);
  });

  it('derives hunting per level and per enemy, with an inclusive radius of 5', () => {
    const enemies: [string, number, number][] = [['a', 3, 2], ['b', 4, 2]]; // distances 5 and 6
    const view = render(state('medium', enemies));
    expect(view.alerts()).toEqual([true, false]);
    for (const [level, expected] of [['easy', false], ['hard', true], ['unknown', false]] as const) {
      view.show(state(level, enemies));
      expect(view.alerts()).toEqual([expected, expected]);
    }
  });

  it('keeps both occupants of a shared cell and hides art from assistive technology', () => {
    const cell = render(state('hard', [['a', 0, 0]])).cell(0, 0);
    expect(cell.querySelectorAll('.hero-marker[aria-hidden="true"], .enemy-marker[aria-hidden="true"]').length).toBe(2);
    expect(cell.getAttribute('aria-label')).toContain('hero, enemy');
  });
});
