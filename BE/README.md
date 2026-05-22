# Backend — Pokémon TCG

Spring Boot application that acts as the single source of truth for the game state. The frontend is a pure presentation layer — all game logic lives here.

## Tech stack

| Technology | Version |
|---|---|
| Java | 21 |
| Spring Boot | 4.x |
| Database | H2 (dev) / PostgreSQL or MySQL (prod) |
| ORM | Spring Data JPA |
| Mapping | ModelMapper |
| Documentation | SpringDoc OpenAPI (Swagger) |
| Testing | JUnit 5 + Mockito + JaCoCo |
| Build | Maven |

## Architecture

The backend uses a **layered architecture** with an isolated Game Engine.

```
controllers/        → REST endpoints and WebSocket handlers
services/           → Business logic and orchestration
repositories/       → Data access (Spring Data JPA)
entities/           → JPA domain models
dtos/               → Request/Response objects (mapped via ModelMapper)
engine/             → Game Engine (isolated from transport)
  RuleValidator
  DamageCalculator
  StatusEffectManager
  VictoryConditionChecker
  TurnManager
configs/            → Spring configuration (ModelMapper, SpringDoc, etc.)
```

The Game Engine is completely decoupled from REST and WebSocket transport. It exposes a clean internal API via the **Facade** pattern (`GameEngine`), and must never be called directly from controllers.

## Design patterns

| Pattern | Where |
|---|---|
| **State** | Turn phases (`DRAW → MAIN → ATTACK → BETWEEN_TURNS`) and game states (`WAITING → SETUP → ACTIVE → FINISHED`) |
| **Strategy** | Effects of each Trainer card type and each attack |
| **Chain of Responsibility** | Attack resolution pipeline (7 steps defined in RF-01c) |
| **Observer** | WebSocket event notifications (knockout, prize card, special condition, end of turn) |
| **Repository** | Data access layer for cards, decks, and game state |
| **Facade** | `GameEngine` — exposes a simple internal API and hides rule engine complexity |

## Folder structure

```
src/
  main/
    java/ar/edu/utn/frc/tup/piii/
      Application.java
      configs/
      controllers/
      dtos/
        common/
      engine/
      entities/
      repositories/
      services/
    resources/
      application.properties
  test/
    java/ar/edu/utn/frc/tup/piii/
      configs/
      controllers/
      engine/
      services/
    resources/
      application.properties
```

## Running locally

```bash
./mvnw spring-boot:run
```

The application starts on `http://localhost:8080`.

API documentation available at: `http://localhost:8080/swagger-ui/index.html`

## Running tests

```bash
./mvnw test
```

Coverage report (JaCoCo) is generated at `target/site/jacoco/index.html`.

## Coverage requirements

| Scope | Minimum |
|---|---|
| Global | ≥ 80% |
| `RuleValidator` | ≥ 90% |
| `DamageCalculator` | ≥ 90% |
| `StatusEffectManager` | ≥ 90% |

## Code quality

The project enforces quality automatically on build:

- **Checkstyle** — style rules defined in `.code_quality/checkstyle_rules.xml`
- **PMD** — static analysis rules in `.code_quality/pmd_rules.xml`

Both run on `mvn package` and will fail the build if violations are found.

## Key rules

- All game actions must be validated in the backend. Frontend validations are complementary only.
- The opponent's hand must never be sent to the client — only the card count.
- Deck and prize card order must remain hidden until the rules indicate otherwise.
- The Game Engine must not make direct calls to the external API (`pokemontcg.io`) during a match. Card data is served from the local database cache.

## External API

Card data is fetched from `pokemontcg.io (v2)` exclusively through the Deck Builder and cached in the local database. Base set: `xy1` (XY Unlimited, 146 cards).

## More documentation

- `docs/app_doc/` — architecture diagrams (class, component, sequence)
- `docs/api_doc/` — Swagger JSON
