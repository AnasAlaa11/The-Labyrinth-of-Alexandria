import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';
import { Direction } from '../../core/models/direction.model';
import { GameState, MazeCellType } from '../../core/models/game-state.model';
import { TerrainCell, buildTerrainGrid } from './maze-rendering/maze-terrain';

@Component({
  selector: 'app-board',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './board.component.html',
  styleUrl: './board.component.scss'
})
export class BoardComponent {
  @Input({ required: true }) state!: GameState;
  @Input() disabled = false;
  @Input() moving = false;
  @Output() readonly moveRequested = new EventEmitter<Direction>();

  isHero(x: number, y: number): boolean {
    return this.state.hero.x === x && this.state.hero.y === y;
  }

  isEnemy(x: number, y: number): boolean {
    return this.state.enemies.some(enemy => enemy.position.x === x && enemy.position.y === y);
  }

  isGem(x: number, y: number): boolean {
    return this.state.gems.some(gem => gem.x === x && gem.y === y);
  }

  private terrainSource?: readonly (readonly MazeCellType[])[];
  private terrainGrid: TerrainCell[][] = [];

  /**
   * Presentation-only neighbor analysis (edges, rounded corners, junction caps,
   * contact shadows). Rebuilt only when the server supplies a new tile matrix.
   */
  terrain(x: number, y: number): TerrainCell | undefined {
    const tiles = this.state.maze.tiles;
    if (this.terrainSource !== tiles) {
      this.terrainSource = tiles;
      this.terrainGrid = buildTerrainGrid(tiles);
    }
    return this.terrainGrid[y]?.[x];
  }

  cellDescription(tile: MazeCellType, x: number, y: number): string {
    const occupants = [
      this.isHero(x, y) ? 'hero' : '',
      this.isEnemy(x, y) ? 'enemy' : '',
      this.isGem(x, y) ? 'gem' : ''
    ].filter(Boolean);
    const terrain = tile.toLowerCase().replace('_', ' ');
    return `${terrain}, column ${x}, row ${y}${occupants.length ? ', ' + occupants.join(', ') : ''}`;
  }

  requestMove(direction: Direction): void {
    if (!this.disabled && !this.moving) {
      this.moveRequested.emit(direction);
    }
  }
}
