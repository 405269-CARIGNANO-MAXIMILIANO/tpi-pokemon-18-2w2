# core/

Global, singleton infrastructure — things that exist once for the entire app.

## Rule

If code belongs to ONE feature, put it inside that feature. If it is global infrastructure with no business owner, it goes here.

---

## Subfolders

### `constants/`

Application-wide constants. Values that never change at runtime.

```
constants/
  api.ts    ← API_BASE_URL, API_ENDPOINTS, WS_BASE_URL
```

**When to add here:** a URL, a route path, a timeout value, a fixed configuration you use in more than one feature.

**Do NOT add here:** values that depend on user input or state.

---

### `guards/`

Route guards — they decide if a navigation is allowed before the route activates.

```
guards/
  player-exists.guard.ts    ← redirects to /register if no playerId in localStorage
  game-active.guard.ts      ← redirects to / if the game is not in an active state
```

**When to add here:** logic that protects a route (`CanActivate`, `CanDeactivate`).

**Do NOT add here:** business logic. A guard checks a condition and redirects, nothing more.

```ts
// minimal guard pattern
export const playerExistsGuard: CanActivateFn = () => {
  const playerId = localStorage.getItem('playerId');
  return playerId ? true : inject(Router).createUrlTree(['/register']);
};
```

---

### `interceptors/`

HTTP interceptors — they run on every outgoing request or incoming response.

```
interceptors/
  error.interceptor.ts     ← catches BE errors and maps them to user-friendly messages
```

**When to add here:** cross-cutting HTTP concerns (auth headers, error mapping, loading indicators).

**Do NOT add here:** feature-specific error handling — handle that inside the feature service.

---

### `services/`

Singleton services that no single feature owns.

```
services/
  websocket.service.ts     ← manages the single STOMP/WebSocket connection
```

**When to add here:** a service used by 2 or more features that is NOT specific to any one of them.

**Do NOT add here:** services that belong to one feature — those live in `features/<name>/data-access/services/`.
