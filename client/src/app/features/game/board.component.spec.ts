import { TestBed } from '@angular/core/testing';
import { describe, expect, it, vi } from 'vitest';
import { GameState, MazeCellType } from '../../core/models/game-state.model';
import { BoardComponent } from './board.component';
import { buildMazeView } from './maze-rendering/maze-view';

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
  TestBed.resetTestingModule();
  await TestBed.configureTestingModule({ imports: [BoardComponent] }).compileComponents();
  const fixture = TestBed.createComponent(BoardComponent);
  fixture.componentRef.setInput('state', testState);
  if (inputs.disabled !== undefined) fixture.componentRef.setInput('disabled', inputs.disabled);
  if (inputs.moving !== undefined) fixture.componentRef.setInput('moving', inputs.moving);
  fixture.detectChanges();
  return fixture;
}

const TILE_CLASSES = ['tile-entrance', 'tile-exit', 'tile-well', 'tile-loophole'];

/** Classes the template applied to a cell's environment layer, without the static layer class. */
function envClasses(cell: Element): string[] {
  const env = cell.querySelector(':scope > .maze-cell__environment') as HTMLElement;
  return Array.from(env.classList).filter(c => c !== 'maze-cell__environment').sort();
}

function allEnvClasses(root: HTMLElement): string[][] {
  return Array.from(root.querySelectorAll('.maze-cell')).map(envClasses);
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

    // Special tiles are floor-backed environment art (CSS/SVG layers), selected by a tile-* class on the environment layer.
    const specialTile: Array<[number, string]> = [[1, 'tile-entrance'], [3, 'tile-exit'], [4, 'tile-well'], [5, 'tile-loophole']];
    for (const [index, tileClass] of specialTile) {
      const classes = envClasses(cells[index]);
      expect(classes).toContain(tileClass);
      expect(classes.filter(c => TILE_CLASSES.includes(c))).toEqual([tileClass]);
      expect(classes.some(c => /^floor-v\d$/.test(c))).toBe(true);
    }
    for (const index of [0, 2]) {
      expect(envClasses(cells[index]).filter(c => TILE_CLASSES.includes(c))).toEqual([]);
    }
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
    const rows = fixture.nativeElement.querySelectorAll('.maze-row') as NodeListOf<HTMLElement>;

    expect(cells).toHaveLength(width * height);
    expect(board.style.getPropertyValue('--maze-columns')).toBe(String(width));
    expect(rows).toHaveLength(height);
    rows.forEach(row => expect(row.querySelectorAll(':scope > .maze-cell')).toHaveLength(width));
    expect(cells[0].getAttribute('data-tile')).toBe('ENTRANCE');
    expect(cells[0].getAttribute('data-x')).toBe('0');
    expect(cells[0].getAttribute('data-y')).toBe('0');
    expect(cells[cells.length - 1].getAttribute('data-tile')).toBe('EXIT');
    expect(cells[cells.length - 1].getAttribute('data-x')).toBe(String(width - 1));
    expect(cells[cells.length - 1].getAttribute('data-y')).toBe(String(height - 1));
    expect(cells[Math.floor(height / 2) * width + Math.floor(width / 2)].classList.contains('cell--well')).toBe(true);
  });

  it('derives wall edges, void sides and rounded corners from neighboring tiles', async () => {
    const tiles: MazeCellType[][] = [
      ['WALL', 'FLOOR', 'WALL'],
      ['WALL', 'WALL', 'FLOOR'],
      ['FLOOR', 'FLOOR', 'WALL']
    ];
    const fixture = await createBoard(stateForTiles(tiles));
    const cells = fixture.nativeElement.querySelectorAll('.maze-cell') as NodeListOf<HTMLElement>;

    // (0, 0): the map boundary (north/west) and the wall to the south expose no face; only the east side meets floor.
    const corner = envClasses(cells[0]);
    expect(corner).toContain('open-e');
    for (const side of ['n', 'w', 's']) expect(corner).not.toContain(`open-${side}`);
    expect(corner.some(c => c.startsWith('cor-'))).toBe(false);
    expect(corner.some(c => c.startsWith('wall-v'))).toBe(true);

    // (1, 1): floor to the north, east and south, a wall to the west.
    const center = envClasses(cells[4]);
    for (const side of ['n', 'e', 's']) expect(center).toContain(`open-${side}`);
    expect(center).not.toContain('open-w');
    // Convex corners appear where two adjacent sides are exposed.
    expect(center).toEqual(expect.arrayContaining(['cor-ne', 'cor-se']));
    expect(center).not.toContain('cor-nw');
    expect(center).not.toContain('cor-sw');

    // Walkable cells are shaded on every side that touches a wall or the map boundary.
    const floor = envClasses(cells[1]); // (1, 0)
    expect(floor).toEqual(expect.arrayContaining(['shade-n', 'shade-w', 'shade-e', 'shade-s']));
    expect(floor.some(c => c.startsWith('open-'))).toBe(false);

    // The template applies exactly what buildMazeView derives for every cell.
    const view = buildMazeView(tiles);
    view.rows.forEach((row, y) => row.forEach((cell, x) => {
      expect(envClasses(cells[y * 3 + x])).toEqual(cell.envClass.split(' ').sort());
    }));
  });

  it('rounds all four corners of a free-standing pillar', async () => {
    const fixture = await createBoard(stateForTiles([
      ['FLOOR', 'FLOOR', 'FLOOR'],
      ['FLOOR', 'WALL', 'FLOOR'],
      ['FLOOR', 'FLOOR', 'FLOOR']
    ]));
    const pillar = envClasses((fixture.nativeElement.querySelectorAll('.maze-cell') as NodeListOf<HTMLElement>)[4]);
    for (const side of ['n', 'e', 's', 'w']) expect(pillar).toContain(`open-${side}`);
    for (const corner of ['ne', 'nw', 'se', 'sw']) expect(pillar).toContain(`cor-${corner}`);
    expect(pillar.some(c => c.startsWith('mass-v'))).toBe(false);
  });

  it('detects junction shapes from the matrix without any map identity', async () => {
    const tiles: MazeCellType[][] = [
      ['FLOOR', 'FLOOR', 'WALL', 'FLOOR', 'FLOOR'],
      ['FLOOR', 'FLOOR', 'WALL', 'FLOOR', 'FLOOR'],
      ['WALL', 'WALL', 'WALL', 'WALL', 'WALL'],
      ['FLOOR', 'FLOOR', 'WALL', 'FLOOR', 'FLOOR'],
      ['FLOOR', 'FLOOR', 'WALL', 'FLOOR', 'FLOOR']
    ];
    const first = await createBoard({ ...stateForTiles(tiles), maze: { ...stateForTiles(tiles).maze, id: 'any-id-1' } });
    const firstClasses = allEnvClasses(first.nativeElement);

    // Cross-shaped junction: interior masonry whose four diagonals open onto floor (concave posts).
    const junction = firstClasses[2 * 5 + 2];
    expect(junction.some(c => c.startsWith('mass-v'))).toBe(true);
    for (const corner of ['nw', 'ne', 'se', 'sw']) expect(junction).toContain(`post-${corner}`);
    expect(junction.some(c => c.startsWith('open-'))).toBe(false);
    // Boundary-side arm end: only the north and south faces meet floor, the map edge exposes nothing.
    const armEnd = firstClasses[2 * 5 + 0];
    expect(armEnd).toEqual(expect.arrayContaining(['open-n', 'open-s']));
    expect(armEnd).not.toContain('open-w');
    // Straight arm: floor on both sides, no corners.
    const arm = firstClasses[2 * 5 + 1];
    expect(arm).toEqual(expect.arrayContaining(['open-n', 'open-s']));
    expect(arm.some(c => c.startsWith('cor-') || c.startsWith('post-'))).toBe(false);

    const second = await createBoard({ ...stateForTiles(tiles), maze: { ...stateForTiles(tiles).maze, id: 'totally-different' } });
    expect(allEnvClasses(second.nativeElement)).toEqual(firstClasses);
  });

  it('anchors floor variant and lighting variables to the cell column and row', async () => {
    const tiles = rectangularTiles(12, 11);
    const fixture = await createBoard(stateForTiles(tiles));
    const cells = fixture.nativeElement.querySelectorAll('.maze-cell') as NodeListOf<HTMLElement>;
    const view = buildMazeView(tiles);

    // x=9, y=10 is plain floor in this fixture: it needs a valid floor variant and its own per-cell variables.
    const cell = cells[10 * 12 + 9];
    const env = cell.querySelector('.maze-cell__environment') as HTMLElement;
    const expected = view.rows[10][9];
    expect(expected).toMatchObject({ x: 9, y: 10, tile: 'FLOOR' });
    expect(envClasses(cell).filter(c => /^floor-v\d$/.test(c))).toHaveLength(1);
    expect(envClasses(cell).filter(c => /^floor-v[0-5]$/.test(c))).toEqual(expected.envClass.split(' ').filter(c => /^floor-v/.test(c)));
    expect(env.style.getPropertyValue('--rot')).toBe(`${expected.rotation}deg`);
    expect(env.style.getPropertyValue('--lw')).toBe(String(expected.warm));
    expect(env.style.getPropertyValue('--lc')).toBe(String(expected.cool));
    expect(env.style.getPropertyValue('--dm')).toBe(String(expected.dim));

    // Every cell maps to the view cell with the same column and row, and a repeat render is identical.
    view.rows.forEach((row, y) => row.forEach((viewCell, x) => {
      expect(envClasses(cells[y * 12 + x])).toEqual(viewCell.envClass.split(' ').sort());
    }));
    const again = await createBoard(stateForTiles(tiles));
    expect(allEnvClasses(again.nativeElement)).toEqual(allEnvClasses(fixture.nativeElement));
  });

  it('renders a maximum-size 40x40 matrix with every cell, layer and special tile intact', async () => {
    const tiles = rectangularTiles(40, 40);
    const fixture = await createBoard(stateForTiles(tiles));
    const cells = fixture.nativeElement.querySelectorAll('.maze-cell') as NodeListOf<HTMLElement>;
    expect(cells).toHaveLength(1600);
    expect(fixture.nativeElement.querySelectorAll('.maze-cell__environment')).toHaveLength(1600);
    expect(fixture.nativeElement.querySelectorAll('.maze-cell__markers')).toHaveLength(1600);
    for (const cellClass of ['cell--entrance', 'cell--exit', 'cell--well', 'cell--loophole']) {
      expect(fixture.nativeElement.querySelectorAll(`.maze-cell.${cellClass}`)).toHaveLength(1);
    }
    for (const tileClass of TILE_CLASSES) {
      expect(fixture.nativeElement.querySelectorAll(`.maze-cell__environment.${tileClass}`)).toHaveLength(1);
    }
    expect(envClasses(cells[0])).toContain('tile-entrance');
    expect(envClasses(cells[38])).toContain('tile-loophole');
    expect(envClasses(cells[20 * 40 + 20])).toContain('tile-well');
    expect(envClasses(cells[39 * 40 + 39])).toContain('tile-exit');
    expect(cells[39 * 40 + 39].getAttribute('data-tile')).toBe('EXIT');
    expect(cells[38].getAttribute('data-tile')).toBe('LOOPHOLE'); // (width - 2, 0)
    expect(cells[20 * 40 + 20].getAttribute('data-tile')).toBe('WELL');
    expect(cells[0].getAttribute('data-tile')).toBe('ENTRANCE');
  });

  it('rebuilds terrain when the server supplies a different tile matrix', async () => {
    const fixture = await createBoard(stateForTiles([['WALL', 'FLOOR'], ['FLOOR', 'FLOOR']]));
    let cells = fixture.nativeElement.querySelectorAll('.maze-cell') as NodeListOf<HTMLElement>;
    expect(envClasses(cells[1])).toContain('shade-w');
    expect(envClasses(cells[1])).not.toContain('shade-s');
    expect(envClasses(cells[0]).some(c => c.startsWith('open-'))).toBe(true);
    fixture.componentRef.setInput('state', stateForTiles([['FLOOR', 'FLOOR'], ['FLOOR', 'WALL']]));
    fixture.detectChanges();
    cells = fixture.nativeElement.querySelectorAll('.maze-cell') as NodeListOf<HTMLElement>;
    expect(envClasses(cells[1])).not.toContain('shade-w');
    expect(envClasses(cells[1])).toContain('shade-s');
    expect(envClasses(cells[0]).some(c => c.startsWith('open-'))).toBe(false);
    expect(envClasses(cells[3])).toEqual(expect.arrayContaining(['open-n', 'open-w', 'cor-nw']));
  });

  it('keeps the rendered terrain stable when a new state carries the same tile matrix', async () => {
    const fixture = await createBoard(state);
    const before = allEnvClasses(fixture.nativeElement);
    const builtView = fixture.componentInstance.mazeView;
    fixture.componentRef.setInput('state', { ...state, turn: 1, hero: { ...state.hero, x: 2, y: 0 } });
    fixture.detectChanges();
    expect(allEnvClasses(fixture.nativeElement)).toEqual(before);
    expect(fixture.componentInstance.mazeView).toBe(builtView);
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

  it('exposes the environment and markers layers inside every cell and keeps accessible descriptions', async () => {
    await TestBed.configureTestingModule({ imports: [BoardComponent] }).compileComponents();
    const fixture = TestBed.createComponent(BoardComponent);
    fixture.componentRef.setInput('state', state);
    fixture.detectChanges();
    const cells = fixture.nativeElement.querySelectorAll('.maze-cell') as NodeListOf<HTMLElement>;
    cells.forEach(cell => {
      expect(cell.querySelector(':scope > .maze-cell__environment[aria-hidden="true"]')).not.toBeNull();
      expect(cell.querySelector(':scope > .maze-cell__markers')).not.toBeNull();
    });
    expect(cells[1].getAttribute('aria-label')).toBe('entrance, column 1, row 0, hero');
    expect(cells[1].textContent?.trim()).not.toContain('IN');
    expect(fixture.nativeElement.querySelector('.terrain-mark')).toBeNull();
  });

  it('maps a 40x40 matrix to row-major cells and does not emit movement while rendering', async () => {
    await TestBed.configureTestingModule({ imports: [BoardComponent] }).compileComponents();
    const fixture = TestBed.createComponent(BoardComponent);
    const tiles = Array.from({ length: 40 }, (_, y) => Array.from({ length: 40 }, (_, x) => (x === 0 || y === 0 || x === 39 || y === 39 ? 'WALL' : 'FLOOR'))) as GameState['maze']['tiles'];
    tiles[5][7] = 'WELL';
    fixture.componentRef.setInput('state', { ...state, hero: { ...state.hero, x: 7, y: 5 }, enemies: [], gems: [], maze: { id: 'big', name: 'Big', width: 40, height: 40, tiles } });
    const moveRequested = vi.fn();
    fixture.componentInstance.moveRequested.subscribe(moveRequested);
    fixture.detectChanges();
    const cells = fixture.nativeElement.querySelectorAll('.maze-cell') as NodeListOf<HTMLElement>;
    expect(cells).toHaveLength(1600);
    expect(cells[5 * 40 + 7].classList.contains('cell--well')).toBe(true);
    expect(cells[5 * 40 + 7].querySelector('.hero-marker')).not.toBeNull();
    expect(cells[0].classList.contains('cell--wall')).toBe(true);
    expect(moveRequested).not.toHaveBeenCalled();
  });

  it('exposes the environment and markers layers inside every cell and keeps accessible descriptions', async () => {
    await TestBed.configureTestingModule({ imports: [BoardComponent] }).compileComponents();
    const fixture = TestBed.createComponent(BoardComponent);
    fixture.componentRef.setInput('state', state);
    fixture.detectChanges();
    const cells = fixture.nativeElement.querySelectorAll('.maze-cell') as NodeListOf<HTMLElement>;
    cells.forEach(cell => {
      expect(cell.querySelector(':scope > .maze-cell__environment[aria-hidden="true"]')).not.toBeNull();
      expect(cell.querySelector(':scope > .maze-cell__markers')).not.toBeNull();
    });
    expect(cells[1].getAttribute('aria-label')).toBe('entrance, column 1, row 0, hero');
    expect(cells[1].textContent?.trim()).not.toContain('IN');
    expect(fixture.nativeElement.querySelector('.terrain-mark')).toBeNull();
  });

  it('maps a 40x40 matrix to row-major cells and does not emit movement while rendering', async () => {
    await TestBed.configureTestingModule({ imports: [BoardComponent] }).compileComponents();
    const fixture = TestBed.createComponent(BoardComponent);
    const tiles = Array.from({ length: 40 }, (_, y) => Array.from({ length: 40 }, (_, x) => (x === 0 || y === 0 || x === 39 || y === 39 ? 'WALL' : 'FLOOR'))) as GameState['maze']['tiles'];
    tiles[5][7] = 'WELL';
    fixture.componentRef.setInput('state', { ...state, hero: { ...state.hero, x: 7, y: 5 }, enemies: [], gems: [], maze: { id: 'big', name: 'Big', width: 40, height: 40, tiles } });
    const moveRequested = vi.fn();
    fixture.componentInstance.moveRequested.subscribe(moveRequested);
    fixture.detectChanges();
    const cells = fixture.nativeElement.querySelectorAll('.maze-cell') as NodeListOf<HTMLElement>;
    expect(cells).toHaveLength(1600);
    expect(cells[5 * 40 + 7].classList.contains('cell--well')).toBe(true);
    expect(cells[5 * 40 + 7].querySelector('.hero-marker')).not.toBeNull();
    expect(cells[0].classList.contains('cell--wall')).toBe(true);
    expect(moveRequested).not.toHaveBeenCalled();
  });
});

describe('BoardComponent archive gems', () => {
  const room = (width: number, height: number): MazeCellType[][] =>
    Array.from({ length: height }, () => Array<MazeCellType>(width).fill('FLOOR'));

  function game(turn: number, gems: Array<[number, number]>, extra: Partial<GameState> = {}): GameState {
    return {
      ...stateForTiles(room(12, 9)),
      turn,
      gems: gems.map(([x, y]) => ({ x, y })),
      ...extra
    };
  }

  async function board(initial: GameState) {
    const fixture = await createBoard(initial);
    const root = fixture.nativeElement as HTMLElement;
    const show = (next: GameState) => { fixture.componentRef.setInput('state', next); fixture.detectChanges(); };
    const where = (selector: string) => Array.from(root.querySelectorAll(selector))
      .map(el => el.closest('.maze-cell') as HTMLElement)
      .map(cell => {
        const row = cell.parentElement!;
        return `${Array.from(row.children).indexOf(cell)},${Array.from(root.querySelectorAll('.maze-row')).indexOf(row)}`;
      });
    return { root, show, where };
  }

  it('renders one hidden-from-AT gem at each confirmed coordinate and none for an empty list', async () => {
    const view = await board(game(0, [[11, 0], [3, 8], [5, 2]]));
    expect(view.where('.gem-marker')).toEqual(['11,0', '5,2', '3,8']);
    expect(view.root.querySelectorAll('.gem-marker[aria-hidden="true"] img')).toHaveLength(3);
    view.show(game(1, []));
    expect(view.where('.gem-marker')).toEqual([]);
  });

  it('does not fire any effect on initial load', async () => {
    const view = await board(game(7, [[2, 2]]));
    expect(view.where('.gem-burst, .gem-marker.is-spawned')).toEqual([]);
  });

  it('starts the collection effect only after a later confirmed state drops the gem, then clears it', async () => {
    const view = await board(game(1, [[2, 2], [4, 4]]));
    view.show(game(1, [[2, 2], [4, 4]]));
    expect(view.where('.gem-burst')).toEqual([]);
    view.show(game(2, [[4, 4]]));
    expect(view.where('.gem-burst')).toEqual(['2,2']);
    expect(view.where('.gem-marker')).toEqual(['4,4']);
    view.show(game(3, [[4, 4]]));
    expect(view.where('.gem-burst')).toEqual([]);
  });

  it('marks only a newly spawned gem, at the server position', async () => {
    const view = await board(game(1, [[2, 2]]));
    view.show(game(2, [[2, 2], [9, 7]]));
    expect(view.where('.gem-marker.is-spawned')).toEqual(['9,7']);
  });

  it.each([
    ['restart', { turn: 0 }],
    ['different game', { gameId: 'other' }]
  ])('stays quiet after a %s', async (_name, change) => {
    const view = await board(game(5, [[2, 2]]));
    view.show(game(6, [[6, 6]], change as Partial<GameState>));
    expect(view.where('.gem-burst, .gem-marker.is-spawned')).toEqual([]);
    expect(view.where('.gem-marker')).toEqual(['6,6']);
  });

  it('keeps gem, enemy and hero together in one cell without changing its semantics or the state', async () => {
    const shared = game(0, [[0, 0]], { enemies: [{ id: 1, position: { x: 0, y: 0 } }] });
    const snapshot = JSON.stringify(shared);
    const view = await board(shared);
    const cell = view.root.querySelector('.maze-cell') as HTMLElement;
    const order = Array.from(cell.querySelector('.maze-cell__markers')!.children).map(el => el.tagName.toLowerCase());
    expect(order).toEqual(['app-gem-sprite', 'app-enemy-sprite', 'app-hero-sprite']);
    expect(cell.getAttribute('aria-label')).toBe('floor, column 0, row 0, hero, enemy, gem');
    expect(JSON.stringify(shared)).toBe(snapshot);
  });

  it('ships a reduced-motion rule that stops gem animation without hiding the gem', async () => {
    await board(game(0, [[1, 1]]));
    const css = Array.from(document.querySelectorAll('style')).map(el => el.textContent ?? '')
      .find(text => text.includes('breathe'))!;
    const reduced = css.slice(css.indexOf('prefers-reduced-motion'));
    expect(reduced).toMatch(/img[^{]*\{\s*animation: none/);
    expect(reduced).not.toMatch(/display: none|opacity: 0|visibility: hidden/);
  });

  it('places gems correctly on a tall non-square maze', async () => {
    const view = await board({ ...stateForTiles(room(8, 40)), gems: [{ x: 7, y: 39 }] });
    expect(view.where('.gem-marker')).toEqual(['7,39']);
  });
});

describe('BoardComponent special tiles integrated with the floor', () => {
  const fsModule = 'node:fs/promises';
  // `ng test` runs from the client project root; the repo-root fallback keeps the check location-independent.
  const svg = async (name: string): Promise<string> => {
    const fs = await import(/* @vite-ignore */ fsModule);
    return fs.readFile(`src/assets/game/maze/${name}`, 'utf8').catch(() => fs.readFile(`client/src/assets/game/maze/${name}`, 'utf8'));
  };

  it('keeps the floor variant and semantic classes on exit, well and loophole cells', async () => {
    const fixture = await createBoard(stateForTiles([['EXIT', 'WELL', 'LOOPHOLE', 'FLOOR']]));
    const cells = fixture.nativeElement.querySelectorAll('.maze-cell') as NodeListOf<HTMLElement>;
    const expected = [['cell--exit', 'tile-exit'], ['cell--well', 'tile-well'], ['cell--loophole', 'tile-loophole']];
    expected.forEach(([cellClass, tileClass], i) => {
      const env = cells[i].querySelector('.maze-cell__environment') as HTMLElement;
      expect(cells[i].classList.contains(cellClass)).toBe(true);
      expect(env.className).toMatch(/floor-v\d/);
      expect(env.classList.contains(tileClass)).toBe(true);
      expect(cells[i].querySelector('.maze-cell__markers')?.querySelector('.tile-' + tileClass.slice(5))).toBeNull();
    });
    expect((cells[3].querySelector('.maze-cell__environment') as HTMLElement).className).not.toMatch(/tile-(exit|well|loophole)/);
  });

  it('ships transparent, distinct motif SVGs with no full-cell opaque background', async () => {
    const files = await Promise.all(['exit.svg', 'well.svg', 'loophole.svg'].map(svg));
    for (const text of files) {
      expect(text).not.toMatch(/<rect[^>]*width="64"[^>]*height="64"/);
      expect(text).toContain('viewBox="0 0 64 64"');
    }
    expect(new Set(files).size).toBe(3);
  });

  it('keeps legend labels and order and gives the three special indicators their motifs', async () => {
    const fixture = await createBoard(stateForTiles([['EXIT', 'FLOOR']]));
    const items = Array.from(fixture.nativeElement.querySelectorAll('.board-legend span')) as HTMLElement[];
    expect(items.map(i => i.textContent?.trim())).toEqual(['Wall', 'Floor', 'Entrance', 'Exit', 'Well', 'Loophole', 'You', 'Enemy', 'Gem']);
    expect(items[3].querySelector('.swatch-exit')).not.toBeNull();
    expect(items[4].querySelector('.swatch-well')).not.toBeNull();
    expect(items[5].querySelector('.swatch-loop')).not.toBeNull();
  });
});
