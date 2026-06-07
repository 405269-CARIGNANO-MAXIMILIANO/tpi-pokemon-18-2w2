# Plan de Implementación: Módulo Auth

## Stack y versiones base
- Spring Boot 4.0.0 / Java 21
- Spring Security 6.x (incluido en Spring Boot 4)
- JJWT para JWT
- BCrypt para hashing de contraseñas (via Spring Security)
- PostgreSQL + Flyway para migraciones
- Lombok + ModelMapper

---

## Análisis de brechas del plan original

El plan original (AuthController / AuthService / PlayerRepository / Player entity + DTOs) es correcto pero **le faltan piezas críticas** para una implementación real:

| Componente faltante | Por qué es necesario |
|---|---|
| `SecurityConfig` | Configura qué endpoints proteger, el filtro JWT y el password encoder |
| `JwtUtil` | Genera, valida y parsea tokens JWT |
| `JwtAuthFilter` | Filtro que intercepta cada request y valida el token |
| `UserDetailsServiceImpl` | Puente entre Spring Security y `PlayerRepository` |
| `ChangePasswordRequest` DTO | Para el endpoint de update de password |
| `PlayerService` | Separar lógica de negocio de Player de la lógica de Auth |
| Migración Flyway | Script SQL para crear la tabla `players` |
| `application.properties` | Propiedades de JWT secret, expiration, datasource |
| `GlobalExceptionHandler` | Manejo uniforme de errores (401, 403, 400, etc.) |

---

## Dependencias a agregar al `pom.xml`

```xml
<!-- Spring Security -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>

<!-- JJWT (JWT) -->
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-api</artifactId>
    <version>0.12.6</version>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-impl</artifactId>
    <version>0.12.6</version>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-jackson</artifactId>
    <version>0.12.6</version>
    <scope>runtime</scope>
</dependency>
```

---

## Estructura de paquetes

```
src/main/java/ar/edu/utn/frc/tup/piii/
├── config/
│   └── SecurityConfig.java
├── controller/
│   └── AuthController.java
├── dto/
│   ├── RegisterRequest.java
│   ├── LoginRequest.java
│   ├── ChangePasswordRequest.java
│   └── AuthResponse.java
├── entity/
│   └── Player.java
├── exception/
│   └── GlobalExceptionHandler.java
├── filter/
│   └── JwtAuthFilter.java
├── repository/
│   └── PlayerRepository.java
├── security/
│   └── UserDetailsServiceImpl.java
└── service/
    ├── AuthService.java
    └── JwtUtil.java
```

---

## Migración Flyway

**Archivo:** `src/main/resources/db/migration/V1__create_players_table.sql`

```sql
CREATE TABLE players (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    username    VARCHAR(50) UNIQUE NOT NULL,
    password_hash VARCHAR   NOT NULL,
    created_at  TIMESTAMP   DEFAULT NOW(),
    first_login BOOLEAN     DEFAULT TRUE
);
```

---

## Propiedades de configuración

**Archivo:** `src/main/resources/application.properties`

Agregar las siguientes propiedades:

```properties
# JWT
jwt.secret=<clave-secreta-minimo-256-bits-base64>
jwt.expiration-ms=86400000

# Datasource PostgreSQL
spring.datasource.url=jdbc:postgresql://localhost:5432/pokemon_db
spring.datasource.username=postgres
spring.datasource.password=postgres
spring.jpa.hibernate.ddl-auto=validate
spring.flyway.enabled=true
```

> **Nota:** En producción, el `jwt.secret` debe venir de variables de entorno, no del properties.

---

## Capa de Entity

### `Player.java`

Campos:
- `id` → `UUID`, `@Id`, `@GeneratedValue(strategy = GenerationType.UUID)`
- `username` → `String`, `@Column(unique = true, nullable = false, length = 50)`
- `passwordHash` → `String`, `@Column(name = "password_hash", nullable = false)`
- `createdAt` → `LocalDateTime`, `@Column(name = "created_at")`
- `firstLogin` → `boolean`, `@Column(name = "first_login")`

Anotaciones de clase: `@Entity`, `@Table(name = "players")`, `@Data`, `@Builder`, `@NoArgsConstructor`, `@AllArgsConstructor` (Lombok)

---

## Capa de Repository

### `PlayerRepository.java`

Interfaz que extiende `JpaRepository<Player, UUID>`.

Métodos a declarar:
- `Optional<Player> findByUsername(String username)`
- `boolean existsByUsername(String username)`

---

## DTOs

### `RegisterRequest.java`
- `username` → `@NotBlank`, `@Size(min=3, max=50)`
- `password` → `@NotBlank`, `@Size(min=6)`

### `LoginRequest.java`
- `username` → `@NotBlank`
- `password` → `@NotBlank`

### `ChangePasswordRequest.java`
- `currentPassword` → `@NotBlank`
- `newPassword` → `@NotBlank`, `@Size(min=6)`

### `AuthResponse.java`
- `token` → `String`
- `username` → `String`
- `firstLogin` → `boolean`

---

## Componente: `JwtUtil.java`

Anotación: `@Component`

Responsabilidades:
- Inyectar `jwt.secret` y `jwt.expiration-ms` via `@Value`
- `String generateToken(String username)` → genera un JWT firmado con HMAC-SHA256, incluye `username` como subject y fecha de expiración
- `String extractUsername(String token)` → parsea el token y extrae el subject
- `boolean isTokenValid(String token, UserDetails userDetails)` → verifica firma, expiración y que el username coincida
- `boolean isTokenExpired(String token)` → verifica la claim `exp`

> Internamente usa `Jwts.builder()` y `Jwts.parser()` de JJWT 0.12.x

---

## Componente: `UserDetailsServiceImpl.java`

Anotación: `@Service`, implementa `UserDetailsService`

Responsabilidades:
- Inyectar `PlayerRepository`
- `loadUserByUsername(String username)` → busca el Player, si no existe lanza `UsernameNotFoundException`, si existe retorna un `User` de Spring Security con `username`, `passwordHash` y rol `ROLE_PLAYER`

---

## Componente: `JwtAuthFilter.java`

Extiende `OncePerRequestFilter`

Lógica `doFilterInternal`:
1. Leer el header `Authorization`
2. Si no existe o no empieza con `Bearer `, continuar la cadena de filtros sin autenticar
3. Extraer el token (substring post `"Bearer "`)
4. Extraer el username con `JwtUtil.extractUsername()`
5. Si username no es null y no hay autenticación en el `SecurityContext`:
    - Cargar `UserDetails` via `UserDetailsServiceImpl`
    - Validar el token con `JwtUtil.isTokenValid()`
    - Si válido, crear `UsernamePasswordAuthenticationToken` y setear en `SecurityContextHolder`
6. Continuar la cadena de filtros

---

## Componente: `SecurityConfig.java`

Anotación: `@Configuration`, `@EnableWebSecurity`

Beans a definir:

**`PasswordEncoder passwordEncoder()`**
→ retorna `new BCryptPasswordEncoder()`

**`AuthenticationManager authenticationManager(AuthenticationConfiguration config)`**
→ retorna `config.getAuthenticationManager()`

**`SecurityFilterChain filterChain(HttpSecurity http)`**
Configuración:
- Deshabilitar CSRF (API REST stateless)
- Política de sesión: `STATELESS`
- Rutas públicas (permit all): `POST /api/auth/register`, `POST /api/auth/login`
- Todo lo demás: `authenticated()`
- Agregar `JwtAuthFilter` antes de `UsernamePasswordAuthenticationFilter`
- Configurar `exceptionHandling` con respuesta 401 para accesos no autorizados

---

## Capa de Service

### `AuthService.java`

Anotación: `@Service`

Dependencias inyectadas: `PlayerRepository`, `PasswordEncoder`, `AuthenticationManager`, `JwtUtil`

**`AuthResponse registerPlayer(RegisterRequest request)`**
1. Verificar que el username no exista con `PlayerRepository.existsByUsername()` → si existe lanzar excepción `400 Bad Request`
2. Crear entidad `Player` con `passwordHash = passwordEncoder.encode(request.getPassword())`, `firstLogin = true`, `createdAt = LocalDateTime.now()`
3. Guardar con `PlayerRepository.save()`
4. Generar token JWT con `JwtUtil.generateToken(username)`
5. Retornar `AuthResponse` con el token, username y `firstLogin = true`

**`AuthResponse authenticatePlayer(LoginRequest request)`**
1. Autenticar con `AuthenticationManager.authenticate(new UsernamePasswordAuthenticationToken(username, password))` → Spring Security lanza excepción automáticamente si falla
2. Buscar el `Player` por username para obtener el flag `firstLogin`
3. Si `firstLogin` es `true`: actualizar a `false` y guardar (la lógica del sobre de bienvenida va aquí o en el servicio correspondiente)
4. Generar token JWT
5. Retornar `AuthResponse` con token, username y el valor original de `firstLogin`

**`void invalidateSession(String token)`**
- Spring Security con JWT es stateless; la invalidación real requiere una blacklist.
- Opción simple: responder 200 OK sin hacer nada (el token expira solo).
- Opción recomendada: mantener un `Set<String>` en memoria o tabla `revoked_tokens` en BD, y en `JwtAuthFilter` verificar si el token está revocado.
- Documentar la decisión tomada.

**`void changePassword(String username, ChangePasswordRequest request)`**
1. Buscar `Player` por username
2. Verificar que `currentPassword` coincida con `passwordHash` usando `passwordEncoder.matches()`
3. Si no coincide lanzar `400 Bad Request`
4. Hashear la nueva password y actualizar la entidad
5. Guardar

---

## Capa de Controller

### `AuthController.java`

Anotación: `@RestController`, `@RequestMapping("/api/auth")`, `@Tag(name = "Auth")` (OpenAPI)

| Método | Endpoint | Anotación | Descripción |
|---|---|---|---|
| POST | `/register` | `@PostMapping` | Llama `authService.registerPlayer()` |
| POST | `/login` | `@PostMapping` | Llama `authService.authenticatePlayer()` |
| POST | `/logout` | `@PostMapping` | Extrae token del header y llama `authService.invalidateSession()` |
| PUT | `/change-password` | `@PutMapping` | Extrae username del `SecurityContext`, llama `authService.changePassword()` |

Todos los request bodies usan `@Valid @RequestBody`.

Para `/logout` y `/change-password`, el username autenticado se obtiene de:
```java
SecurityContextHolder.getContext().getAuthentication().getName()
```

---

## Manejo de errores

### `GlobalExceptionHandler.java`

Anotación: `@RestControllerAdvice`

Excepciones a manejar:

| Excepción | HTTP Status | Mensaje |
|---|---|---|
| `UsernameNotFoundException` | 404 | "Player not found" |
| `BadCredentialsException` | 401 | "Invalid credentials" |
| `IllegalArgumentException` | 400 | Mensaje de la excepción |
| `MethodArgumentNotValidException` | 400 | Errores de validación del DTO |
| `Exception` (catch-all) | 500 | "Internal server error" |

Retorna un objeto JSON con campos `status`, `message` y `timestamp`.

---

## Endpoints finales del módulo

| Método | Endpoint | Auth requerida | Descripción |
|---|---|---|---|
| POST | `/api/auth/register` | No | Registro de nuevo jugador |
| POST | `/api/auth/login` | No | Login, retorna JWT |
| POST | `/api/auth/logout` | Sí (Bearer token) | Invalida sesión |
| PUT | `/api/auth/change-password` | Sí (Bearer token) | Cambia la contraseña |

---

## Orden de implementación sugerido para Claude Code

1. Agregar dependencias en `pom.xml`
2. Crear migración Flyway `V1__create_players_table.sql`
3. Agregar propiedades en `application.properties`
4. Crear entidad `Player`
5. Crear `PlayerRepository`
6. Crear todos los DTOs
7. Crear `JwtUtil`
8. Crear `UserDetailsServiceImpl`
9. Crear `JwtAuthFilter`
10. Crear `SecurityConfig`
11. Crear `AuthService`
12. Crear `AuthController`
13. Crear `GlobalExceptionHandler`
14. Verificar que la app levanta y testear con los endpoints en Swagger (`/swagger-ui.html`)

---

## Consideraciones adicionales

- **Checkstyle / PMD:** Asegurar Javadoc en clases y métodos públicos, y que los nombres de métodos/variables cumplen las reglas del proyecto.
- **Tests:** No incluidos en este plan pero se sugiere al menos un test de integración para cada endpoint usando `@SpringBootTest` y `MockMvc`.
- **Sobre de bienvenida:** La lógica de entrega del sobre cuando `firstLogin == true` debe implementarse en el módulo de inventario/cartas; el módulo Auth solo expone el flag en el `AuthResponse`.
- **JWT secret en producción:** Usar variables de entorno o un vault, nunca hardcodeado en el `.properties` commiteado.