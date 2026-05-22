import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./features/lobby/pages/lobby-page/lobby-page').then(m => m.LobbyPage)
  },
  {
    path: 'register',
    loadComponent: () =>
      import('./features/player/pages/registration-page/registration-page').then(m => m.RegistrationPage)
  },
  {
    path: 'player/:id',
    loadComponent: () =>
      import('./features/player/pages/profile-page/profile-page').then(m => m.ProfilePage)
  },
  {
    path: 'decks',
    loadComponent: () =>
      import('./features/deck-builder/pages/deck-list-page/deck-list-page').then(m => m.DeckListPage)
  },
  {
    path: 'decks/new',
    loadComponent: () =>
      import('./features/deck-builder/pages/deck-editor-page/deck-editor-page').then(m => m.DeckEditorPage)
  },
  {
    path: 'decks/:id/edit',
    loadComponent: () =>
      import('./features/deck-builder/pages/deck-editor-page/deck-editor-page').then(m => m.DeckEditorPage)
  },
  {
    path: 'game/:id',
    loadComponent: () =>
      import('./features/game/pages/game-page/game-page').then(m => m.GamePage)
  },
  {
    path: '**',
    redirectTo: ''
  }
];
