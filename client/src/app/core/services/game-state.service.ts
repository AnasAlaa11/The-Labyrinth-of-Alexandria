import { Injectable } from '@angular/core';
import { BehaviorSubject } from 'rxjs';
import { GameEvent, GameHudModel, GameState, MoveResponse } from '../models/game-state.model';

@Injectable({ providedIn: 'root' })
export class GameStateService {
  private readonly stateSubject = new BehaviorSubject<GameState | null>(null);
  private readonly hudSubject = new BehaviorSubject<GameHudModel | null>(null);
  private readonly eventsSubject = new BehaviorSubject<GameEvent[]>([]);

  readonly state$ = this.stateSubject.asObservable();
  readonly hud$ = this.hudSubject.asObservable();
  readonly events$ = this.eventsSubject.asObservable();

  get currentState(): GameState | null {
    return this.stateSubject.value;
  }

  get currentHud(): GameHudModel | null {
    return this.hudSubject.value;
  }

  setState(state: GameState): void {
    this.stateSubject.next(state);
    this.eventsSubject.next([]);
  }

  setHud(hud: GameHudModel | null): void {
    this.hudSubject.next(hud);
  }

  applyMoveResponse(response: MoveResponse): void {
    // The server's state is authoritative; event data is retained for display only.
    this.stateSubject.next(response.state);
    this.eventsSubject.next([...response.events]);
  }

  applyRestart(state: GameState): void {
    this.stateSubject.next(state);
    this.hudSubject.next(null);
    this.eventsSubject.next([]);
  }

  clearGame(): void {
    this.stateSubject.next(null);
    this.hudSubject.next(null);
    this.eventsSubject.next([]);
  }
}
