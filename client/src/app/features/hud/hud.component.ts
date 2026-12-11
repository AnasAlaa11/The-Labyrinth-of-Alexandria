import { CommonModule } from '@angular/common';
import { Component, Input } from '@angular/core';
import { GameEvent, GameHudModel, GameState, GameStatus } from '../../core/models/game-state.model';
import { CompassComponent } from './components/compass.component';
import { GameInfoComponent } from './components/game-info.component';
import { LivesComponent } from './components/lives.component';

@Component({
  selector: 'app-hud',
  standalone: true,
  imports: [CommonModule, LivesComponent, GameInfoComponent, CompassComponent],
  templateUrl: './hud.component.html',
  styleUrl: './hud.component.scss'
})
export class HudComponent {
  @Input({ required: true }) state!: GameState;
  @Input() hud: GameHudModel | null = null;
  @Input() events: GameEvent[] = [];

  get statusLabel(): string {
    switch (this.currentStatus) {
      case 'WON': return 'EXPEDITION COMPLETE';
      case 'LOST': return 'EXPEDITION ENDED';
      default: return 'IN PROGRESS';
    }
  }

  get currentStatus(): GameStatus {
    return this.hud?.status ?? this.state.status;
  }

  get latestEventLabel(): string {
    const latest = this.events[this.events.length - 1];
    return latest ? latest.type : 'Awaiting next turn';
  }
}
