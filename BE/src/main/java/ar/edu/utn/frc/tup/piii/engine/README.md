# Engine

The Game Engine is the core of the application. It contains all game logic and is completely isolated from the transport layer (REST/WebSocket).

The `GameEngine` class is the **Facade** — the only entry point. Services call `GameEngine`, never the individual components directly.

## Components

| Class | Responsibility |
|---|---|
| `GameEngine` | Facade — coordinates all components and exposes a clean internal API |
| `RuleValidator` | Validates whether a game action is legal according to the official rules |
| `DamageCalculator` | Calculates damage (base + weakness + resistance + active modifiers) |
| `StatusEffectManager` | Applies, resolves, and clears special conditions (Asleep, Confused, Burned, Paralyzed, Poisoned) |
| `VictoryConditionChecker` | Detects win and loss conditions after each action |
| `TurnManager` | Controls turn phases and transitions (DRAW → MAIN → ATTACK → BETWEEN_TURNS) |

## Subpackages

- `state/` — State pattern for game states and turn phases
- `strategy/` — Strategy pattern for Trainer card effects and attack effects
- `chain/` — Chain of Responsibility for the 7-step attack pipeline
- `observer/` — Observer pattern for game event notifications via WebSocket

## Rules

- The Game Engine must never call `pokemontcg.io` directly.
- The Game Engine must never depend on Spring MVC or WebSocket transport classes.
- Each component must be independently testable (inject mocks in unit tests).
- All components are `@Service` and injected into `GameEngine` via constructor.
