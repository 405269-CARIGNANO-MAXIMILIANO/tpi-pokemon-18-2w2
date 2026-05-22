# Jira Backlog — Pokemon TCG XY1
> Preview completo antes de ejecutar `scripts/setup_jira.py`.
> Revisá cada story y editá lo que necesites antes de crear los tickets.

---

## Sprint 1 — Semana 1: Fundación

> **Foco**: infraestructura, autenticación, caché de cartas, deck builder backend, game engine base.
> **Personas sugeridas**: 7 personas en paralelo.

---

### EPIC: Infrastructure & Project Setup

---

#### PTCG — Set up Spring Boot backend with Maven and correct package structure

**Qué hay que hacer**
Inicializar el proyecto Maven con Spring Boot 3.x y Java 21. Crear la estructura de paquetes definida en CODE_STANDARDS.md. Configurar application.properties para desarrollo local.

**Acceptance Criteria**
- [ ] La estructura de paquetes sigue exactamente: `com.pokemon.tcg.{api,config,domain,game,repository,service,websocket}`
- [ ] La aplicación arranca con `mvn spring-boot:run` sin errores
- [ ] `GET /actuator/health` responde `{"status":"UP"}`
- [ ] No existe ninguna anotación de Spring (`@Service`, `@Component`, etc.) dentro del paquete `game/`

**Technical Notes**
- Ver estructura de paquetes en `CODE_STANDARDS.md` — sección Backend
- El paquete `game/` debe ser Java puro — cero dependencias de Spring
- Configurar `application.properties` con variables de entorno para DB, no credenciales hardcodeadas

---

#### PTCG — Set up Angular frontend with strict TypeScript and project structure

**Qué hay que hacer**
Inicializar Angular 21+ con modo strict habilitado. Crear la estructura de módulos definida en CODE_STANDARDS.md.

**Acceptance Criteria**
- [ ] `strict: true` en `tsconfig.json`
- [ ] Estructura de módulos: `core/`, `shared/`, `features/{auth,deck-builder,game,lobby}/`
- [ ] `ng build --configuration production` completa sin errores
- [ ] App carga en `http://localhost:4200` sin errores en consola del navegador

**Technical Notes**
- No usar `any` — TypeScript strict mode lo rechaza
- Cada feature module debe ser lazy-loaded desde `app-routing.module.ts`

---

#### PTCG — Configure PostgreSQL database connection and Flyway migrations

**Qué hay que hacer**
Configurar la conexión a la base de datos en Spring Boot y configurar Flyway para migraciones de schema. Crear la migración inicial con las tablas base.

**Acceptance Criteria**
- [ ] Conexión configurada via variables de entorno (sin credenciales hardcodeadas)
- [ ] Flyway ejecuta las migraciones automáticamente al arrancar
- [ ] La migración `V001__initial_schema.sql` crea las tablas base del proyecto
- [ ] La migración corre limpiamente en una base de datos vacía

**Technical Notes**
- Naming de migraciones: `V{n}__{descripcion}.sql`
- Nunca modificar una migración existente — siempre agregar una nueva
- Nombres de tablas: snake_case plural (ej: `game_sessions`, `deck_cards`, `players`)

---

#### PTCG — Configure JaCoCo coverage thresholds and Swagger/OpenAPI

**Qué hay que hacer**
Agregar JaCoCo al build Maven y configurar los umbrales mínimos de cobertura. Agregar SpringDoc OpenAPI para Swagger UI.

**Acceptance Criteria**
- [ ] El build falla si la cobertura global cae por debajo del 80%
- [ ] El build falla si `RuleValidator`, `DamageCalculator` o `StatusEffectManager` caen por debajo del 90%
- [ ] Swagger UI accesible en `http://localhost:8080/swagger-ui.html`
- [ ] Spec OpenAPI disponible en `http://localhost:8080/v3/api-docs`

**Technical Notes**
- Dependencia: `springdoc-openapi-starter-webmvc-ui`
- JaCoCo: configurar en el `pom.xml` con la fase `verify`

---

### EPIC: Authentication

---

#### PTCG — Implement user registration and login with JWT

**Qué hay que hacer**
Crear los endpoints de registro e inicio de sesión. Emitir JWT al hacer login exitoso. Proteger todos los endpoints de juego con validación de JWT.

**Acceptance Criteria**
- [ ] `POST /api/v1/auth/register` crea un nuevo usuario y retorna JWT
- [ ] `POST /api/v1/auth/login` retorna JWT para credenciales válidas
- [ ] Credenciales inválidas retornan `401` con error code `INVALID_CREDENTIALS`
- [ ] Todos los endpoints `GET /api/v1/games/**` y `POST /api/v1/games/**` requieren JWT válido
- [ ] Las contraseñas se guardan hasheadas con bcrypt — nunca en texto plano

**Technical Notes**
- El secreto JWT debe venir de variable de entorno — nunca hardcodeado
- Ver `ERROR_HANDLING_CONTRACT.md` para el shape de respuesta de error
- Usar `spring-security` + `jjwt`

---

### EPIC: Card Cache & Deck Builder

---

#### PTCG — Fetch and cache all XY1 cards from pokemontcg.io into the database

**Qué hay que hacer**
Al arrancar la aplicación (o via un endpoint de admin), traer las 146 cartas XY1 de la API de pokemontcg.io y guardarlas en la base de datos. Durante el juego, únicamente se usa la base de datos — nunca la API externa.

**Acceptance Criteria**
- [ ] Las 146 cartas XY1 quedan guardadas en la base de datos tras la carga inicial
- [ ] La query a la API siempre incluye `set.id:xy1` — nunca se guardan cartas de otros sets
- [ ] No se hace ninguna llamada a `pokemontcg.io` durante una partida activa
- [ ] `GET /api/v1/cards?name={query}` devuelve resultados desde la base de datos (no desde la API externa)
- [ ] Tiempo de respuesta para búsqueda de cartas < 500ms

**Technical Notes**
- Endpoint de la API: `https://api.pokemontcg.io/v2/cards?q=set.id:xy1`
- Campos a guardar por carta: `id`, `name`, `supertype`, `subtypes`, `hp`, `types`, `evolvesFrom`, `attacks`, `abilities`, `weaknesses`, `resistances`, `retreatCost`, `rarity`, `images`
- Si la tabla ya tiene las 146 cartas, no volver a importar (idempotente)

---

#### PTCG — Implement deck CRUD — create, read, update, delete

**Qué hay que hacer**
Endpoints REST para manejar mazos. Un mazo pertenece a un jugador y contiene una lista de referencias a cartas.

**Acceptance Criteria**
- [ ] `POST /api/v1/decks` crea un mazo nuevo vacío para el usuario autenticado
- [ ] `GET /api/v1/decks` retorna todos los mazos del usuario autenticado
- [ ] `GET /api/v1/decks/{id}` retorna el detalle del mazo incluyendo la lista de cartas
- [ ] `PUT /api/v1/decks/{id}` reemplaza la lista de cartas del mazo
- [ ] `DELETE /api/v1/decks/{id}` elimina el mazo
- [ ] Un usuario no puede leer ni modificar el mazo de otro usuario — retorna `403`

**Technical Notes**
- La relación es `players → decks → deck_cards → cards`
- Guardar las cartas del mazo como referencias al `card_id` de la tabla de caché, no duplicar datos de la carta

---

#### PTCG — Implement deck validation — all XY1 construction rules

**Qué hay que hacer**
Validar un mazo contra todas las reglas de construcción XY1 antes de guardarlo. Retornar error codes específicos para cada violación.

**Acceptance Criteria**
- [ ] Rechaza si el mazo no tiene exactamente 60 cartas — error: `DECK_WRONG_SIZE`
- [ ] Rechaza si alguna carta que no es Energía Básica tiene más de 4 copias — error: `DUPLICATE_CARD_LIMIT`
- [ ] Rechaza si el mazo tiene más de 1 carta Ace Spec (cualquier nombre) — error: `ACE_SPEC_LIMIT`
- [ ] Rechaza si el mazo no tiene ningún Pokémon Básico — error: `NO_BASIC_POKEMON`
- [ ] Todas las violaciones se retornan juntas, no de a una

**Technical Notes**
- Las Energías Básicas no tienen límite de copias — la regla de 4 copias no aplica a ellas
- Ace Spec es un subtipo de Objeto — verificar el campo `subtypes` de la carta
- El campo para identificar Energía Básica es `supertype: "Energy"` + `subtypes: ["Basic"]`
- Ver `ERROR_HANDLING_CONTRACT.md` para el formato del error response

---

### EPIC: Game Engine — Rule Validation

---

#### PTCG — Implement GameEngine facade

**Qué hay que hacer**
Crear la clase `GameEngine` como único punto de entrada para todas las operaciones del juego. Delega en `RuleValidator`, `DamageCalculator`, `StatusEffectManager`, `VictoryConditionChecker` y `TurnManager`.

**Acceptance Criteria**
- [ ] La clase `GameEngine` existe en `com.pokemon.tcg.game.engine`
- [ ] No hay ninguna anotación de Spring en `GameEngine` ni en ninguna clase del paquete `game/`
- [ ] Todas las operaciones del juego se enrutan por `GameEngine` — nada de afuera llama directamente a los sub-componentes
- [ ] `GameEngine` acepta un `GameState` y una `Action`, y retorna un `GameState` actualizado
- [ ] Es instanciable con `new GameEngine()` — no necesita Spring context

**Technical Notes**
- Patrón: **Facade**
- `GameState` es un objeto inmutable o value object — nunca mutarlo, siempre retornar uno nuevo

---

#### PTCG — Implement RuleValidator — attack energy and first turn rules

**Qué hay que hacer**
Validar que una acción de ataque sea legal: energía suficiente adjunta, no es el primer turno del jugador que empieza, el Pokémon activo no está fuera de combate.

**Acceptance Criteria**
- [ ] Lanza `InvalidMoveException("CANNOT_ATTACK_FIRST_TURN")` si el jugador que empieza ataca en su turno 1
- [ ] Lanza `InvalidMoveException("INSUFFICIENT_ENERGY")` si la energía adjunta no cubre el costo del ataque
- [ ] Lanza `InvalidMoveException("NO_ACTIVE_POKEMON")` si no hay Pokémon activo
- [ ] Las tres validaciones tienen cobertura ≥ 90%

**Technical Notes**
- Regla XY1: el jugador que empieza NO puede atacar en su primer turno
- La verificación de energía debe soportar el tipo "Colorless" — acepta cualquier tipo de energía
- El costo del ataque viene del campo `attacks[n].cost` de la carta

---

#### PTCG — Implement RuleValidator — evolution, retreat, and trainer limits

**Qué hay que hacer**
Validar la elegibilidad de evolución, la legalidad del retiro y los límites de cartas de Entrenador por turno.

**Acceptance Criteria**
- [ ] Lanza `InvalidMoveException("CANNOT_EVOLVE_FIRST_TURN")` si el objetivo entró en juego en este turno
- [ ] Lanza `InvalidMoveException("CANNOT_EVOLVE_WRONG_CHAIN")` si la cadena de evolución es incorrecta (ej: intentar evolucionar un Básico a Fase 2 directamente)
- [ ] Lanza `InvalidMoveException("ALREADY_RETREATED")` si el jugador ya retiró un Pokémon este turno
- [ ] Lanza `InvalidMoveException("INSUFFICIENT_ENERGY")` si la energía adjunta no cubre el costo de retirada
- [ ] Lanza `InvalidMoveException("SUPPORTER_ALREADY_PLAYED")` si intenta jugar un segundo Partidario
- [ ] Lanza `InvalidMoveException("STADIUM_ALREADY_PLAYED")` si intenta jugar un segundo Estadio este turno
- [ ] Lanza `InvalidMoveException("ENERGY_ALREADY_ATTACHED")` si intenta adjuntar una segunda energía este turno
- [ ] Todas las validaciones tienen cobertura ≥ 90%

**Technical Notes**
- Regla de evolución: un Pokémon no puede evolucionar el mismo turno en que fue colocado, y tampoco en el primer turno absoluto del jugador
- Al retirarse, el Pokémon pierde todas las condiciones especiales (Dormido, Confundido, Paralizado, Quemado, Envenenado)
- Los flags del turno (`hasRetreatedThisTurn`, `supporterPlayedThisTurn`, etc.) se leen desde `TurnFlags` en el `GameState`

---

### EPIC: Game Engine — Damage & Combat

---

#### PTCG — Implement DamageCalculator — 7-step attack resolution pipeline

**Qué hay que hacer**
Implementar el pipeline de resolución de ataque como una cadena de responsabilidad (Chain of Responsibility) con 7 handlers en orden estricto.

**Acceptance Criteria**
- [ ] **Paso 1**: verificar que el atacante tiene la energía requerida — delega en `RuleValidator`
- [ ] **Paso 2**: si está Confundido, lanzar moneda — cruz = 3 contadores de daño al atacante, el ataque falla
- [ ] **Paso 3**: ejecutar selecciones previas al ataque (ej: elegir objetivo en la Banca)
- [ ] **Paso 4**: ejecutar requisitos previos del ataque (lanzamientos de moneda según el texto del ataque)
- [ ] **Paso 5**: aplicar modificadores activos del turno anterior del oponente
- [ ] **Paso 6**: calcular daño en orden estricto: daño base → debilidad ×2 → resistencia −20 (mínimo 0) → colocar 1 contador por cada 10 puntos de daño
- [ ] **Paso 7**: aplicar efectos posteriores al daño (condiciones especiales, descarte de energía, daño a la Banca, curación)
- [ ] Cada paso es una clase separada que implementa una interfaz `AttackHandler` común
- [ ] Cobertura ≥ 90% en `DamageCalculator` y en cada handler

**Technical Notes**
- Patrón: **Chain of Responsibility**
- La debilidad multiplica por 2 el daño ANTES de restar la resistencia
- La resistencia resta 20 DESPUÉS de aplicar la debilidad, con un mínimo de 0 (nunca daño negativo)
- Los contadores de daño = daño total / 10 (división entera, no se redondea hacia arriba)
- Ejemplo: daño base 50, debilidad activa → 100, sin resistencia → 10 contadores de daño

---

#### PTCG — Implement knockout detection and prize card award

**Qué hay que hacer**
Después de cada aplicación de daño, verificar si algún Pokémon tiene suficientes contadores para estar Fuera de Combate. Manejar las consecuencias del KO.

**Acceptance Criteria**
- [ ] Un Pokémon está KO cuando `contadores × 10 ≥ HP`
- [ ] El Pokémon KO y todas sus cartas adjuntas (energías, herramientas) van al descarte
- [ ] El oponente toma **1 carta de Premio** si el Pokémon es normal
- [ ] El oponente toma **2 cartas de Premio** si el Pokémon es EX o Megaevolución
- [ ] El KO del Pokémon Activo dispara la solicitud de reemplazo desde la Banca
- [ ] Si no hay Pokémon en Banca para reemplazar → detectar condición de derrota

**Technical Notes**
- Los Pokémon-EX se identifican por el subtipo `"EX"` en el campo `subtypes`
- Las Megaevoluciones se identifican por el subtipo `"MEGA"` en el campo `subtypes`
- Las cartas adjuntas incluyen energías y herramientas — las cartas de evolución previa NO van al descarte junto con el KO
- Las cartas de Premio tomadas son aleatorias del montón de Premios boca abajo

---

### EPIC: Game Setup & Initialization

---

#### PTCG — Implement initial draw, shuffle, and mulligan logic

**Qué hay que hacer**
Barajar el mazo de 60 cartas de cada jugador y robar la mano inicial. Manejar el mulligan si no hay Pokémon Básico en la mano.

**Acceptance Criteria**
- [ ] Cada jugador roba 7 cartas de su mazo barajado
- [ ] Si un jugador no tiene Pokémon Básico en la mano: mostrar la mano al oponente, barajar, robar 7 nuevas
- [ ] El oponente roba 1 carta adicional por cada mulligan que declara el jugador
- [ ] El proceso se repite hasta que ambos jugadores tengan al menos 1 Pokémon Básico
- [ ] El barajado es aleatorio — no se reutiliza ninguna semilla entre partidas

**Technical Notes**
- El robo adicional por mulligan ocurre DESPUÉS de que la fase de setup termina, no durante el mulligan
- Ambos jugadores hacen el mulligan de forma independiente — cada uno lleva su propio contador
- Registrar en el log de acciones cuántos mulligans hizo cada jugador

---

#### PTCG — Implement placement phase — Active, Bench, and Prize cards

**Qué hay que hacer**
Después del mulligan, cada jugador coloca su Pokémon Activo, hasta 5 Pokémon en Banca, y aparta 6 cartas de Premio boca abajo.

**Acceptance Criteria**
- [ ] El jugador debe colocar exactamente 1 Pokémon Básico como Activo
- [ ] El jugador puede colocar entre 0 y 5 Pokémon Básicos en Banca
- [ ] Las primeras 6 cartas del mazo restante se convierten en cartas de Premio (boca abajo)
- [ ] El contenido de las cartas de Premio nunca se envía a ningún cliente
- [ ] Ambas colocaciones ocurren simultáneamente (ocultas entre sí) y luego se revelan
- [ ] Se lanza una moneda para determinar qué jugador empieza
- [ ] El estado resultante es: `GameStatus.ACTIVE`, fase `DRAW` para el primer jugador

**Technical Notes**
- `isFirstTurn = true` para el primer turno del jugador que empieza
- Solo se pueden colocar Pokémon Básicos en esta fase — ninguna evolución ni EX de Fase superior

---

---

## Sprint 2 — Semana 2: Core Gameplay

> **Foco**: efectos de estado, sistema de turnos, condiciones de victoria, WebSocket, frontend base.

---

### EPIC: Game Engine — Status Effects

---

#### PTCG — Implement StatusEffectManager — Poisoned and Burned

**Qué hay que hacer**
Implementar las dos condiciones que pueden coexistir entre sí y que se procesan entre turnos.

**Acceptance Criteria**
- [ ] **Envenenado**: colocar 1 contador de daño automáticamente al final de cada fase `BETWEEN_TURNS` (sin lanzar moneda)
- [ ] **Quemado**: lanzar moneda al final de cada fase `BETWEEN_TURNS` — cruz = 2 contadores de daño
- [ ] Envenenado y Quemado pueden estar activos simultáneamente en el mismo Pokémon
- [ ] Solo 1 marcador de Envenenado y 1 de Quemado por Pokémon (aplicar el mismo no lo acumula)
- [ ] Cobertura ≥ 90% en `StatusEffectManager`

**Technical Notes**
- Orden de procesamiento: Envenenado primero, luego Quemado
- Estas condiciones persisten hasta que el Pokémon se retira a la Banca o evoluciona
- No se limpian al aplicar Confundido, Dormido o Paralizado

---

#### PTCG — Implement StatusEffectManager — Confused, Asleep, Paralyzed and mutual exclusivity

**Qué hay que hacer**
Implementar las tres condiciones mutuamente excluyentes y sus reglas de procesamiento entre turnos.

**Acceptance Criteria**
- [ ] **Confundido**: al intentar atacar, lanzar moneda — cruz = el ataque falla + 3 contadores de daño al atacante
- [ ] **Dormido**: el Pokémon no puede atacar ni retirarse. Entre turnos: cara = despierta, cruz = sigue dormido
- [ ] **Paralizado**: el Pokémon no puede atacar ni retirarse. Se cura automáticamente al final de la fase `BETWEEN_TURNS` del turno en que fue aplicado
- [ ] Aplicar Confundido, Dormido o Paralizado a un Pokémon que ya tiene una de estas tres condiciones la reemplaza con la nueva
- [ ] Las tres condiciones se limpian cuando el Pokémon se retira a la Banca o evoluciona
- [ ] Envenenado y Quemado NO se limpian al aplicar Confundido/Dormido/Paralizado
- [ ] Cobertura ≥ 90% en todos los caminos de `StatusEffectManager`

**Technical Notes**
- Orden de procesamiento entre turnos: Envenenado → Quemado → Dormido → Paralizado
- El Paralizado se cura después del `BETWEEN_TURNS` del turno del oponente, no al final del turno del jugador que lo aplicó
- Un Pokémon Paralizado no puede evolucionar ni retirarse — bloquea todas las acciones

---

### EPIC: Game Engine — Turn & Game State

---

#### PTCG — Implement TurnManager — turn phases and per-turn flags

**Qué hay que hacer**
Gestionar el ciclo de vida del turno y los flags booleanos que registran qué se hizo en el turno actual.

**Acceptance Criteria**
- [ ] Las fases del turno transicionan en orden: `DRAW → MAIN → ATTACK → BETWEEN_TURNS`
- [ ] La fase `ATTACK` es opcional — el jugador puede finalizar el turno desde `MAIN`
- [ ] `BETWEEN_TURNS` dispara el procesamiento de `StatusEffectManager`
- [ ] Los flags se resetean al inicio de cada turno nuevo: `energyAttachedThisTurn`, `hasRetreatedThisTurn`, `supporterPlayedThisTurn`, `stadiumPlayedThisTurn`
- [ ] `isFirstTurn` es `true` únicamente para el primer turno absoluto del juego
- [ ] El flag `isFirstTurn` del primer jugador bloquea atacar y robar en la fase `DRAW`
- [ ] La Megaevolución finaliza el turno inmediatamente después de evolucionar — no se puede continuar en `MAIN`

**Technical Notes**
- Patrón: **State**
- Todos los flags deben persistirse en `GameState` después de cada acción
- El objeto `TurnFlags` es parte de `GameState` — no se puede perder entre acciones

---

#### PTCG — Implement VictoryConditionChecker — all win/loss/draw conditions

**Qué hay que hacer**
Después de cada acción, verificar todas las condiciones de victoria y derrota.

**Acceptance Criteria**
- [ ] **Victoria**: el jugador toma su última carta de Premio → ese jugador gana
- [ ] **Derrota**: el jugador no tiene Pokémon en Banca para reemplazar al Activo KO → ese jugador pierde
- [ ] **Derrota**: el jugador debe robar pero su mazo está vacío → ese jugador pierde
- [ ] **Muerte Súbita**: ambos jugadores cumplen una condición simultáneamente → nueva partida con 1 Premio cada uno
- [ ] Las verificaciones corren después de cada acción, no solo al final del turno
- [ ] Cobertura ≥ 80%

**Technical Notes**
- El caso de Muerte Súbita más común: el último Pokémon activo del oponente es KO y el que lo ko-eó era el último Premio del atacante
- En Muerte Súbita, se mantiene el mismo mazo — solo se cambia la cantidad de Premios a 1

---

### EPIC: WebSocket & Real-time Communication

---

#### PTCG — Configure STOMP WebSocket server in Spring Boot

**Qué hay que hacer**
Configurar Spring WebSocket con el protocolo STOMP, el broker de topics y los destinos de mensajes.

**Acceptance Criteria**
- [ ] Endpoint WebSocket disponible en `ws://localhost:8080/ws`
- [ ] Prefijo `/topic` para mensajes broadcast a todos los participantes de una partida
- [ ] Prefijo `/user/queue` para mensajes privados a un jugador específico
- [ ] Prefijo `/app` para mensajes de cliente a servidor
- [ ] CORS configurado para `http://localhost:4200`

**Technical Notes**
- Patrón: **Observer**
- Ver `docs/API_CONTRACT.md` para las convenciones completas de naming de topics
- Dependencia: `spring-boot-starter-websocket`

---

#### PTCG — Implement game state broadcast after every action

**Qué hay que hacer**
Después de que cualquier acción es procesada por `GameEngine`, publicar el estado completo actualizado a todos los participantes de esa sesión de juego.

**Acceptance Criteria**
- [ ] Estado completo publicado en `/topic/game/{gameId}/state` después de cada acción
- [ ] La mano del jugador propio: detalles completos de las cartas incluidos
- [ ] La mano del oponente: solo `handSize` (número entero) — nunca el contenido de las cartas
- [ ] El orden del mazo nunca se incluye en el estado
- [ ] El contenido de las cartas de Premio nunca se incluye hasta que se toman
- [ ] Tiempo de respuesta desde la recepción de la acción hasta el broadcast < 200ms

**Technical Notes**
- **Regla de seguridad crítica**: el contenido de la mano del oponente NUNCA debe llegar al cliente
- Ver `docs/API_CONTRACT.md` para el shape completo del payload de estado
- Usar dos DTOs distintos: `SelfPlayerStateDTO` (con `hand: List<Card>`) y `OpponentPlayerStateDTO` (con `handSize: int`)

---

#### PTCG — Implement personal error and notification channels

**Qué hay que hacer**
Enviar errores de acción y notificaciones del juego a jugadores específicos via canales privados de WebSocket.

**Acceptance Criteria**
- [ ] Errores de acción enviados a `/user/queue/errors` con error code y mensaje
- [ ] Notificaciones personales (ej: prompt de mulligan, prompt de reemplazo de Banca) enviadas a `/user/queue/notifications`
- [ ] El shape del error coincide con `docs/ERROR_HANDLING_CONTRACT.md`
- [ ] Los errores NO modifican el estado del juego — el estado solo cambia en acciones exitosas

---

### EPIC: Frontend — Game Board

---

#### PTCG — Implement game board layout — Active zones, Bench, Hand, Prize counter

**Qué hay que hacer**
Construir el componente principal del tablero de juego en Angular con todas las zonas correctamente distribuidas.

**Acceptance Criteria**
- [ ] Zona de Pokémon Activo propio y zona del oponente visibles
- [ ] Banca propia (5 slots) y Banca del oponente (5 slots) visibles
- [ ] La mano propia muestra las imágenes de las cartas; la mano del oponente muestra solo un contador numérico
- [ ] Contador de cartas de Premio restantes para ambos jugadores
- [ ] Contador de tamaño de mazo para ambos jugadores
- [ ] Pila de descarte visible para ambos jugadores
- [ ] El layout funciona en resoluciones de 1280×720 y superiores

**Technical Notes**
- La mano del oponente NUNCA muestra el contenido de las cartas — solo el número
- No mutar el estado local — todo el estado viene de las actualizaciones de WebSocket

---

#### PTCG — Implement WebSocket integration on game board

**Qué hay que hacer**
Conectar el tablero al WebSocket y reemplazar el estado local con cada actualización recibida.

**Acceptance Criteria**
- [ ] Se suscribe a `/topic/game/{gameId}/state` al inicializar el componente
- [ ] Reemplaza el estado completo local en cada actualización recibida (sin parcheo parcial)
- [ ] Se suscribe a `/user/queue/errors` y muestra mensajes de error al usuario
- [ ] Se desuscribe al destruir el componente
- [ ] Reconecta automáticamente si la conexión se pierde

**Technical Notes**
- Usar la variable con sufijo `$` para observables: `gameState$`
- El estado recibido reemplaza todo el estado local — nunca mezclar estado local con estado del servidor

---

### EPIC: Frontend — Deck Builder

---

#### PTCG — Implement card search UI — XY1 only

**Qué hay que hacer**
Construir el panel de búsqueda de cartas en el deck builder. Las búsquedas siempre están limitadas a XY1.

**Acceptance Criteria**
- [ ] El input de búsqueda consulta `GET /api/v1/cards?name={query}`
- [ ] Los resultados muestran imagen de la carta, nombre, tipo, HP y subtipo
- [ ] Filtrado por tipo (Pokémon, Entrenador, Energía) disponible
- [ ] Los resultados aparecen dentro de 500ms de dejar de escribir (debounce)
- [ ] No se necesita ningún filtro de XY1 en el frontend — el backend siempre devuelve solo XY1

---

#### PTCG — Implement deck construction interface with live validation feedback

**Qué hay que hacer**
Construir el panel de lista del mazo donde los jugadores agregan/quitan cartas y ven feedback de validación en tiempo real.

**Acceptance Criteria**
- [ ] Las cartas pueden agregarse desde los resultados de búsqueda a la lista del mazo
- [ ] Se muestra el conteo por nombre de carta (ej: Pikachu ×3)
- [ ] Se muestra el total de cartas (ej: 47/60)
- [ ] Agregar una 5ta copia de una carta que no es Energía Básica está bloqueado con error inline
- [ ] Agregar una 2da carta Ace Spec está bloqueado con error inline
- [ ] El botón Guardar está deshabilitado hasta que el mazo tenga exactamente 60 cartas y al menos 1 Pokémon Básico

**Technical Notes**
- La validación del mazo también corre server-side al guardar — la validación frontend es solo UX
- Usar el código de error del servidor para mostrar mensajes específicos, no el mensaje en sí (los mensajes pueden cambiar)

---

### EPIC: Authentication

---

#### PTCG — Implement Angular auth flow — login, register, route guards

**Qué hay que hacer**
Construir las páginas de login y registro y proteger las rutas de juego con Angular route guards que verifican un JWT válido.

**Acceptance Criteria**
- [ ] La página de login envía credenciales y guarda el JWT en memoria (no en localStorage)
- [ ] La página de registro envía y redirige al login al éxito
- [ ] Acceso no autenticado a `/game` o `/deck-builder` redirige a `/login`
- [ ] Token expirado dispara logout y redirección a `/login`

**Technical Notes**
- **No guardar el JWT en localStorage** — usar memoria de la aplicación o cookie httpOnly
- El interceptor de HTTP debe adjuntar el JWT como header `Authorization: Bearer {token}` en cada request

---

---

## Sprint 3 — Semana 3: Integración y Polish

> **Foco**: botones de acción en el tablero, guardado del deck builder, integración end-to-end, bugs.

---

### EPIC: Frontend — Game Board

---

#### PTCG — Implement turn-phase-aware action buttons

**Qué hay que hacer**
Mostrar botones de acción que reflejen qué es legal en la fase del turno actual. Deshabilitar u ocultar botones para acciones no disponibles.

**Acceptance Criteria**
- [ ] Botón Atacar oculto/deshabilitado si: no es el turno del jugador, o la fase es `DRAW`/`BETWEEN_TURNS`, o es el primer turno del jugador que empieza
- [ ] Botón Adjuntar Energía deshabilitado si `energyAttachedThisTurn` es `true`
- [ ] Botón Retirarse deshabilitado si `hasRetreatedThisTurn` es `true` o no hay Pokémon en Banca
- [ ] Botón Jugar Partidario deshabilitado si `supporterPlayedThisTurn` es `true`
- [ ] Botón Evolucionar deshabilitado para Pokémon que entraron en juego este turno
- [ ] El estado de los botones se actualiza inmediatamente al recibir el estado por WebSocket

**Technical Notes**
- La legalidad de las acciones es validada server-side — los botones son solo UX, no seguridad
- Leer los flags del turno directamente del objeto `gameState.currentTurn.flags`

---

### EPIC: Frontend — Deck Builder

---

#### PTCG — Implement deck save, load, and manage screens

**Qué hay que hacer**
Permitir que los jugadores guarden su mazo, carguen mazos existentes para editar y eliminen mazos.

**Acceptance Criteria**
- [ ] Guardar llama a `PUT /api/v1/decks/{id}` con la lista completa de cartas
- [ ] Los errores de validación del servidor se muestran inline (ej: `ACE_SPEC_LIMIT`)
- [ ] La pantalla de lista de mazos muestra todos los mazos guardados con nombre y cantidad de cartas
- [ ] Cargar abre el mazo en el builder para editar
- [ ] Eliminar pide confirmación antes de llamar a `DELETE /api/v1/decks/{id}`

---

### EPIC: Game Engine — Rule Validation (continuación)

---

#### PTCG — Integration test — full game flow end to end

**Qué hay que hacer**
Escribir tests de integración que simulen una partida completa desde el setup hasta las condiciones de victoria, verificando que todos los componentes del Game Engine trabajan correctamente juntos.

**Acceptance Criteria**
- [ ] Test: partida completa desde mulligan hasta victoria por Premios
- [ ] Test: KO de Pokémon-EX → oponente toma 2 Premios
- [ ] Test: Pokémon sin reemplazo en Banca → derrota
- [ ] Test: intento de robar con mazo vacío → derrota
- [ ] Test: todas las condiciones especiales aplicadas y procesadas en orden correcto
- [ ] Test: Muerte Súbita — ambas condiciones de victoria simultáneas
- [ ] Todos los tests pasan con cobertura global ≥ 80%

**Technical Notes**
- Estos tests no deben depender de Spring — usar `new GameEngine()` directamente
- No mockear el estado del juego — construir objetos `GameState` reales con builders
