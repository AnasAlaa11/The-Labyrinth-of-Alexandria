import { MazeCellType } from '../../../core/models/game-state.model';

/**
 * Presentation-only terrain classification.
 *
 * Everything here is derived from the server's `tiles[y][x]` matrix and the
 * eight cells around each position. It never changes what a tile *is*; it only
 * decides which visual variant (edges, corners, junction caps, contact
 * shadows, surface detail) a cell should use. No maze ids, sizes or
 * coordinates are special-cased.
 */

export type WallShape = 'pillar' | 'end' | 'straight' | 'corner' | 'tee' | 'cross' | 'mass';

type NeighborKind = 'wall' | 'open' | 'void';
type Side = 'north' | 'east' | 'south' | 'west';
type Corner = 'ne' | 'nw' | 'se' | 'sw';

export interface TerrainCell {
  /** Space-separated visual classes; stable for a given neighborhood. */
  readonly className: string;
  /** Visual wall classification, or null for walkable terrain. */
  readonly wallShape: WallShape | null;
  /** Texture phase (x mod 8, y mod 8) so textures line up across cell borders. */
  readonly phaseX: number;
  readonly phaseY: number;
}

/** Texture sheets repeat every 8 cells; keep in sync with the SVG assets. */
export const TEXTURE_PERIOD = 8;

const SIDES: ReadonlyArray<readonly [Side, number, number]> = [
  ['north', 0, -1],
  ['east', 1, 0],
  ['south', 0, 1],
  ['west', -1, 0]
];

const CORNERS: ReadonlyArray<readonly [Corner, Side, Side, number, number]> = [
  ['ne', 'north', 'east', 1, -1],
  ['nw', 'north', 'west', -1, -1],
  ['se', 'south', 'east', 1, 1],
  ['sw', 'south', 'west', -1, 1]
];

function kindAt(tiles: readonly (readonly MazeCellType[])[], x: number, y: number): NeighborKind {
  const tile = tiles[y]?.[x];
  if (tile === undefined) {
    return 'void';
  }
  return tile === 'WALL' ? 'wall' : 'open';
}

/** Deterministic 0..99 hash of a position; used only for cosmetic variety. */
function scatter(x: number, y: number): number {
  let h = Math.imul(x + 1, 374761393) ^ Math.imul(y + 1, 668265263);
  h = Math.imul(h ^ (h >>> 13), 1274126177);
  return ((h ^ (h >>> 16)) >>> 0) % 100;
}

function classifyWall(wallLinks: number, opposite: boolean, allEightClosed: boolean): WallShape {
  switch (wallLinks) {
    case 0: return 'pillar';
    case 1: return 'end';
    case 2: return opposite ? 'straight' : 'corner';
    case 3: return 'tee';
    default: return allEightClosed ? 'mass' : 'cross';
  }
}

function describeCell(tiles: readonly (readonly MazeCellType[])[], x: number, y: number): TerrainCell {
  const here = kindAt(tiles, x, y);
  const side = {} as Record<Side, NeighborKind>;
  for (const [name, dx, dy] of SIDES) {
    side[name] = kindAt(tiles, x + dx, y + dy);
  }
  const diagonal = {} as Record<Corner, NeighborKind>;
  for (const [name, , , dx, dy] of CORNERS) {
    diagonal[name] = kindAt(tiles, x + dx, y + dy);
  }

  const classes: string[] = [];
  let wallShape: WallShape | null = null;

  if (here === 'wall') {
    // Sides: an "edge" faces walkable terrain, a "void" faces the outside of the map.
    for (const [name] of SIDES) {
      if (side[name] === 'open') classes.push(`wall-edge--${name}`);
      else if (side[name] === 'void') classes.push(`wall-void--${name}`);
    }

    // Outer (convex) corners are rounded when both neighbors and the diagonal are open.
    for (const [name, a, b] of CORNERS) {
      if (side[a] === 'open' && side[b] === 'open' && diagonal[name] !== 'wall') {
        classes.push(`wall-round--${name}`);
      }
    }

    const links = SIDES.filter(([name]) => side[name] === 'wall').length;
    const opposite =
      (side.north === 'wall' && side.south === 'wall') || (side.east === 'wall' && side.west === 'wall');
    const allEightClosed =
      SIDES.every(([name]) => side[name] !== 'open') && CORNERS.every(([name]) => diagonal[name] !== 'open');
    wallShape = classifyWall(links, opposite, allEightClosed);
    classes.push(`wall-shape--${wallShape}`);
  } else {
    // Walkable terrain receives contact shadows from walls that touch it.
    for (const [name] of SIDES) {
      if (side[name] === 'wall') classes.push(`floor-shade--${name}`);
    }
    // A wall touching only at a corner casts a small corner shadow.
    for (const [name, a, b] of CORNERS) {
      if (diagonal[name] === 'wall' && side[a] !== 'wall' && side[b] !== 'wall') {
        classes.push(`floor-corner--${name}`);
      }
    }
    // Sparse, deterministic surface detail: 0 = bare paving, 1..4 = detail sprites.
    const roll = scatter(x, y);
    if (roll < 46) {
      classes.push(`floor-detail--${(roll % 4) + 1}`);
    }
  }

  return {
    className: classes.join(' '),
    wallShape,
    phaseX: x % TEXTURE_PERIOD,
    phaseY: y % TEXTURE_PERIOD
  };
}

/** Builds the full terrain description grid for a tile matrix (row-major, `[y][x]`). */
export function buildTerrainGrid(tiles: readonly (readonly MazeCellType[])[]): TerrainCell[][] {
  return tiles.map((row, y) => row.map((_, x) => describeCell(tiles, x, y)));
}
