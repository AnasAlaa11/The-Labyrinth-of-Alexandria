import { Routes } from '@angular/router';
import { SetupComponent } from './features/setup/setup.component';
import { GameComponent } from './features/game/game.component';

export const routes: Routes = [
  { path: '', component: SetupComponent, title: 'Start expedition | Labyrinth of Alexandria' },
  { path: 'game/:gameId', component: GameComponent, title: 'Expedition | Labyrinth of Alexandria' },
  { path: '**', redirectTo: '' }
];
