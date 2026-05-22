# Services

Business logic and orchestration layer.

## Rules

- Services load data from repositories, call the GameEngine for game logic, and persist results.
- No SQL or JPQL in services — that belongs in repositories.
- No raw game rule logic in services — that belongs in the GameEngine.
- All services are `@Service` with constructor injection.

## Files to create

| Class | Responsibility |
|---|---|
| `GameService` | Orchestrates match lifecycle: create, join, execute actions, persist state after each action |
| `DeckService` | Deck CRUD with official rule validation (60 cards, max 4 copies, 1 ACE SPEC, at least 1 Basic Pokemon) |
| `CardService` | Fetch and cache cards from pokemontcg.io (v2), serve card data from local DB during matches |
| `PlayerService` | Player management |
