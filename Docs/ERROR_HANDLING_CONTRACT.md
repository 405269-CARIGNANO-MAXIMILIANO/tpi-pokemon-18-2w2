# Error Handling Contract

> This document defines how errors are represented, thrown, and communicated
> between backend and frontend. Everyone follows this — no improvisation.

---

## Principle

**Backend throws domain exceptions. The API layer catches them and returns a consistent JSON shape. The frontend never receives raw Java stack traces.**

---

## Backend — Exception hierarchy

```
RuntimeException
└── PokemonTcgException          ← base for all project exceptions
    ├── InvalidMoveException     ← illegal game action
    ├── DeckValidationException  ← deck construction rule violation
    ├── InsufficientEnergyException
    ├── GameNotFoundException
    ├── UnauthorizedActionException  ← right user, wrong action
    └── GameStateException       ← action invalid given current game state
```

All exceptions live in `com.pokemon.tcg.domain.exception`.

Each exception carries:
- A machine-readable `errorCode` (see table below)
- A human-readable `message`
- Optional metadata (e.g., which card caused the violation)

```java
public class InvalidMoveException extends PokemonTcgException {
    public InvalidMoveException(String errorCode, String message) {
        super(errorCode, message);
    }
}
```

---

## Error codes

| Code | Exception | HTTP status |
|------|-----------|-------------|
| `INVALID_MOVE` | `InvalidMoveException` | 400 |
| `DECK_TOO_LARGE` | `DeckValidationException` | 400 |
| `DECK_TOO_SMALL` | `DeckValidationException` | 400 |
| `DUPLICATE_CARD_LIMIT` | `DeckValidationException` | 400 |
| `ACE_SPEC_LIMIT` | `DeckValidationException` | 400 |
| `NO_BASIC_POKEMON` | `DeckValidationException` | 400 |
| `INSUFFICIENT_ENERGY` | `InsufficientEnergyException` | 400 |
| `GAME_NOT_FOUND` | `GameNotFoundException` | 404 |
| `UNAUTHORIZED_ACTION` | `UnauthorizedActionException` | 403 |
| `INVALID_GAME_STATE` | `GameStateException` | 409 |
| `CANNOT_ATTACK_FIRST_TURN` | `InvalidMoveException` | 400 |
| `CANNOT_EVOLVE_FIRST_TURN` | `InvalidMoveException` | 400 |
| `ENERGY_ALREADY_ATTACHED` | `InvalidMoveException` | 400 |
| `SUPPORTER_ALREADY_PLAYED` | `InvalidMoveException` | 400 |
| `ALREADY_RETREATED` | `InvalidMoveException` | 400 |
| `INTERNAL_ERROR` | Any uncaught exception | 500 |

Add new codes to this table before implementing the exception — agree with the frontend team first.

---

## API layer — Global exception handler

A single `@RestControllerAdvice` catches all exceptions. No try-catch in controllers.

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(PokemonTcgException.class)
    public ResponseEntity<ErrorResponse> handleDomainException(PokemonTcgException ex) {
        return ResponseEntity
            .status(ex.getHttpStatus())
            .body(new ErrorResponse(ex.getErrorCode(), ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return ResponseEntity
            .status(500)
            .body(new ErrorResponse("INTERNAL_ERROR", "An unexpected error occurred"));
    }
}
```

**Never expose stack traces or internal class names in the response.**

---

## Response shape

### Success

```json
{
  "data": { ... },
  "meta": {
    "timestamp": "2026-05-16T14:32:00Z"
  }
}
```

### Error

```json
{
  "error": "ACE_SPEC_LIMIT",
  "message": "A deck can contain at most 1 Ace Spec card",
  "timestamp": "2026-05-16T14:32:00Z"
}
```

The `error` field is always a code from the table above — never a free-form string.

---

## WebSocket errors

Game action errors over WebSocket are sent to the player's personal error topic:

```
/user/queue/errors
```

Shape:

```json
{
  "error": "CANNOT_ATTACK_FIRST_TURN",
  "message": "The starting player cannot attack on their first turn",
  "timestamp": "2026-05-16T14:32:00Z"
}
```

The frontend subscribes to `/user/queue/errors` on game start and displays the message to the user. It never alters local game state based on an action that returned an error.

---

## Frontend — Error handling rules

1. **Never silently swallow errors** — every error must be shown to the user or logged
2. **Never mutate local game state optimistically** — wait for the WebSocket state update
3. Use the `error` code (not the `message`) to decide how to display the error — messages can change
4. Show user-facing messages in the UI, not raw error codes
5. Log unexpected errors to the browser console for debugging

```typescript
// Good
this.gameService.performAction(action).subscribe({
  error: (err: ApiError) => {
    this.notificationService.showError(this.getMessageFor(err.error));
  }
});

// Bad — swallowing the error
this.gameService.performAction(action).subscribe({
  error: () => {}
});
```
