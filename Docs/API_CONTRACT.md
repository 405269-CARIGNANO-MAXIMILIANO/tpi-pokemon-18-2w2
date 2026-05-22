# API Contract — Process and Conventions

> Backend and frontend agree on the contract BEFORE writing any implementation code.
> This document defines how that process works and the conventions every endpoint must follow.

---

## The Rule

**No endpoint gets implemented until its contract is documented in Swagger and both sides have agreed.**

If you start implementing before agreeing: you will waste hours. This rule exists because we learned from experience, not theory.

---

## Contract-first process

1. The developer picking up an API task opens the Swagger file (`openapi.yaml` or the Swagger UI)
2. Drafts the endpoint: path, method, request body, response body, error codes
3. Posts the draft in the team channel / Jira ticket and tags the frontend developer who will consume it
4. Frontend developer reviews and confirms (or requests changes) within 24 hours
5. Both sides implement against the agreed contract independently
6. PR is not approved if the implementation diverges from the agreed contract

---

## REST conventions

### Paths

```
Base: /api/v1

Collections:   plural nouns      → /api/v1/games
Single item:   {id} path param   → /api/v1/games/{gameId}
Sub-resources: nested noun       → /api/v1/games/{gameId}/actions
               
No verbs in paths. Use HTTP method + action body instead.
```

### Methods

| Intention | Method | Example |
|-----------|--------|---------|
| Read a resource | `GET` | `GET /api/v1/games/{gameId}` |
| Create a resource | `POST` | `POST /api/v1/games` |
| Perform an action | `POST` | `POST /api/v1/games/{gameId}/actions` |
| Replace a resource | `PUT` | `PUT /api/v1/decks/{deckId}` |
| Partial update | `PATCH` | `PATCH /api/v1/decks/{deckId}/cards` |
| Delete a resource | `DELETE` | `DELETE /api/v1/decks/{deckId}` |

### Game actions

All player actions in a game session use:

```
POST /api/v1/games/{gameId}/actions
```

With a discriminated body:

```json
{
  "type": "ATTACH_ENERGY",
  "payload": {
    "targetPokemonId": "uuid",
    "energyCardId": "uuid"
  }
}
```

Action types: `DRAW_CARD`, `PLAY_BASIC`, `EVOLVE`, `ATTACH_ENERGY`, `PLAY_TRAINER`,
`RETREAT`, `USE_ABILITY`, `ATTACK`, `PASS_TURN`

---

## Request / Response shapes

### Success response

```json
{
  "data": { ... },
  "meta": {
    "timestamp": "2026-05-16T14:32:00Z"
  }
}
```

### Paginated list response

```json
{
  "data": [ ... ],
  "meta": {
    "timestamp": "2026-05-16T14:32:00Z",
    "page": 0,
    "size": 20,
    "totalElements": 146,
    "totalPages": 8
  }
}
```

### Error response

```json
{
  "error": "ERROR_CODE",
  "message": "Human-readable description",
  "timestamp": "2026-05-16T14:32:00Z"
}
```

See `ERROR_HANDLING_CONTRACT.md` for all valid error codes and their HTTP status.

---

## WebSocket topics

```
Broker prefix:     /topic           (broadcast — all subscribers)
User prefix:       /user/queue      (private — specific user)
App destination:   /app             (client → server)

Game events (server → client, broadcast to game participants):
  /topic/game/{gameId}/state          ← full game state after any action
  /topic/game/{gameId}/action-result  ← result of the last action

Private events (server → client, only to the intended player):
  /user/queue/errors                  ← action errors
  /user/queue/notifications           ← personal notifications (e.g. mulligan prompt)

Client → server:
  /app/game/{gameId}/action           ← send a game action
```

### State update payload

After any game action, the backend broadcasts the full game state to `/topic/game/{gameId}/state`.

The frontend **replaces** its local state with the received state — it never patches it.

```json
{
  "gameId": "uuid",
  "status": "ACTIVE",
  "currentTurn": {
    "playerId": "uuid",
    "phase": "MAIN",
    "flags": {
      "energyAttachedThisTurn": false,
      "hasRetreatedThisTurn": false,
      "supporterPlayedThisTurn": false,
      "stadiumPlayedThisTurn": false,
      "isFirstTurn": false
    }
  },
  "players": {
    "self": {
      "activePokemon": { ... },
      "bench": [ ... ],
      "hand": [ ... ],
      "deckSize": 42,
      "prizeCardsRemaining": 4,
      "discardPile": [ ... ]
    },
    "opponent": {
      "activePokemon": { ... },
      "bench": [ ... ],
      "handSize": 5,
      "deckSize": 38,
      "prizeCardsRemaining": 6,
      "discardPile": [ ... ]
    }
  }
}
```

**Security rules enforced by the backend:**
- `players.opponent.hand` does not exist — only `handSize` (a count)
- `players.opponent.deckSize` is a count — no card details
- Prize card contents are never sent until taken

---

## Swagger setup

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI spec: `http://localhost:8080/v3/api-docs`
- All endpoints must have:
  - `@Operation(summary = "...")` with a one-line description
  - `@ApiResponse` for each possible HTTP status
  - Request/response body schemas with field descriptions

Swagger is the contract. If the Swagger doc and the implementation differ, the implementation is wrong.
