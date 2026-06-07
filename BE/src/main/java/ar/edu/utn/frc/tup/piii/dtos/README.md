# DTOs

Data Transfer Objects — what controllers send and receive. Always map between entity <-> DTO using ModelMapper.

## Rules

- Never expose JPA entities via REST. Use DTOs.
- Name DTOs clearly: `GameStateDto`, `AttackRequestDto`, `DeckResponseDto`.
- Use Jakarta Bean Validation annotations for input validation (`@NotNull`, `@NotBlank`, etc.).
- Do NOT validate game rules in DTOs — that is the RuleValidator's job.

## Subpackages

| Package | Contents |
|---|---|
| `game/` | `GameStateDto`, `AttackRequestDto`, `PlayCardRequestDto`, `AttachEnergyRequestDto` |
| `deck/` | `DeckRequestDto`, `DeckResponseDto`, `DeckCardDto` |
| `card/` | `CardDto`, `CardSearchRequestDto` |
| `playerEntity/` | `PlayerDto`, `PlayerRequestDto` |
| `common/` | `ErrorApi` (already exists) — shared error response shape |

## Security reminder

`GameStateDto` must NEVER include the opponent's hand cards — only the card count.
Deck order and prize card contents must remain hidden until the rules allow revealing them.
