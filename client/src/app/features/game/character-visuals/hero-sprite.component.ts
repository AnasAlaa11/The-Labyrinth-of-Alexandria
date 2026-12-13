import { Component } from '@angular/core';

/** Decorative top-down explorer; the parent cell carries the accessible description. */
@Component({
  selector: 'app-hero-sprite',
  standalone: true,
  host: { class: 'hero-marker', 'aria-hidden': 'true' },
  template: '<img src="/assets/game/characters/hero.svg" alt="">',
  styles: ':host { position: absolute; width: 90%; height: 90%; z-index: 2; } img { display: block; width: 100%; height: 100%; }'
})
export class HeroSpriteComponent {}
