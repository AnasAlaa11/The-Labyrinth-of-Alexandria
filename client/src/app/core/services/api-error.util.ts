import { HttpErrorResponse } from '@angular/common/http';
import { ApiProblemDetail } from '../models/api-error.model';

export function describeApiError(error: unknown, fallback: string): string {
  if (!(error instanceof HttpErrorResponse)) {
    return fallback;
  }

  if (error.status === 0) {
    return 'The game server could not be reached. Check that Spring Boot is running, then try again.';
  }

  const problem = isProblemDetail(error.error) ? error.error : null;
  const detail = problem?.detail?.trim();

  switch (error.status) {
    case 400:
      return detail || 'The server rejected this request. Your last confirmed game state is unchanged.';
    case 404:
      return detail || 'The requested game, maze, level, or catalogue resource was not found.';
    case 409:
      return detail || 'This game has already finished. Refresh the game state before continuing.';
    default:
      return detail || problem?.title || fallback;
  }
}

function isProblemDetail(value: unknown): value is ApiProblemDetail {
  return typeof value === 'object' && value !== null;
}
