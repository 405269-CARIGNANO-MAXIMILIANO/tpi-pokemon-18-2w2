# State Pattern

Implements the **State** design pattern for game states and turn phases.

Instead of managing state with `if/else` or `switch` chains, each state is an object that knows what actions are valid and how to transition to the next state.

## Game states (`game/`)

Represent the lifecycle of a match:

| State | Description |
|---|---|
| `WaitingState` | Waiting for a second playerEntity to join |
| `SetupState` | Board preparation (mulligan, initial placement, prize cards) |
| `ActiveState` | Match in progress — delegates to turn phases |
| `FinishedState` | Match ended with a determined winner |

All implement the `GameState` interface.

## Turn phases (`turn/`)

Represent the phases within an `ACTIVE` match turn:

| Phase | Description |
|---|---|
| `DrawPhase` | Player draws 1 card. If deck is empty, playerEntity loses. |
| `MainPhase` | Optional actions: place Basic Pokemon, evolve, attach energy, play Trainer cards, retreat, use Abilities |
| `AttackPhase` | Player attacks with Active Pokemon. Ends the turn automatically. Not available on the first playerEntity's first turn. |
| `BetweenTurnsPhase` | Process special conditions (Poisoned → Burned → Asleep → Paralyzed), check knockouts, switch turn |

All implement the `TurnPhase` interface.

## How to implement

Each state class should implement the corresponding interface and define:
- Which actions are valid in this state
- How to transition to the next state
- What to do when entering/exiting the state
