# Maze rendering — integration contract (Engineer 1 → Engineers 2 & 3)

Terrain is rendered from `state.maze.tiles[y][x]` (row 0 at the top, column 0 at the left). `maze-terrain.ts`
classifies each cell from its neighbors; `board.component.html` renders one `.maze-cell` per tile.

## Cell structure (unchanged contract)

```html
<div class="maze-cell cell--{wall|floor|entrance|exit|well|loophole} …terrain classes"
     data-x data-y data-tile aria-label title style="--px; --py">
  <div class="maze-cell__environment" aria-hidden="true"></div>   <!-- terrain art: owned by Engineer 1 -->
  <div class="maze-cell__markers"></div>                          <!-- slot for Engineers 2 and 3 (placeholders live here) -->
</div>
```

`ENTRANCE`/`EXIT`/`WELL`/`LOOPHOLE` cells also contain a `.terrain-detail--*` emblem span *inside the environment layer* (decorative; the layer is `aria-hidden`). The accessible description stays on `.maze-cell` (`aria-label` and `title`).

## The markers slot

- `.maze-cell` is `position: relative; isolation: isolate;` a square of `--maze-cell-size` (whole pixels), `contain: layout style`.
- `.maze-cell__environment` is `position: absolute; inset: 0` (walls: up to 0.5px bleed on joined sides), `z-index: 0`, `pointer-events: none`.
- `.maze-cell__markers` is `position: absolute; inset: 0; z-index: 3; pointer-events: none`, **empty of terrain art**, and always sits above the terrain.
  Put hero, enemy and gem elements inside it. Layer entities with `z-index` *inside* it (gems below enemies below the hero); they cannot slip below the terrain because the cell is an isolated stacking context and the slot is above the environment layer.
- The existing placeholders are untouched and still render inside the slot: `.gem-marker` (z-index 1), `.enemy-marker` (2), `.hero-marker` (3), plus the `.cell--occupied` state class on `.maze-cell`. Their conditions (`isHero`, `isEnemy`, `isGem`) are unchanged. Replace their visuals, not their hooks.
- Cells are never clipped (`overflow` is visible), so a marker may draw slightly beyond its cell if needed.
- Terrain never emits movement and has no pointer interaction.

## Useful CSS custom properties (on `.maze-board`)

`--maze-cell-size` (px, whole pixels where supported), `--maze-columns`, `--ink-line`, `--corner-radius`.

## Terrain classes (visual only; walkability is unaffected)

Walls: `wall-edge--{north,east,south,west}` (side faces walkable terrain), `wall-void--{north,east,south,west}` (side faces the map boundary),
`wall-round--{ne,nw,se,sw}`, `wall-shape--{pillar|end|straight|corner|tee|cross|mass}`.
Walkable: `floor-shade--{north,east,south,west}`, `floor-corner--{ne,nw,se,sw}`, `floor-detail--{1..4}`.

## Palette guidance for character/gem art

Floors are pale ivory/sand (≈ #e5d5a8) with warm light pools; walls are golden sandstone (≈ #d8ad5f) with dark-brown ink outlines (#3a2610).
Gold-on-ivory markers have low contrast; prefer darker outlines or saturated, darker fills.
