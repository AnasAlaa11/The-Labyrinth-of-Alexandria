import { Component, input } from '@angular/core';

/** Decorative archive crystal; the parent cell carries the accessible description. */
@Component({
  selector: 'app-gem-sprite',
  standalone: true,
  host: { class: 'gem-marker', 'aria-hidden': 'true', '[class.is-spawned]': 'spawned()' },
  template: '<img src="/assets/game/gems/archive-crystal.svg" alt="">',
  styles: `
    :host { position: absolute; width: 48%; height: 48%; z-index: 0; }
    img { display: block; width: 100%; height: 100%; filter: drop-shadow(0 0 2px rgba(120,255,232,.75)); animation: breathe 2.8s ease-in-out infinite; }
    :host(.is-spawned) img { animation: appear .45s ease-out, breathe 2.8s .45s ease-in-out infinite; }
    @keyframes breathe { 50% { transform: scale(1.08); filter: drop-shadow(0 0 4px rgba(160,255,240,.9)); } }
    @keyframes appear { from { transform: scale(.2); opacity: 0; } 65% { transform: scale(1.25); opacity: 1; } }
    @media (prefers-reduced-motion: reduce) { img, :host(.is-spawned) img { animation: none; } }
  `
})
export class GemSpriteComponent {
  readonly spawned = input(false);
}
