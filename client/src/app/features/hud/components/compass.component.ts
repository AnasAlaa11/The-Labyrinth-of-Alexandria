import { CommonModule } from '@angular/common';
import { Component, Input } from '@angular/core';
import { CompassBearing } from '../../../core/models/game-state.model';

@Component({
  selector: 'app-compass',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="compass-wrap" [class.compass-wrap--arrived]="bearing === 'ARRIVED'"
      [class.compass-wrap--unavailable]="!bearing" aria-live="polite">
      <div class="compass-face" aria-hidden="true">
        <span class="compass-north">N</span>
        <span class="compass-east">E</span>
        <span class="compass-south">S</span>
        <span class="compass-west">W</span>
        <svg *ngIf="bearing && bearing !== 'ARRIVED'" class="compass-arrow"
          viewBox="0 0 32 40" [style.transform]="'rotate(' + rotation + 'deg)'">
          <path d="M16 2 L29 36 L16 29 L3 36 Z" />
          <path class="arrow-cut" d="M16 8 L16 29 L3 36 Z" />
        </svg>
        <span *ngIf="bearing === 'ARRIVED'" class="arrival-mark">✦</span>
        <span *ngIf="!bearing" class="unknown-mark">?</span>
      </div>
      <div class="compass-copy">
        <strong>{{ bearing === 'ARRIVED' ? 'EXIT REACHED' : bearing || 'UNAVAILABLE' }}</strong>
        <small>{{ bearing === 'ARRIVED' ? 'You are at an exit' : bearing ? 'Server bearing' : 'Waiting for server projection' }}</small>
      </div>
    </div>
  `,
  styles: [`
    :host { display: block; }
    .compass-wrap { display: flex; align-items: center; gap: 14px; min-width: 0; }
    .compass-face { position: relative; width: 76px; height: 76px; flex: 0 0 76px; display: grid; place-items: center; border: 1px solid rgba(202,177,126,.34); border-radius: 50%; background: radial-gradient(circle, rgba(198,169,116,.08), rgba(9,18,24,.42) 70%); box-shadow: inset 0 0 0 5px rgba(202,177,126,.035); }
    .compass-face::before, .compass-face::after { content: ''; position: absolute; background: rgba(166,178,164,.2); }
    .compass-face::before { width: 1px; height: 54px; }
    .compass-face::after { height: 1px; width: 54px; }
    .compass-face span:not(.arrival-mark):not(.unknown-mark) { position: absolute; z-index: 2; color: #84948b; font: 7px 'DM Mono', monospace; }
    .compass-north { top: 7px; } .compass-south { bottom: 7px; } .compass-east { right: 8px; } .compass-west { left: 8px; }
    .compass-arrow { position: relative; z-index: 3; width: 26px; height: 34px; overflow: visible; fill: #d0ad73; filter: drop-shadow(0 1px 4px rgba(208,173,115,.35)); transition: transform .24s ease; }
    .compass-arrow .arrow-cut { fill: #806d4c; }
    .arrival-mark { position: relative; z-index: 3; color: #8fbd9b; font-size: 32px; text-shadow: 0 0 18px rgba(143,189,155,.4); }
    .unknown-mark { position: relative; z-index: 3; color: #7f9089; font: 700 22px 'Space Grotesk', sans-serif; }
    .compass-copy { display: grid; gap: 5px; }
    .compass-copy strong { color: #e7e9df; font: 700 10px 'DM Mono', monospace; letter-spacing: .1em; }
    .compass-copy small { color: #83938d; font-size: 10px; }
    .compass-wrap--arrived .compass-face { border-color: rgba(143,189,155,.45); }
  `]
})
export class CompassComponent {
  @Input() bearing: CompassBearing | null = null;

  get rotation(): number {
    switch (this.bearing) {
      case 'EAST': return 90;
      case 'SOUTH': return 180;
      case 'WEST': return 270;
      case 'NORTH':
      default: return 0;
    }
  }
}
