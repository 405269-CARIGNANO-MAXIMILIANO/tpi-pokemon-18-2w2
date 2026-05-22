# Feature: lobby

Landing screen. Lets a player create a new game or join an existing one by entering a game ID.

## Folder structure

```
lobby/
  components/         # Presentational components (join-form, game-code-display)
  pages/
    lobby-page/       # Route entry — smart container
  data-access/
    services/         # LobbyService — POST /api/v1/games, GET /api/v1/games/:id
  domain/
    models/           # LobbyGame, CreateGameRequest, JoinGameRequest
```

## Rules

- No game logic here. The lobby only creates or joins a match and then navigates to `/game/:id`.
- `LobbyService` calls the REST API only — no WebSocket connections here.
- After a successful create/join, navigate programmatically using Angular Router.

## Key routes

| Path | Page | Description |
|------|------|-------------|
| `/` | `LobbyPage` | Default — create or join a game |
