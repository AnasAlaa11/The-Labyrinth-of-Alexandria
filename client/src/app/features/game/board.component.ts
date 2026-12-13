import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, OnChanges, Output, SimpleChanges } from '@angular/core';
import { Direction } from '../../core/models/direction.model';
import { GameState, MazeCellType } from '../../core/models/game-state.model';
import { buildMazeView, MazeView } from './maze-rendering/maze-view';

@Component({
  selector: 'app-board',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './board.component.html',
  styleUrl: './board.component.scss'
})
export class BoardComponent implements OnChanges {
  @Input({ required: true }) state!: GameState;
  @Input() disabled = false;
  @Input() moving = false;
  @Output() readonly moveRequested = new EventEmitter<Direction>();

  /** Presentation-only terrain model derived from state.maze.tiles; rebuilt only when the tile matrix changes. */
  mazeView: MazeView = { rows: [], lights: [] };
  private builtKey = '';

  ngOnChanges(changes: SimpleChanges): void {
    if (!changes['state'] || !this.state?.maze) return;
    // A new GameState object arrives after every move; only rebuild terrain when the tiles really differ.
    const key = this.state.maze.tiles.map(row => row.join(',')).join('|');
    if (key !== this.builtKey) {
      this.builtKey = key;
      this.mazeView = buildMazeView(this.state.maze.tiles);
    }
  }

  isHero(x: number, y: number): boolean {
    return this.state.hero.x === x && this.state.hero.y === y;
  }

  isEnemy(x: number, y: number): boolean {
    return this.state.enemies.some(enemy => enemy.position.x === x && enemy.position.y === y);
  }

  isGem(x: number, y: number): boolean {
    return this.state.gems.some(gem => gem.x === x && gem.y === y);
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
