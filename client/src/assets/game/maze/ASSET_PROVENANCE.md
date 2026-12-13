# Maze terrain asset provenance

All files in this directory are **original vector artwork created for the Engineer 1 maze-world stage** of
*The Labyrinth of Alexandria*. They were generated procedurally with a seeded, in-house script (fixed random seeds
for the stone, paving and detail layouts) plus hand-written SVG paths for the four special-cell emblems.

- No third-party images, textures, fonts, icons, brands or watermarks were used or traced.
- The supplied dungeon-map reference images were used only as a visual/mood comparison; none of their layouts or pixels were copied.
- No asset encodes a maze layout, id, coordinate or gameplay state. Terrain is selected at runtime from `state.maze.tiles`.
- License: project-owned original work; no external license obligations.

## Inventory

| File | Format | Size (px) | File size | Purpose |
|---|---|---|---|---|
| `cell-entrance.svg` | SVG | 64x64 | 1.2 KB | ENTRANCE emblem: bronze-framed arched doorway with descending steps and amber torch glow. |
| `cell-exit.svg` | SVG | 64x64 | 1.9 KB | EXIT emblem: eight-ray golden sun-disc seal with turquoise core. |
| `cell-loophole.svg` | SVG | 64x64 | 1.2 KB | LOOPHOLE emblem: bronze-framed diamond portal with a cyan swirl. |
| `cell-well.svg` | SVG | 64x64 | 1.0 KB | WELL emblem: sandstone curb ring around dark teal water. |
| `floor-details.svg` | SVG | 256x256 | 1.5 KB | Floor detail sprite (2x2 variants: sand drift, crack network, damp teal patch, parchment fragments). Applied to roughly 46% of floor cells by position hash. |
| `marble-paving.svg` | SVG | 512x512 | 8.5 KB | Floor: 8x8 pale marble/sandstone slabs with seams, bevel lines, fine cracks and dust. Semi-transparent so the board lighting field shows through. |
| `wall-masonry.svg` | SVG | 512x512 | 33.6 KB | Wall faces: running-bond golden sandstone blocks, bevels, chips, hairline cracks, faint teal damp streaks. Tiles every 8x8 cells, anchored to the global grid. |

Superseded and removed in this stage: `marble-surface.svg` (replaced by `marble-paving.svg`).

All textures are authored on a 64-px-per-cell grid and displayed scaled to the live cell size; sheets repeat every 8 cells
and are positioned using each cell's column/row modulo 8, so patterns continue seamlessly across cells.
