# Domain Glossary — Pokémon TCG (XY1)

This glossary exists because most of the codebase is named after game concepts. If you do not know what an "active Pokémon" or a "prize card" is, the class and method names will feel arbitrary. Read this once before touching game code.

> Scope: the rules relevant to this TPI. We use the **XY1 (Kalos Starter Set)** card pool only.

---

## The board

```
         ┌──────────────────────────────────────────┐
         │  OPPONENT                                │
         │  Prize cards (6)    Deck    Discard pile │
         │  Bench (up to 5 Pokémon)                 │
         │  [ Active Pokémon ]                      │
         ├──────────────────────────────────────────┤
         │  [ Active Pokémon ]                      │
         │  Bench (up to 5 Pokémon)                 │
         │  Prize cards (6)    Deck    Discard pile │
         │  YOU                                     │
         └──────────────────────────────────────────┘
```

---

## Core concepts

| Term | Definition |
|------|-----------|
| **Active Pokémon** | The single Pokémon in battle position. It is the only one that can attack and can be attacked directly. Each player has exactly one at all times (unless they have none left, which ends the game). |
| **Bench** | Up to 5 additional Pokémon waiting to be called into the active position. Bench Pokémon cannot attack or be attacked directly (unless a card effect says otherwise). |
| **Deck** | 60 cards face-down. Players draw from the top. If a player cannot draw at the start of their turn, they lose immediately. |
| **Hand** | Cards in a player's hand — private, not visible to the opponent. |
| **Discard pile** | Face-up pile of used/knocked out cards. Some Trainer cards can retrieve cards from here. |
| **Prize cards** | 6 cards placed face-down at the start of the game. When you knock out an opponent's Pokémon, you take 1 prize card into your hand (2 for EX/GX Pokémon). First player to take all 6 wins. |

---

## Card types

| Type | Description |
|------|-------------|
| **Pokémon card** | The main fighters. Has HP, attacks, maybe weakness/resistance/retreat cost. |
| **Basic Pokémon** | Can be played directly from hand to the bench. Required to start a match. |
| **Stage 1 / Stage 2** | Evolutions. Placed on top of the correct Basic (Stage 1) or Stage 1 (Stage 2). Cannot evolve the turn the Pokémon was played. |
| **Trainer card** | Non-Pokémon action cards. Four subtypes: Item, Supporter, Stadium, Tool. |
| **Item** | Trainer subtype. Can play multiple per turn. Takes immediate effect and goes to the discard pile. |
| **Supporter** | Trainer subtype. **Only one per turn.** Powerful effects. Goes to discard pile after use. |
| **Stadium** | Trainer subtype. Placed in a shared stadium zone. Stays in play until replaced by another Stadium or discarded by an effect. |
| **Tool** | Trainer subtype. Attached to a Pokémon (one Tool per Pokémon). Stays until the Pokémon is discarded. |
| **Energy card** | Required to use attacks. Basic Energy (Fire, Water, Grass, etc.) or Special Energy (counts as multiple types or has extra effects). |
| **ACE SPEC** | A very powerful card with the rule: **a player may have at most 1 ACE SPEC card in their deck**. `DeckService` enforces this. |

---

## Turn structure

Each turn has four sequential phases. `TurnPhase` (State pattern) models this:

| Phase | What happens |
|-------|-------------|
| **Draw phase** | The active player draws 1 card from their deck. If the deck is empty, they lose. |
| **Main phase** | Play Trainer cards, attach 1 energy, evolve Pokémon, retreat, use Abilities. Any number of actions in any order (except: only 1 Supporter, only 1 energy attach, no attacking yet). |
| **Attack phase** | The active player declares 1 attack (optional). Resolves damage, apply effects. Turn ends after the attack regardless. |
| **Between-turns phase** | Apply end-of-turn effects: poison damage, burn flip, check for KO, switch active player. |

---

## Attack resolution

The Chain of Responsibility (`engine/chain/`) processes an attack through 7 ordered handlers:

1. **Energy validation** — does the active Pokémon have enough attached energy to use the chosen attack?
2. **Confusion check** — if the attacker is Confused, flip a coin. Tails: deal 30 damage to itself, end attack.
3. **Selection** — lock in the chosen attack.
4. **Pre-attack effects** — abilities or Trainer effects that trigger before damage.
5. **Modifier calculation** — apply weakness (×2) and resistance (−30).
6. **Damage application** — place damage counters on the defending Pokémon.
7. **Post-damage effects** — apply the attack's secondary effects (special conditions, discard, heal, etc.).

---

## Special conditions

Applied to the **active** Pokémon. At most one special condition at a time (except Burned + one other).

| Condition | Effect |
|-----------|--------|
| **Poisoned** | Take 10 damage between turns. |
| **Burned** | Take 20 damage between turns. The player then flips a coin — heads removes the condition. |
| **Asleep** | Cannot attack or retreat. Flip a coin between turns — heads wakes up. |
| **Confused** | When attacking, flip a coin — tails: deal 30 to itself instead of attacking. |
| **Paralyzed** | Cannot attack or retreat for 1 turn. Automatically removed at the end of the next turn. |

`StatusEffectManager` processes them in this order: Poisoned → Burned → Asleep → Paralyzed.

---

## Combat math

| Concept | Formula |
|---------|---------|
| **Weakness** | Base damage × 2 |
| **Resistance** | Base damage − 30 (minimum 0) |
| **Final damage** | `(base + modifiers) × weakness − resistance` |
| **KO** | Defending Pokémon's HP ≤ total damage counters |

---

## Victory conditions

A player wins immediately when ANY of these is true:

1. They take their last prize card (all 6 taken).
2. The opponent cannot place an active Pokémon (no Pokémon left in play).
3. The opponent cannot draw a card at the start of their turn (deck empty).

`VictoryConditionChecker` evaluates these after every action.

---

## Deck rules

Enforced by `DeckService` (BE). These are official Pokémon TCG rules:

- Exactly 60 cards.
- Maximum 4 copies of any card with the same name (except Basic Energy).
- Maximum 1 ACE SPEC card.
- At least 1 Basic Pokémon.
- Cards must belong to the **XY1** set.

---

## Retreat

A player can retreat their active Pokémon once per turn during the main phase. They discard energy cards equal to the Pokémon's **retreat cost** (printed on the card) and swap it with a Pokémon from the bench.

---

## Terms used in code

| Code name | Game meaning |
|-----------|-------------|
| `activeCard` | The Pokémon currently in the active position |
| `benchCards` | List of Pokémon on the bench (max 5) |
| `prizeCards` | The 6 face-down prize cards for that player |
| `discardPile` | The discard pile |
| `hand` | Cards in hand |
| `deckCards` | Remaining cards in the deck |
| `damageCounters` | Total damage placed on a Pokémon (10 per counter) |
| `specialCondition` | Current special condition or `null` |
| `energyAttached` | List of energy cards attached to a Pokémon |
