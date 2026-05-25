# Environment Setup

> Goal: working local environment in under 30 minutes.
> If it takes longer, something in this doc is wrong — fix it and open a PR.

---

## What you need installed

| Tool | Version | Download |
|------|---------|----------|
| JDK | 21 | https://adoptium.net (Temurin 21) |
| Maven | 3.9+ | https://maven.apache.org/download.cgi |
| Docker Desktop | Any recent | https://www.docker.com/products/docker-desktop |
| Node.js | 18+ | https://nodejs.org |
| Angular CLI | 20+ | `npm install -g @angular/cli` |
| Git | Any recent | https://git-scm.com |

PostgreSQL corre dentro de **Docker** — no necesitás instalarlo directamente.

### Verify before continuing

```bash
java -version        # should print: openjdk 21...
mvn -version         # should print: Apache Maven 3.9...
docker -version      # should print: Docker version ...
node -version        # should print: v18... or v20...
ng version           # should print: Angular CLI: 20...
git --version        # any version
```

---

## Step 1 — Clone the repository

```bash
git clone https://github.com/<org>/tpi-pokemon-2w2-18.git
cd tpi-pokemon-2w2-18
git checkout develop
```

---

## Step 2 — Backend

El backend usa **PostgreSQL** via Docker. Al correr `mvn spring-boot:run`, Docker levanta automáticamente los contenedores y Flyway ejecuta las migraciones.

**Docker Desktop debe estar abierto** (el daemon activo). Los contenedores los levanta Maven automáticamente.

```bash
cd BE
mvn spring-boot:run
```

Lo que ocurre internamente al ejecutar ese comando:

1. Maven detecta que Docker no está corriendo (o ya lo está) y ejecuta `docker compose up -d`
2. Spring Boot conecta a PostgreSQL en `localhost:5432`
3. Flyway aplica las migraciones pendientes automáticamente
4. La app arranca en el puerto 8080

**Verify:**
- `GET http://localhost:8080/actuator/health` → `{"status":"UP"}`
- `GET http://localhost:8080/ping` → `pong`

Swagger UI: `http://localhost:8080/swagger-ui.html`

> **Nota:** Los tests usan H2 en memoria. Docker no es necesario para correr `mvn test`.

---

## Step 3 — Frontend

```bash
cd FE
npm install
ng serve
```

**Verify:** open `http://localhost:4200` — app loads, no red errors in browser console.

---

## Everything running — port summary

| Service | URL | Credenciales |
|---------|-----|-------------|
| Backend API | http://localhost:8080 | — |
| Swagger UI | http://localhost:8080/swagger-ui.html | — |
| Frontend | http://localhost:4200 | — |
| PostgreSQL | localhost:5432 | user: `postgres` / pass: `postgres` |
| pgAdmin | http://localhost:5050 | admin@local.com / admin |

### Conectar DBeaver a PostgreSQL

| Campo | Valor |
|-------|-------|
| Host | `localhost` |
| Port | `5432` |
| Database | `pokemon_db` |
| Username | `postgres` |
| Password | `postgres` |

> **Windows + DBeaver:** si tira error `FATAL: invalid value for parameter 'TimeZone'`, ir a
> Edit Connection → Edit Driver Settings → Driver Properties → agregar `TimeZone = UTC`.

---

## Troubleshooting

### Docker no levanta al correr `mvn spring-boot:run`

Docker Desktop debe estar **instalado y abierto** (el daemon tiene que estar activo). El plugin levanta los contenedores solo, pero necesita que el daemon de Docker esté corriendo.

```bash
docker ps   # si este comando responde, Docker está activo
```

### Borrar y recrear los contenedores (reset completo)

```bash
# Desde la raiz del proyecto
docker compose down -v   # CUIDADO: borra los datos
docker compose up -d
```

### `mvn spring-boot:run` falla con errores de compilacion

```bash
mvn clean install -DskipTests
```

Si sigue fallando, verificar la version de Java: `java -version` debe mostrar JDK 21.

### `ng serve` fails with `Cannot find module`

```bash
rm -rf node_modules
npm install
```

### Port already in use

```bash
# Windows:
netstat -ano | findstr :8080

# macOS/Linux:
lsof -i :8080
```

Kill the process or change the port in `BE/src/main/resources/application.properties`:

```properties
server.port=8081
```

---

## Making sure everything is wired

Run this after setup to confirm the full stack works:

```bash
# Backend tests (usan H2, no requieren Docker)
cd BE && mvn test

# Frontend build check
cd FE && ng build --configuration production
```

Both should complete with zero errors before you start working on any feature.
