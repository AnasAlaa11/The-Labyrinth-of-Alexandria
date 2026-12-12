import { TestBed } from '@angular/core/testing';
import { describe, expect, it, vi } from 'vitest';
import { GameState, MazeCellType } from '../../core/models/game-state.model';
import { BoardComponent } from './board.component';

const state: GameState = {
  gameId: 'game-1', playerName: 'Explorer', levelId: 'easy', seed: 1,
  status: 'IN_PROGRESS', turn: 0,
  hero: { x: 1, y: 0, lives: 3, gemsCollected: 0 },
  enemies: [{ id: 1, position: { x: 0, y: 1 } }],
  gems: [{ x: 2, y: 1 }],
  maze: {
    id: 'test-maze', name: 'Test Maze', width: 3, height: 2,
    tiles: [
      ['WALL', 'ENTRANCE', 'FLOOR'],
      ['EXIT', 'WELL', 'LOOPHOLE']
    ]
  }
};

function stateForTiles(tiles: MazeCellType[][]): GameState {
  const height = tiles.length;
  const width = tiles[0]?.length ?? 0;
  return {
    ...state,
    hero: { x: 0, y: 0, lives: 3, gemsCollected: 0 },
    enemies: [],
    gems: [],
    maze: { ...state.maze, width, height, tiles }
  };
}

const SUPPORTED_MAP_DIMENSIONS: Array<[number, number, string]> = [
  [15, 11, 'maze-01 dimensions'],
  [12, 11, 'maze-02 dimensions'],
  [40, 40, 'maximum supported dimensions'],
  [40, 8, 'wide rectangular dimensions'],
  [8, 40, 'tall rectangular dimensions']
];

function rectangularTiles(width: number, height: number): MazeCellType[][] {
  return Array.from({ length: height }, (_, y) =>
    Array.from({ length: width }, (_, x): MazeCellType => {
      if (x === 0 && y === 0) return 'ENTRANCE';
      if (x === width - 1 && y === height - 1) return 'EXIT';
      if (x === Math.floor(width / 2) && y === Math.floor(height / 2)) return 'WELL';
      if (x === width - 2 && y === 0) return 'LOOPHOLE';
      return (x + y) % 4 === 0 ? 'WALL' : 'FLOOR';
    })
  );
}

async function createBoard(testState: GameState, inputs: { disabled?: boolean; moving?: boolean } = {}) {
  await TestBed.configureTestingModule({ imports: [BoardComponent] }).compileComponents();
  const fixture = TestBed.createComponent(BoardComponent);
  fixture.componentRef.setInput('state', testState);
  if (inputs.disabled !== undefined) fixture.componentRef.setInput('disabled', inputs.disabled);
  if (inputs.moving !== undefined) fixture.componentRef.setInput('moving', inputs.moving);
  fixture.detectChanges();
  return fixture;
}

describe('BoardComponent maze rendering', () => {
  it('renders the six server tile types and keeps semantic descriptions and entity slots', async () => {
    const fixture = await createBoard(state);
    const cells = fixture.nativeElement.querySelectorAll('.maze-cell') as NodeListOf<HTMLElement>;

    expect(cells).toHaveLength(6);
    expect(cells[0].classList.contains('cell--wall')).toBe(true);
    expect(cells[1].classList.contains('cell--entrance')).toBe(true);
    expect(cells[2].classList.contains('cell--floor')).toBe(true);
    expect(cells[3].classList.contains('cell--exit')).toBe(true);
    expect(cells[4].classList.contains('cell--well')).toBe(true);
    expect(cells[5].classList.contains('cell--loophole')).toBe(true);

    for (const cell of Array.from(cells)) {
      expect(cell.children).toHaveLength(2);
      expect(cell.children[0].classList.contains('maze-cell__environment')).toBe(true);
      expect(cell.children[1].classList.contains('maze-cell__markers')).toBe(true);
      expect(cell.querySelector('.maze-cell__environment')?.getAttribute('aria-hidden')).toBe('true');
    }

    expect(cells[1].querySelector('.terrain-detail--entrance')).not.toBeNull();
    expect(cells[3].querySelector('.terrain-detail--exit')).not.toBeNull();
    expect(cells[4].querySelector('.terrain-detail--well')).not.toBeNull();
    expect(cells[5].querySelector('.terrain-detail--loophole')).not.toBeNull();
    expect(cells[1].querySelector('.hero-marker')).not.toBeNull();
    expect(cells[3].querySelector('.enemy-marker')).not.toBeNull();
    expect(cells[5].querySelector('.gem-marker')).not.toBeNull();
    expect(cells[1].getAttribute('aria-label')).toBe('entrance, column 1, row 0, hero');
    expect(cells[1].querySelector('.terrain-mark')).toBeNull();
  });

  it('preserves top-left orientation and row-major tiles[y][x] mapping for a non-square maze', async () => {
    const fixture = await createBoard(state);
    const cells = fixture.nativeElement.querySelectorAll('.maze-cell') as NodeListOf<HTMLElement>;

    expect(cells[0].getAttribute('data-x')).toBe('0');
    expect(cells[0].getAttribute('data-y')).toBe('0');
    expect(cells[0].getAttribute('data-tile')).toBe('WALL');
    expect(cells[1].getAttribute('data-x')).toBe('1');
    expect(cells[1].getAttribute('data-y')).toBe('0');
    expect(cells[1].getAttribute('data-tile')).toBe('ENTRANCE');
    expect(cells[3].getAttribute('data-x')).toBe('0');
    expect(cells[3].getAttribute('data-y')).toBe('1');
    expect(cells[3].getAttribute('data-tile')).toBe('EXIT');
    expect(cells[5].getAttribute('data-x')).toBe('2');
    expect(cells[5].getAttribute('data-y')).toBe('1');
    expect(cells[5].getAttribute('data-tile')).toBe('LOOPHOLE');
  });

  it.each(SUPPORTED_MAP_DIMENSIONS)('renders every matrix cell for %s columns by %s rows (%s)', async (width: number, height: number) => {
    const fixture = await createBoard(stateForTiles(rectangularTiles(width, height)));
    const cells = fixture.nativeElement.querySelectorAll('.maze-cell') as NodeListOf<HTMLElement>;
    const board = fixture.nativeElement.querySelector('.maze-board') as HTMLElement;

    expect(cells).toHaveLength(width * height);
    expect(board.style.getPropertyValue('--maze-columns')).toBe(String(width));
    expect(board.getAttribute('data-maze-width')).toBe(String(width));
    expect(board.getAttribute('data-maze-height')).toBe(String(height));
    expect(cells[0].getAttribute('data-tile')).toBe('ENTRANCE');
    expect(cells[0].getAttribute('data-x')).toBe('0');
    expect(cells[0].getAttribute('data-y')).toBe('0');
    expect(cells[cells.length - 1].getAttribute('data-tile')).toBe('EXIT');
    expect(cells[cells.length - 1].getAttribute('data-x')).toBe(String(width - 1));
    expect(cells[cells.length - 1].getAttribute('data-y')).toBe(String(height - 1));
    expect(cells[Math.floor(height / 2) * width + Math.floor(width / 2)].classList.contains('cell--well')).toBe(true);
  });

  it('derives different exposed wall edges from neighboring tile values', async () => {
    const maze = stateForTiles([
      ['WALL', 'FLOOR', 'WALL'],
      ['WALL', 'WALL', 'FLOOR'],
      ['FLOOR', 'FLOOR', 'WALL']
    ]);
    const fixture = await createBoard(maze);
    const cells = fixture.nativeElement.querySelectorAll('.maze-cell') as NodeListOf<HTMLElement>;

    // (0, 0): floor to the east only; out-of-bounds is not treated as an opening.
    expect(cells[0].classList.contains('wall-edge--north')).toBe(false);
    expect(cells[0].classList.contains('wall-edge--east')).toBe(true);
    expect(cells[0].classList.contains('wall-edge--south')).toBe(false);
    expect(cells[0].classList.contains('wall-edge--west')).toBe(false);

    // (1, 1): floor to the north, east and south, with a wall to the west.
    const center = cells[4];
    expect(center.classList.contains('wall-edge--north')).toBe(true);
    expect(center.classList.contains('wall-edge--east')).toBe(true);
    expect(center.classList.contains('wall-edge--south')).toBe(true);
    expect(center.classList.contains('wall-edge--west')).toBe(false);
  });

  it('keeps terrain layers independent from movement controls and emits no movement on terrain clicks', async () => {
    const fixture = await createBoard(state);
    const moveRequested = vi.fn();
    fixture.componentInstance.moveRequested.subscribe(moveRequested);

    const environment = fixture.nativeElement.querySelector('.maze-cell__environment') as HTMLElement;
    environment.dispatchEvent(new MouseEvent('click', { bubbles: true }));
    const markers = fixture.nativeElement.querySelector('.maze-cell__markers') as HTMLElement;
    markers.dispatchEvent(new MouseEvent('click', { bubbles: true }));
    expect(moveRequested).not.toHaveBeenCalled();
    expect(fixture.nativeElement.querySelectorAll('.direction-pad button')).toHaveLength(4);

    const upButton = fixture.nativeElement.querySelector('button[aria-label="Move up"]') as HTMLButtonElement;
    upButton.click();
    expect(moveRequested).toHaveBeenCalledOnce();
    expect(moveRequested).toHaveBeenCalledWith('UP');
  });

  it('does not emit movement intent while disabled or awaiting a response', async () => {
    const disabledFixture = await createBoard(state, { disabled: true });
    const disabledMove = vi.fn();
    disabledFixture.componentInstance.moveRequested.subscribe(disabledMove);
    disabledFixture.componentInstance.requestMove('UP');
    expect(disabledMove).not.toHaveBeenCalled();

    const movingFixture = await createBoard(state, { moving: true });
    const pendingMove = vi.fn();
    movingFixture.componentInstance.moveRequested.subscribe(pendingMove);
    movingFixture.componentInstance.requestMove('RIGHT');
    expect(pendingMove).not.toHaveBeenCalled();
  });
});
