import { Direction } from './direction.model';

export type GameStatus = 'IN_PROGRESS' | 'WON' | 'LOST';
export type MazeCellType = 'WALL' | 'FLOOR' | 'ENTRANCE' | 'EXIT' | 'WELL' | 'LOOPHOLE';
export type CompassBearing = 'NORTH' | 'SOUTH' | 'EAST' | 'WEST' | 'ARRIVED';

export interface Position {
  x: number;
  y: number;
}

export interface MazeSummary {
  id: string;
  name: string;
  width: number;
  height: number;
}

export interface LevelSummary {
  id: string;
  name: string;
  enemyCount: number;
}

export interface HeroState extends Position {
  lives: number;
  gemsCollected: number;
}

export interface EnemyState {
  id: number;
  position: Position;
}

export interface MazeState extends MazeSummary {
  /** Rows are in display order: tiles[0] is the top row (y = 0). */
  tiles: MazeCellType[][];
}

export interface GameState {
  gameId: string;
  playerName: string;
  levelId: string;
  seed: number;
  status: GameStatus;
  turn: number;
  hero: HeroState;
  enemies: EnemyState[];
  gems: Position[];
  maze: MazeState;
}

export interface GameEvent {
  type: string;
  turn: number;
  data: Record<string, unknown>;
}

export interface MoveResponse {
  state: GameState;
  events: GameEvent[];
}

export interface StartGameRequest {
  playerName: string;
  mazeId: string;
  /** The REST contract intentionally names this field `level`, not `levelId`. */
  level: string;
  seed?: number;
}

export interface GameHudModel {
  gameId: string;
  playerName: string;
  status: GameStatus;
  lives: number;
  position: Position;
  bearing: CompassBearing;
  gems: number;
  turns: number;
  score: {
    gemsCollected: number;
    turns: number;
    livesRemaining: number;
    elapsedSeconds: number;
  };
  /** Added by the API integration owner; absent on the received backend snapshot. */
  levelId?: string;
}

export type { Direction };
