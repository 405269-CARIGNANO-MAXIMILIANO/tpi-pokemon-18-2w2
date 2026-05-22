# Chain of Responsibility Pattern

Implements the **Chain of Responsibility** design pattern for the 7-step attack resolution pipeline defined in RF-01c.

Each step is a handler. If a step fails or blocks the attack (e.g. confusion coin flip fails), the chain stops and the attack does not proceed.

## Attack resolution pipeline

| Order | Handler | What it does |
|---|---|---|
| 1 | `EnergyValidationHandler` | Verifies the Active Pokemon has the required Energy for this attack |
| 2 | `ConfusionCheckHandler` | If the attacker is Confused: flip coin — tails = attack fails, attacker takes 3 damage counters |
| 3 | `SelectionHandler` | Resolves any choices the attack requires (choose target, etc.) |
| 4 | `PreAttackHandler` | Executes pre-attack requirements (coin flips stated on the card, etc.) |
| 5 | `ModifierHandler` | Applies effects that may modify or cancel the attack (from opponent's previous turn effects) |
| 6 | `DamageApplicationHandler` | Calculates and applies final damage via DamageCalculator |
| 7 | `PostDamageHandler` | Applies post-damage effects: special conditions, Energy discards, Bench damage, healing |

## How to implement

- `AttackHandler` is the abstract base class. Each handler has a reference to the next handler in the chain.
- Each handler calls `next.handle(context)` to pass execution to the next step, or stops the chain by not calling it.

```java
public class EnergyValidationHandler extends AttackHandler {
    @Override
    public void handle(AttackContext context) {
        if (!hasRequiredEnergy(context)) {
            throw new InvalidMoveException("Not enough energy to use this attack");
        }
        next.handle(context); // pass to next handler
    }
}
```
