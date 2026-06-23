import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./pages/landing/landing.page').then(m => m.LandingPage)
  },
  {
    path: 'register',
    loadComponent: () =>
      import('./pages/registration/registration.page').then(m => m.RegistrationPage)
  },
  {
    path: '',
    loadComponent: () =>
      import('./layouts/main-layout.component').then(m => m.MainLayoutComponent),
    children: [
      {
        path: 'lobby',
        loadComponent: () =>
          import('./pages/lobby/lobby.page').then(m => m.LobbyPage)
      },
      {
        path: 'player/:id',
        loadComponent: () =>
          import('./pages/profile/profile.page').then(m => m.ProfilePage)
      },
      {
        path: 'decks',
        loadComponent: () =>
          import('./pages/deck-list/deck-list.page').then(m => m.DeckListPage)
      },
      {
        path: 'decks/new',
        loadComponent: () =>
          import('./pages/deck-editor/deck-editor.page').then(m => m.DeckEditorPage)
      },
      {
        path: 'decks/:id/edit',
        loadComponent: () =>
          import('./pages/deck-editor/deck-editor.page').then(m => m.DeckEditorPage)
      },
      {
        path: 'game',
        loadComponent: () =>
          import('./pages/game/game.page').then(m => m.GamePage)
      },
      {
        path: 'pokedex',
        loadComponent: () =>
          import('./pages/pokedex/pokedex.page').then(m => m.PokedexPage)
      }
    ]
  },
  {
    path: '**',
    redirectTo: ''
  }
];
