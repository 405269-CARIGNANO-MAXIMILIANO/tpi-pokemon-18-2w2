# Controllers

REST and WebSocket controllers. They receive requests, delegate to services, and return responses.

## Rules

- No business logic here. If you write an `if/else` about game rules, move it to a Service or the GameEngine.
- Use `@Valid` on all request bodies that require validation.
- Return meaningful HTTP status codes.
- Never call repositories directly from controllers.
- Never call the GameEngine directly — always go through a Service.

## Files to create

| Class | Responsibility |
|---|---|
| `GameController` | Create match, join match, execute game actions (attack, play card, attach energy, retreat, end turn) |
| `DeckController` | Create, edit, delete, list decks per playerEntity |
| `CardController` | Search cards from local cache (filtered by set xy1) |
| `PlayerController` | Player registration and profile |
| `GameWebSocketHandler` | WebSocket handler — receives game events and pushes state updates to both clients |
