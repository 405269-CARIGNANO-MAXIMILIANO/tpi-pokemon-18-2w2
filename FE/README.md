# FE — Pokémon TCG Frontend

Angular 20+ single-page application for the Pokémon TCG TPI.

## Tech stack

| Technology | Version | Role |
|---|---|---|
| Angular | 20+ | SPA framework |
| TypeScript | 5.x | Language |
| Angular Signals | built-in | State management |
| RxJS | 7.x | Async / WebSocket streams |
| Angular Router | built-in | Lazy-loaded routes |
| Karma + Jasmine | built-in | Unit tests |

## Architecture: feature-driven

```text
src/app/
  core/
    constants/          — API base URL, game constants
    guards/             — Route guards (e.g., player-exists.guard.ts)
    interceptors/       — HTTP interceptors (error handling)
    services/           — Global singletons (WebSocket connection)
  shared/
    components/         — Generic UI components (card-display, spinner, button)
    directives/         — Custom directives
    models/             — Shared TypeScript interfaces
    pipes/              — Shared pipes
    ui/                 — Base style tokens / layout helpers
  features/
    lobby/              — Home: create / join a game
    game/               — Active match board, hand, and action panel
    deck-builder/       — Create and manage 60-card decks
    player/             — Registration and player profile
  app.config.ts
  app.routes.ts         — Lazy-loaded entry routes only
```

**Rule of thumb**: code that belongs to one domain → inside that feature. Generic and reusable → `shared`. Global infrastructure → `core`.

## Feature map

| Feature | Routes | README |
|---|---|---|
| `lobby` | `/` | [features/lobby/README.md](src/app/features/lobby/README.md) |
| `game` | `/game/:id` | [features/game/README.md](src/app/features/game/README.md) |
| `deck-builder` | `/decks`, `/decks/new`, `/decks/:id/edit` | [features/deck-builder/README.md](src/app/features/deck-builder/README.md) |
| `player` | `/register`, `/player/:id` | [features/player/README.md](src/app/features/player/README.md) |

## Internal structure per feature

Every feature follows the same layout:

```text
feature-name/
  components/         — Presentational (dumb) components — input()/output() only
  pages/              — Smart containers — own services and router navigation
    feature-page/
  data-access/
    services/         — HTTP + WebSocket calls for this feature
  domain/
    models/           — TypeScript interfaces and enums
  README.md           — What goes here and feature-specific rules
```

## Component rules (see AGENTS.md for full list)

- `ChangeDetectionStrategy.OnPush` on every component
- Signals for local state — `signal()`, `computed()`, `effect()`
- `input()` / `output()` functions — no `@Input` / `@Output` decorators
- Native control flow: `@if`, `@for`, `@switch` — no structural directives
- Standalone components only — no `NgModule`

## API base URL

```
http://localhost:8080/api/v1
```

Configure via `core/constants/api.ts`. The BE runs on port `8080` by default.

## Development server

```bash
ng serve
```

Navigate to `http://localhost:4200/`. Hot reload is enabled.

## Running unit tests

```bash
ng test
```
