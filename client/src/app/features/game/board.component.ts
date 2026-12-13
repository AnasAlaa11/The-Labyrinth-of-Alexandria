import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, OnChanges, Output, SimpleChanges } from '@angular/core';
import { Direction } from '../../core/models/direction.model';
import { GameState, MazeCellType } from '../../core/models/game-state.model';
import { buildMazeView, MazeView } from './maze-rendering/maze-view';
import { EnemySpriteComponent } from './character-visuals/enemy-sprite.component';
import { HeroSpriteComponent } from './character-visuals/hero-sprite.component';
import { GemBurstComponent } from './gem-visuals/gem-burst.component';
import { GemSpriteComponent } from './gem-visuals/gem-sprite.component';
import { gemKey, gemTransitions, GemTransitions } from './gem-visuals/gem-transitions';

/**
 * Visual mirror of the server default labyrinth.strategy.medium.sensing-radius.
 * The API does not expose the runtime value, so an override there is not reflected here.
 */
const MEDIUM_SENSING_RADIUS = 5;

@Component({
  selector: 'app-board',
  standalone: true,
  imports: [CommonModule, EnemySpriteComponent, HeroSpriteComponent, GemSpriteComponent, GemBurstComponent],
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
  private gemChanges: GemTransitions = { spawned: new Set(), collected: new Set() };

  ngOnChanges(changes: SimpleChanges): void {
    if (!changes['state'] || !this.state?.maze) return;
    this.gemChanges = gemTransitions(changes['state'].previousValue, this.state);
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

  enemiesAt(x: number, y: number): GameState['enemies'] {
    return this.state.enemies.filter(enemy => enemy.position.x === x && enemy.position.y === y);
  }

  /** Hard always hunts, Medium within an inclusive Manhattan radius; anything else is shown wandering. */
  isHunting(enemy: GameState['enemies'][number]): boolean {
    if (this.state.levelId === 'hard') return true;
    if (this.state.levelId !== 'medium') return false;
    const { x, y } = this.state.hero;
    return Math.abs(enemy.position.x - x) + Math.abs(enemy.position.y - y) <= MEDIUM_SENSING_RADIUS;
  }

  isGem(x: number, y: number): boolean {
    return this.state.gems.some(gem => gem.x === x && gem.y === y);
  }

  isGemSpawned(x: number, y: number): boolean {
    return this.gemChanges.spawned.has(gemKey({ x, y }));
  }

  isGemCollected(x: number, y: number): boolean {
    return this.gemChanges.collected.has(gemKey({ x, y }));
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
