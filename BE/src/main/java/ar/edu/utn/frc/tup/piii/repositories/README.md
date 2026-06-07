# Repositories

Data access layer using Spring Data JPA.

## Rules

- Extend `JpaRepository<Entity, Long>`.
- Use Spring Data method naming for simple queries.
- Use `@Query` with JPQL (not native SQL) for complex queries.
- Never return entities directly from controllers — always map to DTOs in the service layer.

## Files to create

| Interface | Responsibility |
|---|---|
| `GameRepository` | Persist and load match state |
| `DeckRepository` | Persist and load playerEntity decks |
| `CardRepository` | Query cached card data from pokemontcg.io |
| `PlayerRepository` | Persist and load playerEntity data |
| `GameLogRepository` | Persist the immutable action log (append-only, never update entries) |
