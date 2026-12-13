import { describe, expect, it } from 'vitest';
import { MazeCellType } from '../../../core/models/game-state.model';
import { buildMazeView } from './maze-view';

const W: MazeCellType = 'WALL';
const F: MazeCellType = 'FLOOR';

function parse(rows: string[]): MazeCellType[][] {
  const map: Record<string, MazeCellType> = { '#': 'WALL', '.': 'FLOOR', S: 'ENTRANCE', X: 'EXIT', O: 'WELL', L: 'LOOPHOLE' };
  return rows.map(r => [...r].map(c => map[c]));
}
const cls = (v: ReturnType<typeof buildMazeView>, x: number, y: number): string[] => v.rows[y][x].envClass.split(' ');

function generated(n: number, seedOffset = 0): MazeCellType[][] {
  return Array.from({ length: n }, (_, y) => Array.from({ length: n }, (_, x) =>
    ((x * 7 + y * 13 + seedOffset) % 5 === 0 || x === 0 || y === 0 || x === n - 1 || y === n - 1 ? W : F)));
}

describe('buildMazeView', () => {
  it('keeps tiles[y][x] orientation: row 0 on top, x is the column', () => {
    const v = buildMazeView(parse(['#S.', 'X#.']));
    expect(v.rows).toHaveLength(2);
    expect(v.rows[0]).toHaveLength(3);
    expect(v.rows[0][1]).toMatchObject({ x: 1, y: 0, tile: 'ENTRANCE' });
    expect(v.rows[1][0]).toMatchObject({ x: 0, y: 1, tile: 'EXIT' });
    expect(cls(v, 1, 0)).toContain('tile-entrance');
    expect(cls(v, 0, 1)).toContain('tile-exit');
  });

  it('gives each special type its own treatment', () => {
    const v = buildMazeView(parse(['SXOL', '....']));
    expect(cls(v, 0, 0)).toContain('tile-entrance');
    expect(cls(v, 1, 0)).toContain('tile-exit');
    expect(cls(v, 2, 0)).toContain('tile-well');
    expect(cls(v, 3, 0)).toContain('tile-loophole');
  });

  it('derives wall edges and inner corners from neighbours (no map ids)', () => {
    const v = buildMazeView(parse(['.....', '.###.', '.###.', '.....']));
    expect(cls(v, 2, 1)).toContain('open-n');
    expect(cls(v, 2, 1)).not.toContain('open-s');
    expect(cls(v, 2, 2)).toContain('open-s');
    expect(cls(v, 1, 1)).toEqual(expect.arrayContaining(['open-n', 'open-w']));
    // floor beside a wall is shaded on the wall side
    expect(cls(v, 2, 0)).toContain('shade-s');
    // fully enclosed wall becomes solid mass, out of bounds counts as solid
    const solid = buildMazeView(parse(['###', '###', '###']));
    expect(cls(solid, 1, 1).some(c => c.startsWith('mass-v'))).toBe(true);
    const holed = buildMazeView(parse(['###', '#.#', '###']));
    expect(cls(holed, 0, 0).some(c => c.startsWith('mass-v'))).toBe(true);
  });

  it('is deterministic and varies with the layout', () => {
    const a = buildMazeView(generated(20));
    const b = buildMazeView(generated(20));
    expect(JSON.stringify(a)).toBe(JSON.stringify(b));
    expect(JSON.stringify(buildMazeView(generated(20, 1)).rows)).not.toBe(JSON.stringify(a.rows));
  });

  it('only decorates plain floor, never walls or cells beside special tiles', () => {
    const t = generated(30);
    t[10][10] = 'WELL'; t[15][15] = 'EXIT';
    const v = buildMazeView(t);
    let decorated = 0;
    v.rows.forEach((row, y) => row.forEach((c, x) => {
      if (!c.envClass.includes('deco-')) return;
      decorated++;
      expect(c.tile).toBe('FLOOR');
      for (let dy = -1; dy <= 1; dy++) for (let dx = -1; dx <= 1; dx++) {
        expect(['WELL', 'EXIT', 'ENTRANCE', 'LOOPHOLE']).not.toContain(t[y + dy]?.[x + dx]);
      }
    }));
    expect(decorated).toBeGreaterThan(0);
    expect(decorated).toBeLessThan(t.length * t.length * 0.2);
  });

  it('handles shipped sizes, a 40x40 matrix and non-square shapes without per-map logic', () => {
    for (const [w, h] of [[15, 11], [12, 11], [8, 40], [40, 8], [40, 40]]) {
      const tiles = Array.from({ length: h }, (_, y) => Array.from({ length: w }, (_, x) => (x % 3 === 0 && y % 2 === 0 ? W : F)));
      const v = buildMazeView(tiles);
      expect(v.rows).toHaveLength(h);
      v.rows.forEach(r => expect(r).toHaveLength(w));
      expect(v.lights.length).toBeLessThanOrEqual(60 + 4);
      v.lights.forEach(l => { expect(l.left).toBeGreaterThan(0); expect(l.left).toBeLessThan(100); expect(l.top).toBeGreaterThan(0); expect(l.top).toBeLessThan(100); });
    }
  });

  it('autotiles convex and concave wall corners', () => {
    const convex = buildMazeView(parse(['..', '.#']));
    expect(cls(convex, 1, 1)).toEqual(expect.arrayContaining(['open-n', 'open-w', 'cor-nw']));
    const concave = buildMazeView(parse(['##', '#.']));
    expect(cls(concave, 0, 0)).toContain('post-se');
    const floorCorner = buildMazeView(parse(['#.', '..']));
    expect(cls(floorCorner, 1, 1)).toContain('dg-nw');
  });

  it('lights only what a light can see: walls occlude, lit wall cells have an exposed face', () => {
    const t = generated(30);
    // isolated floor pocket completely surrounded by wall
    for (let dy = -1; dy <= 1; dy++) for (let dx = -1; dx <= 1; dx++) t[14 + dy][14 + dx] = W;
    t[14][14] = F;
    const v = buildMazeView(t);
    expect(v.rows[14][14].warm).toBe(0);
    expect(v.rows[14][14].cool).toBe(0);
    let lit = 0;
    v.rows.forEach(row => row.forEach(c => {
      expect(c.warm).toBeGreaterThanOrEqual(0);
      expect(c.warm).toBeLessThanOrEqual(1);
      if (c.tile === 'WALL' && c.warm > 0) { lit++; expect(c.envClass).toMatch(/open-[nesw]/); }
    }));
    expect(lit).toBeGreaterThan(0);
  });

  it('keeps carved wall detail and flooding off walkability-critical cells', () => {
    const v = buildMazeView(generated(40));
    let details = 0, water = 0;
    v.rows.forEach(row => row.forEach(c => {
      if (c.envClass.includes('wd-')) { details++; expect(c.tile).toBe('WALL'); expect(c.envClass.match(/open-[nesw]/g)).toHaveLength(1); }
      if (c.envClass.includes('water')) { water++; expect(c.tile).toBe('FLOOR'); }
    }));
    expect(details).toBeGreaterThan(0);
    expect(water).toBeLessThan(40 * 40 * 0.4);
  });
});
