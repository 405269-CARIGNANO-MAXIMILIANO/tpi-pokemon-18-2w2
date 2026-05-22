You are working on the backend of a digital Pokémon TCG implementation. Java 21, Spring Boot 4.x, Spring Data JPA, H2 (dev), PostgreSQL/MySQL (prod).

Read `AGENTS.md` at the root for global rules before reading this file.

## Architecture layers

```
Controller → Service → Repository
                ↓
           GameEngine (Facade)
                ↓
   RuleValidator / DamageCalculator /
   StatusEffectManager / VictoryConditionChecker / TurnManager
```

Never skip layers. A controller must not call a repository directly. A controller must not call the Game Engine directly.

## Controllers

- Annotate with `@RestController`.
- One controller per domain area (e.g. `GameController`, `DeckController`, `CardController`).
- Controllers only receive requests, delegate to services, and return responses.
- No business logic in controllers — not even simple if/else game decisions.
- Use `@Valid` on request bodies that require validation.
- Return meaningful HTTP status codes: `200`, `201`, `400`, `404`, `409`, `500`.

```java
@RestController
@RequestMapping("/api/games")
public class GameController {

    private final GameService gameService;

    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    @PostMapping("/{gameId}/attack")
    public ResponseEntity<GameStateDto> attack(
        @PathVariable Long gameId,
        @RequestBody @Valid AttackRequestDto request
    ) {
        return ResponseEntity.ok(gameService.executeAttack(gameId, request));
    }
}
```

## Services

- Annotate with `@Service`.
- One service per domain area.
- Services orchestrate: they call repositories to load data, call the Game Engine to process rules, and call repositories to persist the result.
- No SQL or JPQL in services — that belongs in repositories.
- No raw game rule logic in services — that belongs in the Game Engine.

## Repositories

- Extend `JpaRepository<Entity, Long>`.
- Use Spring Data method naming for simple queries.
- Use `@Query` with JPQL (not native SQL) for complex queries.
- Never return entities directly from controllers — always map to DTOs.

## Game Engine

The Game Engine is completely isolated from the transport layer (REST/WebSocket). It must not know about HTTP, WebSockets, or the database.

```
engine/
  GameEngine.java              → Facade: entry point for all game actions
  RuleValidator.java           → Validates if an action is legal
  DamageCalculator.java        → Calculates damage (base + weakness + resistance + modifiers)
  StatusEffectManager.java     → Applies and resolves special conditions
  VictoryConditionChecker.java → Detects win/loss conditions
  TurnManager.java             → Controls turn phases and transitions
```

`GameEngine` is a `@Service` that receives all 5 components via constructor injection:

```java
@Service
public class GameEngine {

    private final RuleValidator ruleValidator;
    private final DamageCalculator damageCalculator;
    private final StatusEffectManager statusEffectManager;
    private final VictoryConditionChecker victoryConditionChecker;
    private final TurnManager turnManager;

    public GameEngine(
        RuleValidator ruleValidator,
        DamageCalculator damageCalculator,
        StatusEffectManager statusEffectManager,
        VictoryConditionChecker victoryConditionChecker,
        TurnManager turnManager
    ) {
        this.ruleValidator = ruleValidator;
        this.damageCalculator = damageCalculator;
        this.statusEffectManager = statusEffectManager;
        this.victoryConditionChecker = victoryConditionChecker;
        this.turnManager = turnManager;
    }
}
```

## Design patterns

**State** — implement turn phases and game states as state objects, not as if/else chains.

**Strategy** — each Trainer card effect and each attack effect must implement a common interface. Never use `instanceof` to decide which effect to apply.

**Chain of Responsibility** — attack resolution follows 7 fixed steps (RF-01c). Each step is a handler in the chain. If a step fails (e.g. confused coin flip fails), the chain stops.

**Observer** — game events (knockout, prize card taken, special condition applied, turn end) must be published as events. WebSocket notifications subscribe to these events.

**Facade** — `GameEngine` is the only entry point to the rule engine. Services call `gameEngine.executeAttack(...)`, never `damageCalculator.calculate(...)` directly.

**Repository** — use Spring Data repositories. Never write raw JDBC.

## Entities and DTOs

- Entities are JPA models — they represent database tables. Never expose them directly via REST.
- DTOs are what controllers send and receive. Always map between entity ↔ DTO using ModelMapper.
- Name DTOs clearly: `GameStateDto`, `AttackRequestDto`, `DeckResponseDto`.

```java
// In service, after loading from repository:
GameState gameState = gameStateRepository.findById(id).orElseThrow();
return modelMapper.map(gameState, GameStateDto.class);
```

## Lombok

Use Lombok to reduce boilerplate:

```java
@Data               // getters + setters + equals + hashCode + toString
@Builder            // builder pattern
@NoArgsConstructor  // required by JPA
@AllArgsConstructor
@Slf4j              // logger
```

Do not use `@Data` on JPA entities with bidirectional relationships — it causes infinite loops in `toString()` and `hashCode()`. Use `@Getter` + `@Setter` + `@EqualsAndHashCode(of = "id")` instead.

## Validation

Use Jakarta Bean Validation on DTOs:

```java
public class AttackRequestDto {
    @NotNull
    private Long playerId;

    @NotBlank
    private String attackName;
}
```

Never validate game rules in DTOs — that is the `RuleValidator`'s job.

## Error handling

- Create a global exception handler with `@RestControllerAdvice`.
- Define custom exceptions per domain: `InvalidMoveException`, `GameNotFoundException`, `DeckValidationException`.
- Never return stack traces to the client.
- Error messages must be descriptive: `"Cannot attack: missing 1 Fire Energy for this attack"`, not `"Validation error"`.

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InvalidMoveException.class)
    public ResponseEntity<ErrorApi> handleInvalidMove(InvalidMoveException ex) {
        return ResponseEntity.badRequest().body(new ErrorApi(ex.getMessage()));
    }
}
```

## Security rules (mandatory)

- The opponent's hand must **never** be included in any response. Only send the card count.
- Deck order and prize card contents must remain hidden until the rules say otherwise.
- All game actions must be validated in the backend before being applied.
- The Game Engine must never call `pokemontcg.io` directly. Card data comes from the local DB cache only.

## Testing

- Use JUnit 5 + Mockito for unit tests.
- Each Game Engine component (`RuleValidator`, `DamageCalculator`, `StatusEffectManager`) must be tested independently with mocked dependencies.
- Name test methods clearly: `shouldApplyWeaknessMultiplierWhenDefenderHasMatchingWeakness`.
- Follow the AAA pattern: Arrange / Act / Assert.
- Every new game rule must have a corresponding test. Every bug fix must have a regression test.

```java
@Test
void shouldApplyWeaknessMultiplierWhenDefenderHasMatchingWeakness() {
    // Arrange
    PokemonInPlay attacker = buildAttacker(baseDamage(60));
    PokemonInPlay defender = buildDefender(weakness(FIRE, X2));

    // Act
    int result = damageCalculator.calculate(attacker, defender, gameState);

    // Assert
    assertThat(result).isEqualTo(120);
}
```

## What NOT to do

- Do not put game logic in controllers.
- Do not call the Game Engine from controllers directly.
- Do not expose JPA entities via REST endpoints.
- Do not use `System.out.println` — use `@Slf4j` and `log.info(...)`.
- Do not use `@Autowired` on fields — use constructor injection.
- Do not write `instanceof` chains to decide card behavior — use Strategy.
- Do not use `if/else` chains to manage turn state — use State pattern.
- Do not call `pokemontcg.io` during a match.
