# Backend — Pokémon TCG

Spring Boot application that acts as the single source of truth for the game state. The frontend is a pure presentation layer — all game logic lives here.

## Tech stack

| Technology | Version |
|---|---|
| Java | 21 |
| Spring Boot | 4.0.0 |
| Database | PostgreSQL 15 |
| ORM | Spring Data JPA + Hibernate |
| Cache L1 | Caffeine (in-memory, 50 MB, async) |
| Cache L2 | PostgreSQL (TTL 24 h, ETag-aware) |
| Cache L3 | Pokémon TCG API (with retry + circuit breaker) |
| Mapping | ModelMapper |
| Documentation | SpringDoc OpenAPI (Swagger) |
| Testing | JUnit 5 + Mockito + JaCoCo |
| Build | Maven |

## Ports

| Service | URL |
|---|---|
| **API** | `http://localhost:8080` |
| **Swagger UI** | `http://localhost:8080/swagger-ui.html` |
| **PostgreSQL** | `localhost:5432` — database `pokemon_db` |
| **pgAdmin** | `http://localhost:5050` — user `admin@local.com` / password `admin` |

## Running locally

**Prerequisites:** Docker Desktop must be running.

```powershell
./dev.ps1
```

This script:
1. Sets the required Docker environment variables
2. Starts PostgreSQL and pgAdmin via `docker compose`
3. Runs the Spring Boot app via `mvn spring-boot:run`
4. Tears down Docker containers on exit

The app is ready when you see:
```
ReadinessState changed to ACCEPTING_TRAFFIC
```

## Running tests

```bash
./mvnw test
```

Coverage report (JaCoCo) is generated at `target/site/jacoco/index.html`.

## Architecture

The backend uses a **layered architecture** with an isolated Game Engine.

```
controllers/        → REST endpoints
services/           → Business logic and orchestration
  CardCacheChainService  → orchestrates L1 → L2 → L3 cache chain
  EventStoreService      → append-only game event log
  StateSnapshotService   → compressed game state snapshots
repositories/       → Data access (Spring Data JPA)
entities/           → JPA domain models
dtos/               → Request/Response objects (mapped via ModelMapper)
cache/              → Three-tier card cache
  L1CardCache            → Caffeine in-memory (50 MB, async loading)
  L2CardCache            → PostgreSQL (TTL + ETag invalidation)
  PokemonTCGClient       → External API (circuit breaker, retry + jitter)
  PokemonTCGApiCaller    → HTTP layer (package-private, @Retryable)
engine/             → Game Engine (isolated from transport)
  RuleValidator
  DamageCalculator
  StatusEffectManagerService
  VictoryConditionChecker
  TurnManager
configs/            → Spring configuration (ModelMapper, SpringDoc, Retry, etc.)
```

The Game Engine is completely decoupled from REST transport. It exposes a clean internal API via the **Facade** pattern (`GameEngineService`), and must never be called directly from controllers.

### Cache chain

```
Request → L1 (RAM, µs) → L2 (PostgreSQL, ms) → L3 (API, s)
```

On L2 or L3 hit, the result is written back to all upstream layers automatically.

## Design patterns

| Pattern | Where |
|---|---|
| **State** | Turn phases (`DRAW → MAIN → ATTACK → BETWEEN_TURNS`) and game states (`WAITING → SETUP → ACTIVE → FINISHED`) |
| **Strategy** | Effects of each Trainer card type and each attack |
| **Chain of Responsibility** | Attack resolution pipeline (7 steps) |
| **Observer** | Game event notifications via `GameEventPublisherInterface` |
| **Repository** | Data access layer for cards, decks, and game state |
| **Facade** | `GameEngineService` — exposes a simple internal API and hides rule engine complexity |

## Folder structure

```
src/
  main/
    java/ar/edu/utn/frc/tup/piii/
      Application.java
      cache/
      configs/
      controllers/
      dtos/
        common/
        external/
        response/
      engine/
      entities/
      enums/
      repositories/
      services/
    resources/
      application.properties
      db/migration/       ← Flyway migrations (V1–V19)
  test/
    java/ar/edu/utn/frc/tup/piii/
      engine/
      services/
    resources/
      application.properties
```

## Coverage requirements

| Scope | Minimum |
|---|---|
| Global | ≥ 80% |
| `RuleValidator` | ≥ 90% |
| `DamageCalculator` | ≥ 90% |
| `StatusEffectManagerService` | ≥ 90% |

## Code quality

The project enforces quality automatically on build:

- **Checkstyle** — style rules defined in `.code_quality/checkstyle_rules.xml`
- **PMD** — static analysis rules in `.code_quality/pmd_rules.xml`

Both run on `mvn package` and will fail the build if violations are found.

## Key rules

- All game actions must be validated in the backend. Frontend validations are complementary only.
- The opponent's hand must never be sent to the client — only the card count.
- Deck and prize card order must remain hidden until the rules indicate otherwise.
- The Game Engine must not make direct calls to the external API during a match. Card data is served from the local cache (`CardCacheChainService`).

## External API

Card data is fetched from `pokemontcg.io (v2)` via `PokemonTCGClient`, which implements:
- **Retry with exponential backoff + jitter**: 3 attempts, 1s → 2s → 4s (randomized, max 8s)
- **Circuit breaker**: opens after 3 consecutive failures, recovers after 60 seconds
- **Fallback**: returns cached data from PostgreSQL when the circuit is open

Base set pre-loaded on startup: `xy1` (XY Base Set, 146 cards).

Set `pokemontcg.api.key` in `application.properties` to authenticate with the API (optional, increases rate limits).

## More documentation

- `docs/app_doc/` — architecture diagrams (class, component, sequence)
- `docs/api_doc/` — Swagger JSON
