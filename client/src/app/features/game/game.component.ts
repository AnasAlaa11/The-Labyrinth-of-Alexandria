import { CommonModule } from '@angular/common';
import { Component, HostListener, OnDestroy, OnInit, inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { EMPTY, Subject, catchError, finalize, of, switchMap, takeUntil, tap } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';
import { Direction, directionForKey } from '../../core/models/direction.model';
import { GameApiService } from '../../core/services/game-api.service';
import { GameStateService } from '../../core/services/game-state.service';
import { describeApiError } from '../../core/services/api-error.util';
import { BoardComponent } from './board.component';
import { HudComponent } from '../hud/hud.component';

@Component({
  selector: 'app-game',
  standalone: true,
  imports: [CommonModule, BoardComponent, HudComponent],
  templateUrl: './game.component.html',
  styleUrl: './game.component.scss'
})
export class GameComponent implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(GameApiService);
  private readonly gameState = inject(GameStateService);
  private readonly destroy$ = new Subject<void>();

  readonly state$ = this.gameState.state$;
  readonly hud$ = this.gameState.hud$;
  readonly events$ = this.gameState.events$;

  gameId = '';
  loading = true;
  isMoving = false;
  isRestarting = false;
  isLeaving = false;
  errorMessage = '';
  hudMessage = '';
  gameUnavailable = false;

  ngOnInit(): void {
    this.gameId = this.route.snapshot.paramMap.get('gameId') ?? '';
    if (!this.gameId) {
      this.router.navigate(['/']);
      return;
    }

    const current = this.gameState.currentState;
    if (current?.gameId === this.gameId) {
      this.loading = false;
      this.loadHudProjection();
    } else {
      this.api.getGame(this.gameId).pipe(
        takeUntil(this.destroy$),
        finalize(() => this.loading = false)
      ).subscribe({
        next: state => {
          this.gameState.setState(state);
          this.loadHudProjection();
        },
        error: error => {
          this.errorMessage = describeApiError(error, 'The expedition could not be restored.');
          this.gameUnavailable = true;
        }
      });
    }
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  @HostListener('window:keydown', ['$event'])
  onWindowKeydown(event: KeyboardEvent): void {
    if (event.repeat) {
      return;
    }

    const target = event.target;
    if (target && typeof (target as Element).closest === 'function' &&
      (target as Element).closest('input, textarea, select, button, a, [contenteditable="true"]')) {
      return;
    }

    const direction = directionForKey(event.key);
    if (!direction) {
      return;
    }

    event.preventDefault();
    this.requestMove(direction);
  }

  requestMove(direction: Direction): void {
    const current = this.gameState.currentState;
    if (!current || this.isMoving || this.isRestarting || this.isLeaving ||
      current.status !== 'IN_PROGRESS' || this.loading) {
      return;
    }

    this.isMoving = true;
    this.errorMessage = '';
    this.hudMessage = '';

    this.api.move(this.gameId, direction).pipe(
      tap(response => this.gameState.applyMoveResponse(response)),
      switchMap(() => {
        // The observer has processed the turn events on the server. Read its current projection
        // after that event (never on a timer) so the compass remains server-authoritative.
        this.gameState.setHud(null);
        return this.api.getHud(this.gameId).pipe(
          tap(hud => this.gameState.setHud(hud)),
          catchError(error => {
            this.hudMessage = describeApiError(error, 'The turn completed, but the server HUD projection could not be refreshed.');
            return of(null);
          })
        );
      }),
      takeUntil(this.destroy$),
      finalize(() => this.isMoving = false)
    ).subscribe({
      error: error => this.handleMoveError(error)
    });
  }

  restartGame(): void {
    if (this.isMoving || this.isRestarting || this.isLeaving) {
      return;
    }

    this.isRestarting = true;
    this.errorMessage = '';
    this.hudMessage = '';
    this.api.restartGame(this.gameId).pipe(
      tap(state => this.gameState.applyRestart(state)),
      switchMap(() => this.api.getHud(this.gameId).pipe(
        tap(hud => this.gameState.setHud(hud)),
        catchError(error => {
          this.hudMessage = describeApiError(error, 'The game restarted, but its HUD projection is unavailable.');
          return of(null);
        })
      )),
      takeUntil(this.destroy$),
      finalize(() => this.isRestarting = false)
    ).subscribe({
      error: error => this.errorMessage = describeApiError(error, 'The expedition could not be restarted.')
    });
  }

  leaveGame(): void {
    if (this.isMoving || this.isRestarting || this.isLeaving) {
      return;
    }

    this.isLeaving = true;
    this.api.deleteGame(this.gameId).pipe(
      takeUntil(this.destroy$),
      finalize(() => this.isLeaving = false)
    ).subscribe({
      next: () => this.returnToSetup(),
      error: error => {
        if (error instanceof HttpErrorResponse && error.status === 404) {
          this.returnToSetup();
          return;
        }
        this.errorMessage = describeApiError(error, 'The expedition could not be closed.');
      }
    });
  }

  returnToSetup(): void {
    this.gameState.clearGame();
    this.router.navigate(['/']);
  }

  private loadHudProjection(): void {
    this.hudMessage = '';
    this.api.getHud(this.gameId).pipe(takeUntil(this.destroy$)).subscribe({
      next: hud => this.gameState.setHud(hud),
      error: error => {
        this.gameState.setHud(null);
        this.hudMessage = describeApiError(error, 'The server HUD projection is unavailable.');
      }
    });
  }

  private handleMoveError(error: unknown): void {
    this.errorMessage = describeApiError(error, 'The move could not be completed.');

    if (error instanceof HttpErrorResponse && error.status === 404) {
      this.gameUnavailable = true;
    }
    if (error instanceof HttpErrorResponse && error.status === 409) {
      this.refreshAuthoritativeState();
    }
  }

  private refreshAuthoritativeState(): void {
    this.api.getGame(this.gameId).pipe(
      tap(state => this.gameState.setState(state)),
      switchMap(() => this.api.getHud(this.gameId).pipe(
        tap(hud => this.gameState.setHud(hud)),
        catchError(() => of(null))
      )),
      catchError(() => EMPTY),
      takeUntil(this.destroy$)
    ).subscribe();
  }
}
