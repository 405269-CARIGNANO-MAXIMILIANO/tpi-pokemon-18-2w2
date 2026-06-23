import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () =>
      import('./pages/landing/landing.page').then(m => m.LandingPage)
  },
  {
    path: 'login',
    loadComponent: () =>

      import('./pages/login/login.page').then(m => m.LoginPage)

  },
  {
    path: 'register',
    loadComponent: () =>
      import('./pages/registration/registration.page').then(m => m.RegistrationPage)
  },
  {
    path: 'lobby',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./pages/lobby/lobby.page').then(m => m.LobbyPage)
  },
  {
    path: 'player/:id',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./pages/profile/profile.page').then(m => m.ProfilePage)
  },
  {
    path: 'decks',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./pages/deck-list/deck-list.page').then(m => m.DeckListPage)
  },
  {
    path: 'decks/new',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./pages/deck-editor/deck-editor.page').then(m => m.DeckEditorPage)
  },
  {
    path: 'decks/:id/edit',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./pages/deck-editor/deck-editor.page').then(m => m.DeckEditorPage)
  },
  {
    path: 'game/:id',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./pages/game/game.page').then(m => m.GamePage)
  },
  {
    path: 'pokedex',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./pages/pokedex/pokedex.page').then(m => m.PokedexPage)
  },
  {
    path: '**',
    redirectTo: ''
  }
];
