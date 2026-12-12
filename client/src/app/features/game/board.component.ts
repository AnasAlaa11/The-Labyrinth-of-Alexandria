import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';
import { Direction } from '../../core/models/direction.model';
import { GameState, MazeCellType } from '../../core/models/game-state.model';

type WallEdge = 'north' | 'east' | 'south' | 'west';

const WALL_EDGE_OFFSETS: Record<WallEdge, readonly [number, number]> = {
  north: [0, -1],
  east: [1, 0],
  south: [0, 1],
  west: [-1, 0]
};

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

  /**
   * Adds a visual edge to a wall side only when the adjacent server tile is
   * traversable. This is presentation-only: it never changes tile type or
   * movement semantics. Out-of-bounds neighbors are treated as closed edges.
   */
  isWallEdge(x: number, y: number, edge: WallEdge): boolean {
    const tiles = this.state.maze.tiles;
    if (tiles[y]?.[x] !== 'WALL') {
      return false;
    }

    const [dx, dy] = WALL_EDGE_OFFSETS[edge];
    const neighbor = tiles[y + dy]?.[x + dx];
    return neighbor !== undefined && neighbor !== 'WALL';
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
