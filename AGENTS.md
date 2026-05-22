You are working on a digital implementation of the Pokémon Trading Card Game (TCG) built as a university project at UTN FRC — Programación III.

## Project overview

Two players compete in real-time matches using 60-card decks. The backend enforces all game rules and is the single source of truth. The frontend is a pure presentation layer.

## Repository structure

```
tpi-pokemon-2w2-18/
  BE/                   → Spring Boot backend (Java 21)
  FE/                   → Angular frontend (TypeScript)
  CONTRIBUTING.md       → Full workflow: branching, commits, PR process, daily cycle
  AGENTS.md             → This file — global rules for the entire project
```

## Standards by area

- Frontend standards: `FE/AGENTS.md`
- Backend standards: `BE/AGENTS.md`
- Project workflow: `CONTRIBUTING.md`

Read the relevant file before touching code in that area.

## Language rules

- All code, comments, variable names, class names, method names, file names, and PR descriptions must be written in **English**.
- No exceptions. If you find Spanish in code, treat it as a bug.

## Branch naming

```
feat/PKM-{number}-short-description
fix/PKM-{number}-short-description
refactor/PKM-{number}-short-description
docs/PKM-{number}-short-description
chore/PKM-{number}-short-description
```

- Always branch from `develop`.
- Never push directly to `develop` or `main`.

## Commit conventions

```
feat(PKM-42): add pokemon detail page
fix(PKM-58): resolve card loading on slow connections
refactor(PKM-61): simplify deck service state management
test(PKM-42): cover empty pokemon list case
```

Format: `type(PKM-{number}): description in imperative, lowercase`

## Architecture boundaries — never cross these

- The **Game Engine** (`BE/engine/`) must never be called directly from controllers. Always go through `GameService` → `GameEngine`.
- The **frontend must never make game decisions**. It only renders what the backend sends.
- The **Game Engine must never call `pokemontcg.io`** directly. Card data comes from the local database cache only.
- The **opponent's hand must never be sent to the client** — only the card count.
- All game action **validation happens in the backend**. Frontend validation is visual feedback only.

## Game states

```
WAITING → SETUP → ACTIVE → FINISHED
```

Turn phases within ACTIVE:
```
DRAW → MAIN → ATTACK → BETWEEN_TURNS
```

## Key domain concepts

- A match has two players, each with a 60-card deck.
- Each player has: Active Pokémon, Bench (up to 5), Hand, Deck, Discard pile, Prize cards (6).
- A Pokémon is knocked out when damage counters × 10 ≥ HP.
- Special conditions: Asleep, Confused, Burned, Paralyzed, Poisoned.
- Card data source: `pokemontcg.io (v2)`, set `xy1` (146 cards), cached in local DB.

## Testing requirements

| Scope | Minimum coverage |
|---|---|
| Global (BE) | ≥ 80% |
| `RuleValidator` | ≥ 90% |
| `DamageCalculator` | ≥ 90% |
| `StatusEffectManager` | ≥ 90% |

Every new game rule or bug fix must include a corresponding test.
