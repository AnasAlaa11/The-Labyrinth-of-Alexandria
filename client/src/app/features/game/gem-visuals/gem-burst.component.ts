import { Component } from '@angular/core';

/**
 * One-shot collection effect. It sits above the hero but is hollow in the middle, so the hero stays visible.
 * With reduced motion it is not shown at all: the gem is simply gone.
 */
@Component({
  selector: 'app-gem-burst',
  standalone: true,
  host: { class: 'gem-burst', 'aria-hidden': 'true' },
  template: '<img src="/assets/game/gems/gem-collect.svg" alt="">',
  styles: `
    :host { position: absolute; inset: 0; z-index: 3; }
    img { display: block; width: 100%; height: 100%; animation: burst .7s ease-out forwards; }
    @keyframes burst { from { transform: scale(.45); opacity: 1; } 60% { opacity: 1; } to { transform: scale(1.1) rotate(25deg); opacity: 0; } }
    @media (prefers-reduced-motion: reduce) { :host { display: none; } }
  `
})
export class GemBurstComponent {}
