import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import { GameApiService } from './game-api.service';
import { StartGameRequest } from '../models/game-state.model';

describe('GameApiService', () => {
  let api: GameApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    api = TestBed.inject(GameApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('sends the agreed `level` key when creating a game', () => {
    const request: StartGameRequest = { playerName: 'Explorer', mazeId: 'maze-1', level: 'medium', seed: 12 };
    api.startGame(request).subscribe();

    const req = http.expectOne('/api/games');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ playerName: 'Explorer', mazeId: 'maze-1', level: 'medium', seed: 12 });
    expect(req.request.body.levelId).toBeUndefined();
    req.flush({});
  });

  it('loads levels from the server catalogue instead of hard-coding them', () => {
    api.listLevels().subscribe(levels => expect(levels[0].enemyCount).toBe(2));
    const req = http.expectOne('/api/levels');
    expect(req.request.method).toBe('GET');
    req.flush([{ id: 'easy', name: 'Easy', enemyCount: 2 }]);
  });


  it('restarts a game using the bodyless restart endpoint', () => {
    api.restartGame('game-1').subscribe();
    const req = http.expectOne('/api/games/game-1/restart');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toBeNull();
    req.flush({});
  });

  it('posts one direction in the move request body', () => {
    api.move('game-1', 'LEFT').subscribe();
    const req = http.expectOne('/api/games/game-1/moves');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ direction: 'LEFT' });
    req.flush({ state: {}, events: [] });
  });
});
