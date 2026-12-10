import { Component, Input } from '@angular/core';

@Component({
  selector: 'app-lives',
  standalone: true,
  template: `
    <div class="lives-display" aria-label="Lives remaining: {{ lives }}">
      <span class="life-icon" aria-hidden="true">♥</span>
      <span class="life-count">{{ lives }}</span>
      <span class="life-caption">{{ lives === 1 ? 'LIFE LEFT' : 'LIVES LEFT' }}</span>
    </div>
  `,
  styles: [`
    :host { display: block; }
    .lives-display { display: flex; align-items: center; gap: 9px; }
    .life-icon { color: #e78d7c; font-size: 22px; line-height: 1; text-shadow: 0 0 16px rgba(231,141,124,.22); }
    .life-count { color: #f5eee4; font: 700 23px 'Space Grotesk', sans-serif; }
    .life-caption { color: #82928d; font: 8px 'DM Mono', monospace; letter-spacing: .13em; }
  `]
})
export class LivesComponent {
  @Input({ required: true }) lives = 0;
}
