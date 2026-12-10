export type Direction = 'UP' | 'DOWN' | 'LEFT' | 'RIGHT';

const KEY_DIRECTIONS: Readonly<Record<string, Direction>> = {
  arrowup: 'UP',
  w: 'UP',
  arrowdown: 'DOWN',
  s: 'DOWN',
  arrowleft: 'LEFT',
  a: 'LEFT',
  arrowright: 'RIGHT',
  d: 'RIGHT'
};

/** Translates a keyboard key into a server direction; it does not validate a game move. */
export function directionForKey(key: string): Direction | null {
  return KEY_DIRECTIONS[key.toLowerCase()] ?? null;
}
