# Implementation Plan: Auth Module

## Base Stack and Versions
- Spring Boot 4.0.0 / Java 21
- Spring Security 6.x (included in Spring Boot 4)
- JJWT for JWT handling
- BCrypt for password hashing (via Spring Security)
- PostgreSQL + Flyway for migrations
- Lombok + ModelMapper

---

## Gap Analysis of the Original Plan

The original plan (AuthController / AuthService / PlayerRepository / Player entity + DTOs) is correct, but it is **missing critical components** required for a real-world implementation:

| Missing Component | Why It Is Necessary |
|---|---|
| `SecurityConfig` | Configures protected endpoints, JWT filter, and password encoder |
| `JwtUtil` | Generates, validates, and parses JWT tokens |
| `JwtAuthFilter` | Intercepts each request and validates the token |
| `UserDetailsServiceImpl` | Bridge between Spring Security and `PlayerRepository` |
| `ChangePasswordRequest` DTO | Required for the password update endpoint |
| `PlayerService` | Separates Player business logic from Auth logic |
| Flyway Migration | SQL script to create the `players` table |
| `application.properties` | JWT secret, expiration, and datasource configuration |
| `GlobalExceptionHandler` | Consistent error handling (401, 403, 400, etc.) |

---

## Dependencies to Add to `pom.xml`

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

## Package Structure

```text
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

## Flyway Migration

**File:** `src/main/resources/db/migration/V1__create_players_table.sql`

```sql
CREATE TABLE players (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    username VARCHAR(50) UNIQUE NOT NULL,
    password_hash VARCHAR NOT NULL,
    created_at TIMESTAMP DEFAULT NOW(),
    first_login BOOLEAN DEFAULT TRUE
);
```

---

## Configuration Properties

**File:** `src/main/resources/application.properties`

```properties
jwt.secret=<minimum-256-bit-base64-secret>
jwt.expiration-ms=86400000

spring.datasource.url=jdbc:postgresql://localhost:5432/pokemon_db
spring.datasource.username=postgres
spring.datasource.password=postgres
spring.jpa.hibernate.ddl-auto=validate
spring.flyway.enabled=true
```

> Note: In production, `jwt.secret` should come from environment variables, not from properties files.

---

## Entity Layer

### `Player.java`

Fields:
- `id` → `UUID`, `@Id`, `@GeneratedValue(strategy = GenerationType.UUID)`
- `username` → `String`, `@Column(unique = true, nullable = false, length = 50)`
- `passwordHash` → `String`, `@Column(name = "password_hash", nullable = false)`
- `createdAt` → `LocalDateTime`, `@Column(name = "created_at")`
- `firstLogin` → `boolean`, `@Column(name = "first_login")`

Class annotations: `@Entity`, `@Table(name = "players")`, `@Data`, `@Builder`, `@NoArgsConstructor`, `@AllArgsConstructor`.

---

## Repository Layer

### `PlayerRepository.java`

Interface extending `JpaRepository<Player, UUID>`.

Methods:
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

## Component: `JwtUtil.java`

Responsibilities:
- Inject `jwt.secret` and `jwt.expiration-ms`
- Generate JWT tokens
- Extract username
- Validate token signature, expiration, and ownership
- Check expiration claim

---

## Component: `UserDetailsServiceImpl.java`

Responsibilities:
- Load players from the repository
- Throw `UsernameNotFoundException` when necessary
- Return a Spring Security `User` with role `ROLE_PLAYER`

---

## Component: `JwtAuthFilter.java`

Processing flow:
1. Read the `Authorization` header
2. Validate `Bearer ` prefix
3. Extract token
4. Extract username
5. Load user details and validate token
6. Populate the Security Context
7. Continue the filter chain

---

## Component: `SecurityConfig.java`

Required beans:
- `PasswordEncoder`
- `AuthenticationManager`
- `SecurityFilterChain`

Configuration:
- Disable CSRF
- Stateless sessions
- Public endpoints:
   - `POST /api/auth/register`
   - `POST /api/auth/login`
- All other endpoints require authentication
- Register `JwtAuthFilter`
- Return 401 for unauthorized requests

---

## Service Layer

### `AuthService.java`

#### `AuthResponse registerPlayer(RegisterRequest request)`
1. Check whether the username already exists
2. Create and persist a Player entity
3. Generate JWT token
4. Return `AuthResponse`

#### `AuthResponse authenticatePlayer(LoginRequest request)`
1. Authenticate credentials
2. Retrieve Player information
3. Update `firstLogin` when appropriate
4. Generate JWT token
5. Return `AuthResponse`

#### `void invalidateSession(String token)`
- JWT is stateless by nature.
- Simple approach: do nothing and allow expiration.
- Recommended approach: maintain a blacklist or `revoked_tokens` table.

#### `void changePassword(String username, ChangePasswordRequest request)`
1. Load Player
2. Validate current password
3. Encode new password
4. Persist changes

---

## Controller Layer

### `AuthController.java`

| Method | Endpoint | Description |
|---|---|---|
| POST | `/register` | Calls `authService.registerPlayer()` |
| POST | `/login` | Calls `authService.authenticatePlayer()` |
| POST | `/logout` | Calls `authService.invalidateSession()` |
| PUT | `/change-password` | Calls `authService.changePassword()` |

All request bodies use `@Valid @RequestBody`.

Authenticated username:

```java
SecurityContextHolder.getContext().getAuthentication().getName()
```

---

## Error Handling

### `GlobalExceptionHandler.java`

| Exception | HTTP Status | Message |
|---|---|---|
| `UsernameNotFoundException` | 404 | "Player not found" |
| `BadCredentialsException` | 401 | "Invalid credentials" |
| `IllegalArgumentException` | 400 | Exception message |
| `MethodArgumentNotValidException` | 400 | DTO validation errors |
| `Exception` | 500 | "Internal server error" |

Response fields:
- `status`
- `message`
- `timestamp`

---

## Final Module Endpoints

| Method | Endpoint | Authentication Required | Description |
|---|---|---|---|
| POST | `/api/auth/register` | No | Register a new player |
| POST | `/api/auth/login` | No | Login and return JWT |
| POST | `/api/auth/logout` | Yes | Invalidate session |
| PUT | `/api/auth/change-password` | Yes | Change password |

---

## Suggested Implementation Order for Claude Code

1. Add dependencies to `pom.xml`
2. Create Flyway migration
3. Configure `application.properties`
4. Create `Player` entity
5. Create repository
6. Create DTOs
7. Create `JwtUtil`
8. Create `UserDetailsServiceImpl`
9. Create `JwtAuthFilter`
10. Create `SecurityConfig`
11. Create `AuthService`
12. Create `AuthController`
13. Create `GlobalExceptionHandler`
14. Verify application startup and test through Swagger

---

## Additional Considerations

- Ensure compliance with Checkstyle and PMD.
- Add integration tests with `@SpringBootTest` and `MockMvc`.
- Welcome-pack logic should belong to the inventory/cards module.
- Never hardcode JWT secrets in production.
