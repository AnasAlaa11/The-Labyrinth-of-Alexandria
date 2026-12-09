import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { finalize } from 'rxjs';
import { GameApiService } from '../../core/services/game-api.service';
import { GameStateService } from '../../core/services/game-state.service';
import { describeApiError } from '../../core/services/api-error.util';
import { LevelSummary, MazeSummary, StartGameRequest } from '../../core/models/game-state.model';

/** Rejects a value that contains only whitespace without changing the submitted name. */
function nonWhitespace(control: AbstractControl): ValidationErrors | null {
  return typeof control.value === 'string' && control.value.trim().length > 0
    ? null
    : { whitespace: true };
}

@Component({
  selector: 'app-setup',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './setup.component.html',
  styleUrl: './setup.component.scss'
})
export class SetupComponent implements OnInit {
  private readonly formBuilder = inject(FormBuilder);
  private readonly api = inject(GameApiService);
  private readonly gameState = inject(GameStateService);
  private readonly router = inject(Router);

  readonly form = this.formBuilder.nonNullable.group({
    playerName: ['', [Validators.required, nonWhitespace, Validators.maxLength(36)]],
    mazeId: ['', Validators.required],
    level: ['', Validators.required],
    seed: ['']
  });

  mazes: MazeSummary[] = [];
  levels: LevelSummary[] = [];
  loadingMazes = true;
  loadingLevels = true;
  starting = false;
  mazeError = '';
  levelError = '';
  startError = '';
  seedError = '';

  ngOnInit(): void {
    this.gameState.clearGame();
    this.loadMazes();
    this.loadLevels();
  }

  get catalogueLoading(): boolean {
    return this.loadingMazes || this.loadingLevels;
  }

  get canStart(): boolean {
    return !this.starting && !this.catalogueLoading && this.mazes.length > 0 &&
      this.levels.length > 0 && this.form.valid;
  }

  loadMazes(): void {
    this.loadingMazes = true;
    this.mazeError = '';
    this.api.listMazes().pipe(finalize(() => this.loadingMazes = false)).subscribe({
      next: mazes => {
        this.mazes = mazes;
        if (mazes.length === 1) {
          this.form.controls.mazeId.setValue(mazes[0].id);
        }
      },
      error: error => {
        this.mazeError = describeApiError(error, 'The maze catalogue could not be loaded.');
      }
    });
  }

  loadLevels(): void {
    this.loadingLevels = true;
    this.levelError = '';
    this.api.listLevels().pipe(finalize(() => this.loadingLevels = false)).subscribe({
      next: levels => {
        this.levels = levels;
        if (levels.length === 1) {
          this.form.controls.level.setValue(levels[0].id);
        }
      },
      error: error => {
        this.levelError = error instanceof HttpErrorResponse && error.status === 404
          ? 'The server does not expose the required GET /api/levels endpoint yet. This API addition is assigned to Engineer 3.'
          : describeApiError(error, 'The level catalogue could not be loaded.');
      }
    });
  }

  retryCatalogues(): void {
    if (this.mazeError) {
      this.loadMazes();
    }
    if (this.levelError) {
      this.loadLevels();
    }
  }

  startGame(): void {
    this.startError = '';
    this.seedError = '';

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { playerName, mazeId, level, seed } = this.form.getRawValue();
    const cleanSeed = seed.trim();
    let parsedSeed: number | undefined;

    if (cleanSeed) {
      if (!/^-?\d+$/.test(cleanSeed) || !Number.isSafeInteger(Number(cleanSeed))) {
        this.seedError = 'Enter a whole-number seed within the safe integer range.';
        return;
      }
      parsedSeed = Number(cleanSeed);
    }

    const request: StartGameRequest = {
      playerName: playerName.trim(),
      mazeId,
      level
    };
    if (parsedSeed !== undefined) {
      request.seed = parsedSeed;
    }

    this.starting = true;
    this.api.startGame(request).pipe(finalize(() => this.starting = false)).subscribe({
      next: state => {
        this.gameState.setState(state);
        this.router.navigate(['/game', state.gameId]);
      },
      error: error => {
        this.startError = describeApiError(error, 'The expedition could not be started.');
      }
    });
  }
}
