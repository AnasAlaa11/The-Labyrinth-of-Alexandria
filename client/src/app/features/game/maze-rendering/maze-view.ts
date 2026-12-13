import { MazeCellType } from '../../../core/models/game-state.model';

/**
 * Pure, deterministic visual interpretation of the server tile matrix.
 * Everything here is presentational: nothing affects walkability or game state.
 * tiles[y][x] = column x, row y, row 0 at the top. Out-of-bounds counts as solid.
 */
export interface MazeCellView {
  x: number;
  y: number;
  tile: MazeCellType;
  /** Space-separated classes for the `.maze-cell__environment` layer. */
  envClass: string;
  /** Decoration rotation in degrees (deterministic). */
  rotation: number;
}

export interface MazeLightView {
  kind: 'torch' | 'entrance' | 'exit' | 'well' | 'loophole';
  /** Centre position and diameter as % of the board, derived from the matrix. */
  left: number;
  top: number;
  size: number;
  delay: number;
}

export interface MazeView {
  rows: MazeCellView[][];
  lights: MazeLightView[];
}

type Dir = 'n' | 'e' | 's' | 'w';
const CARDINALS: ReadonlyArray<readonly [Dir, number, number]> = [['n', 0, -1], ['e', 1, 0], ['s', 0, 1], ['w', -1, 0]];
const DIAGONALS: ReadonlyArray<readonly [string, number, number, Dir, Dir]> = [
  ['nw', -1, -1, 'n', 'w'], ['ne', 1, -1, 'n', 'e'], ['se', 1, 1, 's', 'e'], ['sw', -1, 1, 's', 'w']
];
const FACING_ORDER: ReadonlyArray<Dir> = ['s', 'n', 'e', 'w'];
const MAX_TORCHES = 60;

/** 32-bit integer hash (xorshift/multiply mix); same input always gives same output. */
export function hash2(x: number, y: number, seed: number): number {
  let h = (Math.imul(x + 0x9e37, 0x85ebca6b) ^ Math.imul(y + 0x7f4a, 0xc2b2ae35) ^ Math.imul(seed, 0x27d4eb2f)) >>> 0;
  h ^= h >>> 15; h = Math.imul(h, 0x2c1b3c6d) >>> 0;
  h ^= h >>> 12; h = Math.imul(h, 0x297a2d39) >>> 0;
  return (h ^ (h >>> 15)) >>> 0;
}

/** Seed derived from the actual tile content so each layout decorates differently but repeatably. */
export function mazeSeed(tiles: ReadonlyArray<ReadonlyArray<MazeCellType>>): number {
  let h = 0x811c9dc5;
  for (const row of tiles) {
    for (const tile of row) {
      h = Math.imul(h ^ tile.charCodeAt(0) ^ (tile.length << 8), 0x01000193) >>> 0;
    }
    h = Math.imul(h ^ 0x7c, 0x01000193) >>> 0;
  }
  return h;
}

export function buildMazeView(tiles: ReadonlyArray<ReadonlyArray<MazeCellType>>): MazeView {
  const height = tiles.length;
  const width = tiles.reduce((max, row) => Math.max(max, row.length), 0);
  const seed = mazeSeed(tiles);
  const at = (x: number, y: number): MazeCellType | undefined => tiles[y]?.[x];
  const solid = (x: number, y: number): boolean => {
    const t = at(x, y);
    return t === undefined || t === 'WALL';
  };
  const special = (t: MazeCellType | undefined): boolean =>
    t === 'ENTRANCE' || t === 'EXIT' || t === 'WELL' || t === 'LOOPHOLE';

  const lights: MazeLightView[] = [];
  const torches: Array<[number, number]> = [];
  const pct = (v: number, total: number): number => ((v + 0.5) / total) * 100;
  const light = (kind: MazeLightView['kind'], cx: number, cy: number, cells: number, delay: number): void => {
    lights.push({ kind, left: pct(cx, width), top: pct(cy, height), size: (cells / width) * 100, delay });
  };

  const rows = tiles.map((row, y) => row.map((tile, x): MazeCellView => {
    const h = hash2(x, y, seed);
    const classes: string[] = [];
    let rotation = 0;

    if (tile === 'WALL') {
      const open = CARDINALS.filter(([, dx, dy]) => !solid(x + dx, y + dy)).map(([d]) => d);
      open.forEach(d => classes.push(`open-${d}`));
      if (open.length === 0) {
        classes.push('wall-mass');
        DIAGONALS.forEach(([name, dx, dy]) => { if (!solid(x + dx, y + dy)) classes.push(`post-${name}`); });
      } else {
        classes.push(`wall-v${(h >>> 4) % 2}`);
        const near = torches.some(([tx, ty]) => Math.abs(tx - x) + Math.abs(ty - y) < 5);
        if (h % 9 === 0 && !near && torches.length < MAX_TORCHES) {
          const facing = FACING_ORDER.find(d => open.includes(d)) as Dir;
          torches.push([x, y]);
          classes.push('torch', `torch-${facing}`);
          const [, fx, fy] = CARDINALS.find(([d]) => d === facing) as readonly [Dir, number, number];
          light('torch', x + fx * 0.6, y + fy * 0.6, 5, (h >>> 8) % 7);
        }
      }
    } else {
      classes.push(`floor-v${(h >>> 3) % 3}`);
      const zone = hash2(Math.floor(x / 3), Math.floor(y / 3), seed ^ 0x5bd1);
      classes.push(`tone-${zone % 5 === 0 ? 2 : zone % 3 === 0 ? 1 : 0}`);
      CARDINALS.forEach(([d, dx, dy]) => { if (solid(x + dx, y + dy)) classes.push(`shade-${d}`); });
      DIAGONALS.forEach(([name, dx, dy, a, b]) => {
        const ca = CARDINALS.find(([d]) => d === a) as readonly [Dir, number, number];
        const cb = CARDINALS.find(([d]) => d === b) as readonly [Dir, number, number];
        // Inner-corner shading: diagonal is solid while both adjacent cardinals are open.
        if (solid(x + dx, y + dy) && !solid(x + ca[1], y + ca[2]) && !solid(x + cb[1], y + cb[2])) classes.push(`dg-${name}`);
      });

      if (tile === 'ENTRANCE') { classes.push('tile-entrance'); light('entrance', x, y, 4, 0); }
      else if (tile === 'EXIT') { classes.push('tile-exit'); light('exit', x, y, 4, 2); }
      else if (tile === 'WELL') { classes.push('tile-well'); light('well', x, y, 3, 4); }
      else if (tile === 'LOOPHOLE') { classes.push('tile-loophole'); light('loophole', x, y, 3, 1); }
      else {
        // Decoration: floor only, never next to special tiles, sparse, and only small marks in corridors.
        let nearSpecial = false;
        let openCardinals = 0;
        let wallAdjacent = false;
        for (let dy = -1; dy <= 1; dy++) for (let dx = -1; dx <= 1; dx++) {
          if (dx === 0 && dy === 0) continue;
          if (special(at(x + dx, y + dy))) nearSpecial = true;
        }
        CARDINALS.forEach(([, dx, dy]) => { if (solid(x + dx, y + dy)) wallAdjacent = true; else openCardinals++; });
        const roll = (h >>> 10) % 100;
        if (!nearSpecial && roll < 16) {
          const kinds = openCardinals >= 3
            ? (wallAdjacent ? ['rubble', 'column', 'parchment', 'puddle'] : ['glyph', 'puddle', 'parchment'])
            : ['parchment', 'glyph'];
          classes.push(`deco-${kinds[(h >>> 18) % kinds.length]}`);
          rotation = ((h >>> 22) % 4) * 90;
        }
      }
    }
    return { x, y, tile, envClass: classes.join(' '), rotation };
  }));

  return { rows, lights };
}
