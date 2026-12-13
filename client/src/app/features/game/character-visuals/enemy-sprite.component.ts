import { Component, computed, input } from '@angular/core';

const VARIANTS = 3;

/** Decorative guardian. The variant is cosmetic and stable for a given id. */
@Component({
  selector: 'app-enemy-sprite',
  standalone: true,
  host: {
    class: 'enemy-marker',
    'aria-hidden': 'true',
    '[class.is-alert]': 'alert()',
    '[attr.data-variant]': 'variant()'
  },
  template: `<img [src]="'/assets/game/characters/guardian-' + variant() + '.svg'" alt="">
    @if (alert()) { <img class="alert" src="/assets/game/characters/guardian-alert.svg" alt=""> }`,
  styles: `
    :host { position: absolute; width: 94%; height: 94%; z-index: 1; }
    img { position: absolute; inset: 0; width: 100%; height: 100%; transform: scale(.86); filter: brightness(.85) saturate(.8); transition: transform .25s, filter .25s; }
    :host(.is-alert) img { transform: none; filter: drop-shadow(0 0 2px #ff4a2e); }
    .alert { animation: wake .3s ease-out; }
    @keyframes wake { from { opacity: 0; } }
    @media (prefers-reduced-motion: reduce) { img { transition: none; } .alert { animation: none; } }
  `
})
export class EnemySpriteComponent {
  readonly enemyId = input.required<string | number>();
  readonly alert = input(false);
  readonly variant = computed(() =>
    [...String(this.enemyId())].reduce((sum, c) => sum + c.charCodeAt(0), 0) % VARIANTS);
}
