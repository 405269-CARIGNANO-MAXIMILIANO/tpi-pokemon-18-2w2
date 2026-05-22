# Feature: deck-builder

Create and manage 60-card decks. Enforces official Pokémon TCG deck rules in the UI (client-side hints only — real validation is in `DeckService` on the BE).

## Folder structure

```
deck-builder/
  components/                   # Presentational components (card-search, deck-slot, deck-summary, rule-hints)
  pages/
    deck-list-page/             # Shows all decks for the current player
    deck-editor-page/           # Create or edit a single deck
  data-access/
    services/                   # DeckService — CRUD /api/v1/decks
                                # CardSearchService — GET /api/v1/cards?search=&set=xy1
  domain/
    models/                     # DeckDto, DeckCardDto, CardDto, DeckValidationResult
```

## Rules

- Show live rule hints (card count, max 4 copies, 1 ACE SPEC, Basic Pokémon present) but never block the save on the FE — let the BE return the validation error.
- Card search always filters by set `xy1` (the restricted set for this TPI).
- Use `computed()` to derive live deck stats (total cards, energy count, Pokémon count, trainer count).

## Key routes

| Path | Page | Description |
|------|------|-------------|
| `/decks` | `DeckListPage` | All decks for the player |
| `/decks/new` | `DeckEditorPage` | Create a new deck |
| `/decks/:id/edit` | `DeckEditorPage` | Edit an existing deck |
