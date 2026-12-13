import { describe, expect, it } from 'vitest';
import { MazeCellType } from '../../../core/models/game-state.model';
import { TEXTURE_PERIOD, buildTerrainGrid } from './maze-terrain';

/** '#' = WALL, anything else = FLOOR. Rows are tiles[y]; columns are tiles[y][x]. */
function grid(rows: string[]): MazeCellType[][] {
  return rows.map(row => Array.from(row, (c): MazeCellType => (c === '#' ? 'WALL' : 'FLOOR')));
}

function classesAt(rows: string[], x: number, y: number): string[] {
  const cell = buildTerrainGrid(grid(rows))[y][x];
  return cell.className ? cell.className.split(' ') : [];
}

function shapeAt(rows: string[], x: number, y: number) {
  return buildTerrainGrid(grid(rows))[y][x].wallShape;
}

describe('maze terrain classification', () => {
  it('classifies every wall shape purely from the four wall neighbors', () => {
    const rows = [
      '.......',
      '.#.#.#.',   // y=1: x=1 is a free-standing pillar
      '.......',
      '.##.###',   // y=3: x=1 and x=2 are ends; x=5 is the middle of a straight run
      '.......',
      '.#.....',
      '.##....',   // y=6: x=1 links north and east, so it is a corner
    ];
    expect(shapeAt(rows, 1, 1)).toBe('pillar');
    expect(shapeAt(rows, 1, 3)).toBe('end');
    expect(shapeAt(rows, 2, 3)).toBe('end');
    expect(shapeAt(rows, 5, 3)).toBe('straight');
    expect(shapeAt(rows, 1, 6)).toBe('corner');
  });

  it('detects T-junctions, cross-junctions and solid interiors', () => {
    const tee = ['.....', '.###.', '..#..', '.....', '.....'];
    expect(shapeAt(tee, 2, 1)).toBe('tee');

    const cross = ['..#..', '..#..', '#####', '..#..', '..#..'];
    expect(shapeAt(cross, 2, 2)).toBe('cross');

    const mass = ['#####', '#####', '#####'];
    expect(shapeAt(mass, 2, 1)).toBe('mass');
    // A cell with four wall neighbors but an open diagonal is a cross, not solid mass.
    expect(shapeAt(['###', '###', '##.'], 1, 1)).toBe('cross');
  });

  it('marks wall sides facing walkable terrain as edges and the map boundary as void', () => {
    const rows = ['#.#', '###', '#.#'];
    expect(classesAt(rows, 0, 0)).toEqual(expect.arrayContaining(['wall-void--north', 'wall-void--west', 'wall-edge--east']));
    expect(classesAt(rows, 0, 0)).not.toContain('wall-edge--south');
    // (0, 1): wall above and below and to the east; only the west side faces the map boundary.
    // Joined sides carry no edge/void class, so adjacent walls never double up borders.
    const joined = classesAt(rows, 0, 1).filter(c => c.startsWith('wall-edge') || c.startsWith('wall-void'));
    expect(joined).toEqual(['wall-void--west']);
  });

  it('rounds only convex corners where both neighbors and the diagonal are open', () => {
    const rows = ['.....', '.....', '..#..', '.....', '.....'];
    const pillar = classesAt(rows, 2, 2);
    for (const corner of ['ne', 'nw', 'se', 'sw']) {
      expect(pillar).toContain(`wall-round--${corner}`);
    }
    // A wall running east-west keeps square ends on its joined sides.
    const run = ['.....', '.###.', '.....'];
    const end = classesAt(run, 1, 1);
    expect(end).toEqual(expect.arrayContaining(['wall-round--nw', 'wall-round--sw']));
    expect(end).not.toContain('wall-round--ne');
    expect(end).not.toContain('wall-round--se');
  });

  it('keeps an inner corner of two walls square (no rounding where walls meet)', () => {
    const rows = ['.....', '.###.', '.#...', '.....'];
    const corner = classesAt(rows, 1, 1);
    expect(corner).toContain('wall-round--nw');
    expect(corner).not.toContain('wall-round--ne');
    expect(corner).not.toContain('wall-round--sw');
    expect(shapeAt(rows, 1, 1)).toBe('corner');
  });

  it('gives walkable cells contact shadows from touching walls, including diagonal-only contact', () => {
    const rows = ['#....', '.....', '.....'];
    const diagonal = classesAt(rows, 1, 1);
    expect(diagonal).toContain('floor-corner--nw');
    expect(diagonal.some(c => c.startsWith('floor-shade--'))).toBe(false);

    const side = classesAt(rows, 1, 0);
    expect(side).toContain('floor-shade--west');
    expect(side).not.toContain('floor-corner--nw');

    const corridor = classesAt(['#.#'], 1, 0);
    expect(corridor).toEqual(expect.arrayContaining(['floor-shade--west', 'floor-shade--east']));
  });

  it('treats every non-wall tile type as walkable terrain', () => {
    const tiles: MazeCellType[][] = [['WALL', 'ENTRANCE', 'EXIT'], ['WELL', 'LOOPHOLE', 'FLOOR']];
    const terrain = buildTerrainGrid(tiles);
    expect(terrain[0][0].wallShape).not.toBeNull();
    for (const [y, x] of [[0, 1], [0, 2], [1, 0], [1, 1], [1, 2]]) {
      expect(terrain[y][x].wallShape).toBeNull();
    }
    expect(terrain[0][1].className).toContain('floor-shade--west');
    expect(terrain[1][0].className).toContain('floor-shade--north');
  });

  it('anchors texture phase to the global grid and keeps orientation (row 0 on top)', () => {
    const tiles = grid(['....................', '....................', '....................']);
    const terrain = buildTerrainGrid(tiles);
    expect(terrain).toHaveLength(3);
    expect(terrain[0]).toHaveLength(20);
    expect(terrain[2][17].phaseX).toBe(17 % TEXTURE_PERIOD);
    expect(terrain[2][17].phaseY).toBe(2);
    // A wall in the top-left only influences neighbors to its east/south.
    const withWall = buildTerrainGrid(grid(['#...', '....']));
    expect(withWall[0][1].className).toContain('floor-shade--west');
    expect(withWall[1][0].className).toContain('floor-shade--north');
    expect(withWall[1][2].className).not.toContain('floor-shade');
  });

  it('is deterministic and independent of any map identity', () => {
    const rows = ['#.#.#', '.#.#.', '#.#.#'];
    expect(buildTerrainGrid(grid(rows))).toEqual(buildTerrainGrid(grid(rows)));
  });

  it.each([[8, 8], [15, 11], [12, 11], [40, 40], [40, 8], [8, 40]])(
    'classifies a %s x %s matrix with one descriptor per tile',
    (width: number, height: number) => {
      const tiles = Array.from({ length: height }, (_, y) =>
        Array.from({ length: width }, (_, x): MazeCellType => ((x * 7 + y * 3) % 5 === 0 ? 'WALL' : 'FLOOR'))
      );
      const terrain = buildTerrainGrid(tiles);
      expect(terrain).toHaveLength(height);
      for (let y = 0; y < height; y++) {
        expect(terrain[y]).toHaveLength(width);
        for (let x = 0; x < width; x++) {
          expect(terrain[y][x].wallShape === null).toBe(tiles[y][x] !== 'WALL');
        }
      }
    }
  );
});
