import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';
import { Direction } from '../../core/models/direction.model';
import { GameState, MazeCellType } from '../../core/models/game-state.model';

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

  isHeroAndEnemy(x: number, y: number): boolean {
    return this.isHero(x, y) && this.isEnemy(x, y);
  }

  isGem(x: number, y: number): boolean {
    return this.state.gems.some(gem => gem.x === x && gem.y === y);
  }

  tileSymbol(tile: MazeCellType): string {
    switch (tile) {
      case 'ENTRANCE': return 'IN';
      case 'EXIT': return 'OUT';
      case 'WELL': return '↓';
      case 'LOOPHOLE': return '◎';
      case 'WALL': return '';
      default: return '';
    }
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
