# Entities

JPA domain models — they represent database tables.

## Rules

- Never expose entities directly via REST. Always map to DTOs before returning from a service.
- Do not use `@Data` on entities with bidirectional relationships — use `@Getter` + `@Setter` + `@EqualsAndHashCode(of = "id")` to avoid infinite loops.
- Always define `@NoArgsConstructor` (required by JPA) and `@AllArgsConstructor`.

## Files to create

| Class | Responsibility |
|---|---|
| `Player` | A registered playerEntity with username and game history |
| `Deck` | A 60-card deck belonging to a playerEntity |
| `DeckCard` | Join table between Deck and Card (with quantity per card) |
| `Card` | A card cached from pokemontcg.io (id, name, type, HP, attacks, weakness, resistance, etc.) |
| `Game` | A match between two players — stores current state and status |
| `GameLog` | Immutable log entry (turn, playerEntity, action type, result) — never update, only append |
