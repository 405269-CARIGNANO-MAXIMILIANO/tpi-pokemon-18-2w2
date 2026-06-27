import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';
import { MainLayoutComponent } from './layouts/main-layout.component';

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
    path: '',
    component: MainLayoutComponent,
    canActivate: [authGuard],
    children: [
      {
        path: 'lobby',
        loadComponent: () =>
          import('./pages/lobby/lobby.page').then(m => m.LobbyPage)
      },
      {
        path: 'player',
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
        path:'battle-mode',
        loadComponent: () =>
          import('./pages/battle-mode/battle-mode.page').then(m => m.BattleModePage)
      },
      {
        path: 'battle',
        loadComponent: () =>
          import('./pages/battle-mode/battle-mode.page').then(m => m.BattleModePage)
      },
      {
        path: 'battle/:id',
        loadComponent: () =>
          import('./pages/game/game.page').then(m => m.GamePage)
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
      },
      {
        path: 'trades',
        loadComponent: () =>
          import('./pages/trades/trades.page').then(m => m.TradesPage)
      },
      {
        path: 'packs',
        loadComponent: () =>
          import('./pages/packs/packs.page').then(m => m.PacksPage)
      },
      {
        path: 'missions',
        loadComponent: () =>
          import('./pages/missions/missions.page').then(m => m.MissionsPage)
      }
    ]
  },
  {
    path: '**',
    redirectTo: ''
  }
];
