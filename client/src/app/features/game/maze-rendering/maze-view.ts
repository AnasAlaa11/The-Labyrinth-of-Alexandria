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
  /** Line-of-sight torch light reaching this cell, 0..1 (walls are lit on their exposed faces). */
  warm: number;
  /** Line-of-sight cool (water/portal) light, 0..1. */
  cool: number;
  /** Smooth weathering / shade variation, 0..1. */
  dim: number;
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
const ROTATION: Record<Dir, number> = { s: 0, w: 90, n: 180, e: 270 };
const MAX_TORCHES = 48;
const TORCH_SPACING = 6;
const TORCH_RADIUS = 3.8;

/** 32-bit integer hash; same input always gives same output. */
export function hash2(x: number, y: number, seed: number): number {
  let h = (Math.imul(x + 0x9e37, 0x85ebca6b) ^ Math.imul(y + 0x7f4a, 0xc2b2ae35) ^ Math.imul(seed, 0x27d4eb2f)) >>> 0;
  h ^= h >>> 15; h = Math.imul(h, 0x2c1b3c6d) >>> 0;
  h ^= h >>> 12; h = Math.imul(h, 0x297a2d39) >>> 0;
  return (h ^ (h >>> 15)) >>> 0;
}

/** Smooth 2D value noise in 0..1; `scale` is the feature size in cells. */
export function valueNoise(x: number, y: number, seed: number, scale: number): number {
  const gx = x / scale, gy = y / scale;
  const x0 = Math.floor(gx), y0 = Math.floor(gy);
  const u = gx - x0, v = gy - y0;
  const su = u * u * (3 - 2 * u), sv = v * v * (3 - 2 * v);
  const h = (a: number, b: number): number => hash2(a, b, seed) / 4294967296;
  const a = h(x0, y0), b = h(x0 + 1, y0), c = h(x0, y0 + 1), d = h(x0 + 1, y0 + 1);
  return a + (b - a) * su + (c - a) * sv + (a - b - c + d) * su * sv;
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
  const flooded = (x: number, y: number): boolean =>
    at(x, y) === 'FLOOR' && valueNoise(x + 0.5, y + 0.5, seed ^ 0xf10d, 6) > 0.78;
  const dir = (d: Dir): readonly [Dir, number, number] => CARDINALS.find(([n]) => n === d) as readonly [Dir, number, number];

  // --- Line-of-sight lighting (walls occlude light; lit wall faces get light too) ---
  const warm = new Float32Array(width * height);
  const cool = new Float32Array(width * height);
  const lineClear = (sx: number, sy: number, tx: number, ty: number): boolean => {
    let x = sx, y = sy;
    const dx = Math.abs(tx - sx), dy = Math.abs(ty - sy);
    const stepX = sx < tx ? 1 : -1, stepY = sy < ty ? 1 : -1;
    let err = dx - dy;
    while (x !== tx || y !== ty) {
      const e2 = 2 * err;
      if (e2 > -dy) { err -= dy; x += stepX; }
      if (e2 < dx) { err += dx; y += stepY; }
      if ((x !== tx || y !== ty) && solid(x, y)) return false;
    }
    return true;
  };
  const addLight = (buf: Float32Array, sx: number, sy: number, radius: number, strength: number): void => {
    const r = Math.ceil(radius);
    for (let y = Math.max(0, sy - r); y <= Math.min(height - 1, sy + r); y++) {
      for (let x = Math.max(0, sx - r); x <= Math.min(width - 1, sx + r); x++) {
        if (at(x, y) === undefined) continue;
        const d = Math.hypot(x - sx, y - sy);
        if (d > radius || !lineClear(sx, sy, x, y)) continue;
        buf[y * width + x] += strength * (1 - d / radius) ** 2;
      }
    }
  };

  const lights: MazeLightView[] = [];
  const glow = (kind: MazeLightView['kind'], cx: number, cy: number, cells: number, delay: number): void => {
    lights.push({ kind, left: ((cx + 0.5) / width) * 100, top: ((cy + 0.5) / height) * 100, size: (cells / width) * 100, delay });
  };

  // Pass 1: choose torches (spacing-limited, on wall faces) and special light sources.
  const torches = new Map<string, Dir>();
  const placed: Array<[number, number]> = [];
  tiles.forEach((row, y) => row.forEach((tile, x) => {
    if (tile === 'WALL') {
      const open = CARDINALS.filter(([, dx, dy]) => !solid(x + dx, y + dy)).map(([d]) => d);
      if (open.length === 0 || hash2(x, y, seed) % 13 !== 0 || placed.length >= MAX_TORCHES) return;
      if (placed.some(([px, py]) => Math.abs(px - x) + Math.abs(py - y) < TORCH_SPACING)) return;
      const facing = FACING_ORDER.find(d => open.includes(d)) as Dir;
      const [, fx, fy] = dir(facing);
      placed.push([x, y]);
      torches.set(`${x},${y}`, facing);
      addLight(warm, x + fx, y + fy, TORCH_RADIUS, 1);
      glow('torch', x + fx * 0.7, y + fy * 0.7, 3, (hash2(x, y, 5) >>> 8) % 7);
    } else if (tile === 'ENTRANCE') { addLight(warm, x, y, 3, 0.7); glow('entrance', x, y, 2.6, 0); }
    else if (tile === 'EXIT') { addLight(cool, x, y, 3.4, 1); glow('exit', x, y, 2.6, 2); }
    else if (tile === 'WELL') { addLight(cool, x, y, 3.2, 0.9); glow('well', x, y, 2.4, 4); }
    else if (tile === 'LOOPHOLE') { addLight(cool, x, y, 3.2, 0.9); glow('loophole', x, y, 2.4, 1); }
  }));

  const rows = tiles.map((row, y) => row.map((tile, x): MazeCellView => {
    const h = hash2(x, y, seed);
    const classes: string[] = [];
    let rotation = 0;
    let enclosed = false;

    if (tile === 'WALL') {
      const open = CARDINALS.filter(([, dx, dy]) => !solid(x + dx, y + dy)).map(([d]) => d);
      open.forEach(d => classes.push(`open-${d}`));
      // Convex (outer) corners: both adjacent cardinals exposed.
      DIAGONALS.forEach(([name, , , a, b]) => { if (open.includes(a) && open.includes(b)) classes.push(`cor-${name}`); });
      // Concave (inner) corners: diagonal exposed while both cardinals are solid wall.
      DIAGONALS.forEach(([name, dx, dy, a, b]) => {
        if (!open.includes(a) && !open.includes(b) && !solid(x + dx, y + dy)) classes.push(`post-${name}`);
      });
      if (open.length === 0) {
        enclosed = true; // interior masonry has no exposed face, so it never receives light
        classes.push(`mass-v${(h >>> 5) % 2}`);
      } else {
        classes.push(`wall-v${(h >>> 4) % 6}`);
        open.forEach(d => { const [, dx, dy] = dir(d); if (flooded(x + dx, y + dy)) classes.push(`damp-${d}`); });
        const torch = torches.get(`${x},${y}`);
        if (torch) {
          classes.push('torch', `torch-${torch}`);
          rotation = ROTATION[torch];
        } else if (open.length === 1) {
          // Straight wall faces may carry carved detail oriented toward the open side.
          const roll = (h >>> 12) % 100;
          const kind = roll < 7 ? 'frieze' : roll < 11 ? 'niche' : '';
          if (kind) { classes.push(`wd-${kind}`); rotation = ROTATION[open[0]]; }
        }
      }
    } else {
      classes.push(`floor-v${(h >>> 3) % 6}`);
      if (flooded(x, y)) classes.push('water');
      CARDINALS.forEach(([d, dx, dy]) => { if (solid(x + dx, y + dy)) classes.push(`shade-${d}`); });
      DIAGONALS.forEach(([name, dx, dy, a, b]) => {
        const ca = dir(a as Dir), cb = dir(b as Dir);
        // Inner-corner shading: diagonal is solid while both adjacent cardinals are open.
        if (solid(x + dx, y + dy) && !solid(x + ca[1], y + ca[2]) && !solid(x + cb[1], y + cb[2])) classes.push(`dg-${name}`);
      });

      if (tile === 'ENTRANCE') classes.push('tile-entrance');
      else if (tile === 'EXIT') classes.push('tile-exit');
      else if (tile === 'WELL') classes.push('tile-well');
      else if (tile === 'LOOPHOLE') classes.push('tile-loophole');
      else {
        // Decoration: plain floor only, never next to special tiles, sparse, small marks in corridors.
        let nearSpecial = false;
        let openCardinals = 0;
        let wallAdjacent = false;
        for (let dy = -1; dy <= 1; dy++) for (let dx = -1; dx <= 1; dx++) {
          if ((dx || dy) && special(at(x + dx, y + dy))) nearSpecial = true;
        }
        CARDINALS.forEach(([, dx, dy]) => { if (solid(x + dx, y + dy)) wallAdjacent = true; else openCardinals++; });
        const straightH = solid(x, y - 1) && solid(x, y + 1) && !solid(x - 1, y) && !solid(x + 1, y);
        const straightV = solid(x - 1, y) && solid(x + 1, y) && !solid(x, y - 1) && !solid(x, y + 1);
        const roll = (h >>> 10) % 100;
        if (!nearSpecial && roll < 15) {
          if (straightH || straightV) {
            const kind = roll % 3 === 0 ? 'inlay' : roll % 3 === 1 ? 'parchment' : 'glyph';
            classes.push(`deco-${kind}`);
            rotation = kind === 'inlay' ? (straightV ? 90 : 0) : ((h >>> 22) % 4) * 90;
          } else {
            const kinds = openCardinals >= 3
              ? (wallAdjacent ? ['rubble', 'column', 'parchment', 'puddle'] : ['glyph', 'puddle', 'parchment'])
              : ['parchment', 'glyph'];
            classes.push(`deco-${kinds[(h >>> 18) % kinds.length]}`);
            rotation = ((h >>> 22) % 4) * 90;
          }
        }
      }
    }
    const i = y * width + x;
    return {
      x, y, tile, envClass: classes.join(' '), rotation,
      warm: enclosed ? 0 : Math.round(Math.min(1, warm[i]) * 100) / 100,
      cool: enclosed ? 0 : Math.round(Math.min(1, cool[i]) * 100) / 100,
      dim: Math.round(valueNoise(x + 0.5, y + 0.5, seed ^ 0xd1a, 5) * 100) / 100
    };
  }));

  return { rows, lights };
}
