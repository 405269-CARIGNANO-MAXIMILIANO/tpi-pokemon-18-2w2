# shared/

Reusable UI and utilities with no business owner.

## Rule

A piece of code goes in `shared/` when it is used by more than one feature AND has no game-domain logic of its own. It must be generic enough that you could copy it into another Angular project and it would still make sense.

If it knows about "Pokémon", "decks", or "game state", it does NOT belong here — it belongs inside the relevant feature.

---

## Subfolders

### `components/`

Generic presentational UI components. They know nothing about the app's domain.

```
components/
  card-display/      ← renders a Pokémon card image given a card object
  spinner/           ← loading indicator
  badge/             ← status badge (e.g. HP, type icon)
  modal/             ← generic modal shell
```

**Rules:**
- Props in via `input()`, events out via `output()`. No services injected.
- `ChangeDetectionStrategy.OnPush` always.
- If a component uses `inject(GameService)` or similar, it is NOT shared — move it to the feature.

---

### `directives/`

Custom Angular directives that apply visual or behavioral changes to elements.

```
directives/
  highlight-on-hover.directive.ts    ← example
```

**When to add here:** behavior that is attached to DOM elements and reused across features.

---

### `models/`

TypeScript interfaces and enums shared across two or more features.

```
models/
  card.model.ts         ← CardType, EnergyType
  api-error.model.ts    ← ApiError interface (maps to BE ErrorApi)
```

**Rules:**
- Interfaces only — no classes, no business methods.
- If a model is only used by one feature, put it in `features/<name>/domain/models/` instead.

---

### `pipes/`

Pure Angular pipes reused in templates across features.

```
pipes/
  card-type-label.pipe.ts    ← transforms 'POKEMON' → 'Pokémon'
  hp-color.pipe.ts           ← returns CSS class based on HP percentage
```

**Rules:**
- Pipes must be pure (`pure: true`, the default). No side effects.

---

### `ui/`

Design tokens, base styles, and layout helpers — NOT components.

```
ui/
  _variables.css     ← CSS custom properties (colors, spacing, font sizes)
  _typography.css    ← base heading and body styles
```

**When to add here:** values that multiple components reference but that are not themselves a component (colors, breakpoints, spacing scale).
