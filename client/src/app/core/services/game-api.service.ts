import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  GameHudModel,
  GameState,
  LevelSummary,
  MazeSummary,
  MoveResponse,
  StartGameRequest
} from '../models/game-state.model';
import { Direction } from '../models/direction.model';
import { environment } from '../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class GameApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiBaseUrl.replace(/\/$/, '');
  private readonly gamesUrl = `${this.baseUrl}/api/games`;

  listMazes(): Observable<MazeSummary[]> {
    return this.http.get<MazeSummary[]>(`${this.baseUrl}/api/mazes`);
  }

  listLevels(): Observable<LevelSummary[]> {
    return this.http.get<LevelSummary[]>(`${this.baseUrl}/api/levels`);
  }

  startGame(request: StartGameRequest): Observable<GameState> {
    return this.http.post<GameState>(this.gamesUrl, request);
  }

  getGame(gameId: string): Observable<GameState> {
    return this.http.get<GameState>(`${this.gamesUrl}/${encodeURIComponent(gameId)}`);
  }

  move(gameId: string, direction: Direction): Observable<MoveResponse> {
    return this.http.post<MoveResponse>(
      `${this.gamesUrl}/${encodeURIComponent(gameId)}/moves`,
      { direction }
    );
  }

  getHud(gameId: string): Observable<GameHudModel> {
    return this.http.get<GameHudModel>(`${this.gamesUrl}/${encodeURIComponent(gameId)}/hud`);
  }

  restartGame(gameId: string): Observable<GameState> {
    return this.http.post<GameState>(
      `${this.gamesUrl}/${encodeURIComponent(gameId)}/restart`,
      null
    );
  }

  deleteGame(gameId: string): Observable<void> {
    return this.http.delete<void>(`${this.gamesUrl}/${encodeURIComponent(gameId)}`);
  }
}
