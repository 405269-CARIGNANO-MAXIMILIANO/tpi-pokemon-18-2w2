import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./features/landing/pages/landing/landing.page').then(m => m.LandingPage)
  },
  {
    path: 'lobby',
    loadComponent: () =>
      import('./features/lobby/pages/lobby/lobby.page').then(m => m.LobbyPage)
  },
  {
    path: 'register',
    loadComponent: () =>
      import('./features/player/pages/registration/registration.page').then(m => m.RegistrationPage)
  },
  {
    path: 'player/:id',
    loadComponent: () =>
      import('./features/player/pages/profile/profile.page').then(m => m.ProfilePage)
  },
  {
    path: 'decks',
    loadComponent: () =>
      import('./features/deck-builder/pages/deck-list/deck-list.page').then(m => m.DeckListPage)
  },
  {
    path: 'decks/new',
    loadComponent: () =>
      import('./features/deck-builder/pages/deck-editor/deck-editor.page').then(m => m.DeckEditorPage)
  },
  {
    path: 'decks/:id/edit',
    loadComponent: () =>
      import('./features/deck-builder/pages/deck-editor/deck-editor.page').then(m => m.DeckEditorPage)
  },
  {
    path: 'game/:id',
    loadComponent: () =>
      import('./features/game/pages/game/game.page').then(m => m.GamePage)
  },
  {
    path: 'pokedex',
    loadComponent: () =>
      import('./features/pokedex/pages/pokedex/pokedex.page').then(m => m.PokedexPage)
  },
  {
    path: '**',
    redirectTo: ''
  }
];
