import { CommonModule } from '@angular/common';
import { Component, Input } from '@angular/core';
import { GameHudModel, GameState } from '../../../core/models/game-state.model';

@Component({
  selector: 'app-game-info',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="info-grid" *ngIf="state">
      <div class="info-cell">
        <span class="info-label">HERO POSITION</span>
        <strong class="info-value position-value">({{ hud?.position?.x ?? state.hero.x }}, {{ hud?.position?.y ?? state.hero.y }})</strong>
      </div>
      <div class="info-cell">
        <span class="info-label">TURN COUNTER</span>
        <strong class="info-value">{{ hud?.turns ?? state.turn }}</strong>
      </div>
      <div class="info-cell">
        <span class="info-label">GEMS COLLECTED</span>
        <strong class="info-value gem-value"><span aria-hidden="true">◆</span> {{ hud?.gems ?? state.hero.gemsCollected }}</strong>
      </div>
      <div class="info-cell">
        <span class="info-label">CURRENT LEVEL</span>
        <strong class="info-value level-value">{{ hud?.levelId ?? state.levelId }}</strong>
      </div>
    </div>
  `,
  styles: [`
    :host { display: block; }
    .info-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px; }
    .info-cell { min-width: 0; display: grid; gap: 7px; padding: 2px 14px; border-left: 1px solid rgba(144,160,150,.15); }
    .info-cell:first-child { border-left: 0; padding-left: 0; }
    .info-label { color: #7d8e87; font: 8px 'DM Mono', monospace; letter-spacing: .12em; }
    .info-value { overflow: hidden; color: #e8e9df; font: 600 17px 'Space Grotesk', sans-serif; text-overflow: ellipsis; white-space: nowrap; }
    .position-value { color: #d2b17a; }
    .gem-value span { color: #7dc1bd; font-size: 12px; }
    .level-value { color: #9eb6a6; font-size: 14px; text-transform: uppercase; }
    @media (max-width: 620px) { .info-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); row-gap: 17px; } .info-cell:nth-child(3) { border-left: 0; padding-left: 0; } }
  `]
})
export class GameInfoComponent {
  @Input({ required: true }) state!: GameState;
  @Input() hud: GameHudModel | null = null;
}
