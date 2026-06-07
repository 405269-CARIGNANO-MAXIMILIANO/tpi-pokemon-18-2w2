# Observer Pattern

Implements the **Observer** design pattern for game event notifications.

When a relevant game event occurs (knockout, prize card taken, special condition applied, turn ended), the engine publishes an event. WebSocket handlers subscribe to these events and push updates to both clients.

This decouples the Game Engine from the WebSocket transport layer — the engine never directly sends WebSocket messages.

## Events (`events/`)

| Event | When published |
|---|---|
| `KnockoutEvent` | A Pokemon's damage counters × 10 >= its HP |
| `PrizeCardTakenEvent` | A playerEntity takes one or more prize cards |
| `SpecialConditionAppliedEvent` | A special condition is applied to a Pokemon (Asleep, Confused, etc.) |
| `TurnEndedEvent` | The active playerEntity's turn ends |
| `GameFinishedEvent` | A victory condition is detected and the match ends |

## Interfaces

| Interface | Responsibility |
|---|---|
| `GameEventPublisher` | Publishes game events — implemented by the engine |
| `GameEventListener` | Receives game events — implemented by WebSocket handlers |

## How to implement

Use Spring's `ApplicationEventPublisher` for the publisher and `@EventListener` for listeners. This keeps the engine decoupled from the WebSocket infrastructure.

```java
// In GameEngine (publisher):
applicationEventPublisher.publishEvent(new KnockoutEvent(knockedOutPokemon, owner));

// In WebSocket handler (listener):
@EventListener
public void onKnockout(KnockoutEvent event) {
    // send WebSocket message to both clients
}
```
