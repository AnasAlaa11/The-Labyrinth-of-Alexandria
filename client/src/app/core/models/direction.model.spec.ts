import { describe, expect, it } from 'vitest';
import { directionForKey } from './direction.model';

describe('directionForKey', () => {
  it.each([
    ['ArrowUp', 'UP'], ['w', 'UP'], ['W', 'UP'],
    ['ArrowDown', 'DOWN'], ['s', 'DOWN'], ['S', 'DOWN'],
    ['ArrowLeft', 'LEFT'], ['a', 'LEFT'], ['A', 'LEFT'],
    ['ArrowRight', 'RIGHT'], ['d', 'RIGHT'], ['D', 'RIGHT']
  ])('maps %s to %s', (key, expected) => {
    expect(directionForKey(key)).toBe(expected);
  });

  it('does not map unrelated keys to a game direction', () => {
    expect(directionForKey('Enter')).toBeNull();
    expect(directionForKey(' ')).toBeNull();
  });
});
