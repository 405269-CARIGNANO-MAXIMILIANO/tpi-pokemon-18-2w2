# Feature: player

Player registration and profile. Entry point when a user has no account.

## Folder structure

```
player/
  components/             # Presentational components (registration-form, profile-card, match-history-list)
  pages/
    registration-page/    # Create a new player account
    profile-page/         # View player stats and match history
  data-access/
    services/             # PlayerService — POST /api/v1/players, GET /api/v1/players/:id
  domain/
    models/               # PlayerDto, PlayerRequest, MatchHistoryEntry
```

## Rules

- Registration only requires a username (no password/auth in scope for this TPI).
- After successful registration, store the player ID in `localStorage` and redirect to lobby.
- Profile page is read-only — shows stats and past matches.

## Key routes

| Path | Page | Description |
|------|------|-------------|
| `/register` | `RegistrationPage` | New player sign-up |
| `/player/:id` | `ProfilePage` | Player profile and match history |
