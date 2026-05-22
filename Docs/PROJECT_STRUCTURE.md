# Project Structure — Pokemon TCG XY1

> Leé esto antes de crear cualquier archivo nuevo.
> Cada carpeta tiene un propósito definido — no improvises ubicaciones.

---

## Estructura general del repositorio

```
pokemon-tcg-xy1/
│
├── .github/
│   ├── workflows/
│   │   ├── ci.yml                  ← CI: build + tests en cada PR
│   │   └── ai-pr-review.yml        ← AI reviewer de lógica de negocio
│   ├── scripts/
│   │   └── ai_review.py            ← Script del AI reviewer (Gemini)
│   └── pull_request_template.md    ← Template automático de PRs
│
├── backend/                        ← Java 21 + Spring Boot
├── frontend/                       ← Angular 21+
├── mcp-pokemon-xy1/                ← MCP server para Claude Code
├── scripts/                        ← Scripts de setup del equipo
│   └── setup_jira.py               ← Crea el backlog en Jira automáticamente
│
├── docs/                           ← Documentación del equipo
│   ├── PROJECT_STRUCTURE.md        ← Este archivo
│   ├── ENVIRONMENT_SETUP.md        ← Cómo levantar el proyecto local
│   ├── API_CONTRACT.md             ← Convenciones REST + WebSocket
│   ├── ERROR_HANDLING_CONTRACT.md  ← Jerarquía de errores y error codes
│   ├── DEFINITION_OF_DONE.md       ← Cuándo una tarea está terminada
│   ├── CODE_REVIEW_RULES.md        ← Proceso y reglas de code review
│   └── JIRA_BACKLOG_PREVIEW.md     ← Preview del backlog antes de crear en Jira
│
├── CONTRIBUTING.md                 ← GitFlow, commits, workflow del equipo
├── CODE_STANDARDS.md               ← Naming, estructura, patrones obligatorios
├── CLAUDE.md                       ← Contexto automático para Claude Code
└── CONTEXT_FOR_AI.md               ← System prompt para otras IAs (ChatGPT, Cursor)
```

---

## Backend — `backend/`

```
backend/
├── pom.xml                         ← Dependencias Maven + JaCoCo configurado
├── .env.example                    ← Variables de entorno necesarias (copiar a .env)
│
└── src/
    ├── main/
    │   ├── java/com/pokemon/tcg/
    │   │   │
    │   │   ├── api/                ← Capa de transporte HTTP
    │   │   │   ├── controller/     ← @RestController — solo recibe y delega
    │   │   │   └── dto/
    │   │   │       ├── request/    ← Objetos de entrada (lo que llega del cliente)
    │   │   │       └── response/   ← Objetos de salida (lo que se envía al cliente)
    │   │   │
    │   │   ├── config/             ← Configuración de Spring (Security, WebSocket, CORS)
    │   │   │
    │   │   ├── domain/             ← Modelo de dominio puro — sin Spring, sin HTTP
    │   │   │   ├── model/          ← Entidades y value objects del dominio
    │   │   │   ├── exception/      ← Excepciones de dominio (InvalidMoveException, etc.)
    │   │   │   └── enums/          ← Enumeraciones compartidas (TurnPhase, GameStatus, etc.)
    │   │   │
    │   │   ├── game/               ← ⚠️ GAME ENGINE — CERO dependencias de Spring aquí
    │   │   │   ├── engine/         ← GameEngine (Facade) — único punto de entrada
    │   │   │   ├── rules/          ← RuleValidator — valida legalidad de cada acción
    │   │   │   ├── damage/         ← DamageCalculator — pipeline de 7 pasos
    │   │   │   ├── status/         ← StatusEffectManager — condiciones especiales
    │   │   │   ├── victory/        ← VictoryConditionChecker — condiciones de victoria
    │   │   │   └── turn/           ← TurnManager — fases y flags del turno
    │   │   │
    │   │   ├── repository/         ← Interfaces de acceso a datos (@Repository)
    │   │   ├── service/            ← Servicios de aplicación (@Service)
    │   │   └── websocket/          ← Handlers STOMP y publishers de eventos
    │   │
    │   └── resources/
    │       ├── application.properties   ← Configuración (usa variables de entorno)
    │       └── db/
    │           └── migration/
    │               └── V001__initial_schema.sql  ← Schema inicial (players, cards, decks, etc.)
    │
    └── test/
        └── java/com/pokemon/tcg/
            ├── game/
            │   ├── engine/         ← Tests de GameEngine
            │   ├── rules/          ← Tests de RuleValidator (cobertura ≥ 90%)
            │   ├── damage/         ← Tests de DamageCalculator (cobertura ≥ 90%)
            │   ├── status/         ← Tests de StatusEffectManager (cobertura ≥ 90%)
            │   └── turn/           ← Tests de TurnManager
            └── integration/        ← Tests de flujo completo del juego
```

### Regla crítica del backend

**El paquete `game/` es Java puro.** No puede importar nada de Spring (`@Service`, `@Component`, `@Autowired`, etc.). Si necesitás instanciar algo del game engine, usás `new`. Esto garantiza que la lógica del juego sea testeable sin levantar el contexto de Spring.

### Responsabilidades por capa

| Paquete | Responsabilidad | No puede |
|---------|-----------------|----------|
| `api/controller` | Recibir request, validar formato, delegar a service, retornar response | Tener lógica de negocio |
| `service` | Orquestar dominio + infra, llamar a GameEngine, persistir estado | Tocar HTTP directamente |
| `game/` | Toda la lógica del juego XY1 | Depender de Spring, HTTP, WebSocket |
| `repository` | Acceso a datos | Tener lógica de negocio |
| `websocket` | Recibir mensajes STOMP, publicar eventos | Contener lógica del juego |
| `domain/exception` | Definir excepciones tipadas | — |
| `config` | Configurar beans de Spring | — |

---

## Frontend — `frontend/`

```
frontend/
└── src/
    ├── app/
    │   │
    │   ├── core/                   ← Servicios singleton y lógica global
    │   │   ├── guards/             ← Route guards (AuthGuard, etc.)
    │   │   ├── interceptors/       ← HTTP interceptors (JWT, error handling)
    │   │   ├── models/             ← Interfaces TypeScript (IGameState, ICard, etc.)
    │   │   └── services/           ← Servicios singleton (AuthService, GameWebSocketService)
    │   │
    │   ├── shared/                 ← Componentes reutilizables entre features
    │   │   ├── components/         ← Componentes genéricos (CardComponent, ButtonComponent)
    │   │   ├── directives/         ← Directivas reutilizables
    │   │   └── pipes/              ← Pipes (card type formatting, etc.)
    │   │
    │   └── features/               ← Módulos funcionales (lazy-loaded)
    │       ├── auth/               ← Login, Register
    │       ├── deck-builder/       ← Búsqueda de cartas, construcción, validación
    │       ├── game/               ← Tablero de juego, zonas, botones de acción
    │       └── lobby/              ← Crear partida, buscar partida
    │
    ├── environments/
    │   ├── environment.ts          ← Variables para desarrollo local
    │   └── environment.prod.ts     ← Variables para producción
    │
    └── assets/                     ← Imágenes, íconos, fuentes estáticas
```

### Regla crítica del frontend

**El frontend nunca modifica el estado del juego localmente.** Toda acción se envía al backend y el estado se reemplaza con la respuesta del WebSocket. No hay estado optimista, no hay reconciliación.

### Convenciones de nombres

| Artefacto | Patrón | Ejemplo |
|-----------|--------|---------|
| Componente (clase) | PascalCase | `GameBoardComponent` |
| Componente (archivo) | kebab-case | `game-board.component.ts` |
| Servicio | PascalCase + `Service` | `GameEngineService` |
| Interfaz | PascalCase + `I` | `IGameState` |
| Observable | camelCase + `$` | `gameState$` |

---

## GitHub Actions — `.github/workflows/`

| Workflow | Cuándo corre | Qué hace |
|----------|-------------|----------|
| `ci.yml` | Cada PR + push a `develop`/`main` | Build + tests backend y frontend en paralelo. Falla si cobertura < 80% global o < 90% en módulos críticos |
| `ai-pr-review.yml` | Cada PR abierto o actualizado | Llama a Gemini con el diff + reglas XY1 y deja un comentario indicando si hay violaciones de lógica de negocio |

---

## Base de datos — Schema inicial

| Tabla | Propósito |
|-------|-----------|
| `players` | Usuarios registrados |
| `cards` | Caché de las 146 cartas XY1 (se carga una vez desde pokemontcg.io) |
| `decks` | Mazos creados por los jugadores |
| `deck_cards` | Relación mazo ↔ carta con cantidad |
| `game_sessions` | Partidas (estado serializado en JSONB) |
| `game_action_log` | Log inmutable de todas las acciones del juego |

---

## Flujo de una acción en el juego

```
Cliente (Angular)
    │
    │  WebSocket STOMP → /app/game/{id}/action
    ▼
WebSocket Handler
    │
    │  delega
    ▼
GameService (@Service)
    │
    │  llama con GameState + Action
    ▼
GameEngine (Facade) ← GAME ENGINE — sin Spring
    ├── RuleValidator.validate(action, state)
    ├── DamageCalculator.calculate(...)      ← si es ataque
    ├── StatusEffectManager.process(...)     ← entre turnos
    └── VictoryConditionChecker.check(...)
    │
    │  retorna nuevo GameState
    ▼
GameService
    │
    │  persiste en game_sessions
    │  publica broadcast
    ▼
WebSocket Publisher → /topic/game/{id}/state
    │
    ▼
Ambos clientes reciben el nuevo estado completo
```

---

## Patrones de diseño — dónde está cada uno

| Patrón | Clase | Paquete |
|--------|-------|---------|
| **Facade** | `GameEngine` | `game/engine/` |
| **Chain of Responsibility** | `AttackHandler` (7 implementaciones) | `game/damage/` |
| **State** | `TurnPhase`, `GameStatus` | `domain/enums/` |
| **Strategy** | Efectos de Entrenadores y ataques | `game/rules/` |
| **Observer** | Event publishers | `websocket/` |
| **Repository** | Interfaces de datos | `repository/` |

---

## Archivos que NO se commitean

Agregar al `.gitignore`:

```
# Backend
backend/.env
backend/target/

# Frontend
frontend/node_modules/
frontend/dist/

# General
*.class
*.log
.DS_Store
```
