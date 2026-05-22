# Strategy Pattern

Implements the **Strategy** design pattern for card effects and attack effects.

Instead of using `instanceof` chains to decide what each card does, every card effect implements a common interface. The engine calls the interface method — it does not need to know which concrete implementation it is using.

## Trainer card effects (`trainer/`)

Each Trainer card subtype has its own strategy interface:

| Interface | When used |
|---|---|
| `ItemEffectStrategy` | Item cards — played unlimited times per turn, immediate effect |
| `SupporterEffectStrategy` | Supporter cards — 1 per turn, immediate effect |
| `StadiumEffectStrategy` | Stadium cards — 1 per turn, stays in play, shared zone |
| `ToolEffectStrategy` | Pokemon Tool cards — attached to a Pokemon, max 1 per Pokemon |

## Attack effects (`attack/`)

| Interface | When used |
|---|---|
| `AttackEffectStrategy` | Each attack's specific effect (damage to bench, healing, energy discard, etc.) |

## How to implement

1. Create a new class implementing the relevant strategy interface.
2. Implement the `execute(context)` method with the card's specific logic.
3. Register the strategy mapped to the card ID from `pokemontcg.io`.

Example:
```java
public class PotionItemEffect implements ItemEffectStrategy {
    @Override
    public void execute(GameContext context) {
        // heal 30 damage from target Pokemon
    }
}
```

Never use `if (card.getName().equals("Potion"))` in the engine. Use the strategy.
