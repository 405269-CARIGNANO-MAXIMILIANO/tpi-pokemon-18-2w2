# Feature: game

The active match screen. Renders the game board and handles all in-match player interactions.

## Folder structure

```
game/
  components/             # Presentational components (board, hand, bench, actions-panel, action-log, prize-cards)
  pages/
    game-page/            # Route entry — smart container; connects WebSocket and dispatches actions
  data-access/
    services/             # GameService — REST (POST /api/v1/games/:id/actions)
                          # GameWebSocketService — subscribes to /topic/game/:id
  domain/
    models/               # GameStateDto, PlayerStateDto, CardDto, ActionRequest, ActionType
```

## Rules

- `GamePage` is the ONLY component that subscribes to the WebSocket. It receives `GameStateDto` and passes data down via `input()`.
- Child components (board, hand, actions-panel) are PURELY presentational — they receive data via `input()` and emit events via `output()`.
- **NEVER** make game decisions on the frontend. Validate only for UI feedback (e.g., disable attack button if no energy). The real validation lives in the BE `RuleValidator`.
- The opponent's hand is shown as face-down cards only — never render the opponent's actual cards.
- Use signals for local state (selected card, active panel).

## Key routes

| Path | Page | Description |
|------|------|-------------|
| `/game/:id` | `GamePage` | Active match for the given game ID |

## WebSocket topics (from API contract)

| Topic | Direction | Payload |
|-------|-----------|---------|
| `/topic/game/:id` | Subscribe (receive) | `GameStateDto` — full board state after every action |
| `/app/game/:id/action` | Send | `ActionRequest` — attack, play-card, attach-energy, retreat, end-turn |
