# Maze terrain asset provenance

The SVG textures in this directory (`wall-masonry.svg` and `marble-surface.svg`) are original vector artwork authored specifically for the Engineer 1 maze-world delivery. They were drawn as subtle, repeatable surface overlays for individual data-rendered cells. They do not encode any maze layout, tile coordinates, or gameplay state, and they contain no third-party artwork, fonts, trademarks, or copied reference imagery.

The terrain is still assembled per cell from the authoritative `state.maze.tiles[y][x]` matrix. These files provide texture only; cell type, dimensions, orientation, special-tile treatment, and neighbor-aware wall edges remain driven by the Angular template and styles.
