# Environment Setup

> Goal: working local environment in under 30 minutes.
> If it takes longer, something in this doc is wrong — fix it and open a PR.

---

## What you need installed

| Tool | Version | Download |
|------|---------|----------|
| JDK | 21 | https://adoptium.net (Temurin 21) |
| Maven | 3.9+ | https://maven.apache.org/download.cgi |
| Node.js | 18+ | https://nodejs.org |
| Angular CLI | 20+ | `npm install -g @angular/cli` |
| Git | Any recent | https://git-scm.com |

PostgreSQL is **not required** for local development — the backend uses an **H2 in-memory database** by default. No external database setup needed to get started.

### Verify before continuing

```bash
java -version        # should print: openjdk 21...
mvn -version         # should print: Apache Maven 3.9...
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

The backend uses **H2 in-memory** for the `dev` profile. No database installation required.

```bash
cd BE

# Install dependencies (skip tests on first install)
mvn clean install -DskipTests

# Start the backend
mvn spring-boot:run
```

**Verify:** `GET http://localhost:8080/actuator/health` → `{"status":"UP"}`

Swagger UI: `http://localhost:8080/swagger-ui.html`

> If you want to connect to a real PostgreSQL for production-like testing, see `BE/src/main/resources/application-prod.properties` and run with `-Dspring.profiles.active=prod`.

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

| Service | URL |
|---------|-----|
| Backend API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| WebSocket endpoint | ws://localhost:8080/ws |
| Frontend | http://localhost:4200 |

---

## Troubleshooting

### `mvn spring-boot:run` fails with compilation errors

```bash
mvn clean install -DskipTests
```

If it still fails, check the Java version: `java -version` must show JDK 21.

### `ng serve` fails with `Cannot find module`

```bash
rm -rf node_modules
npm install
```

### Port already in use

```bash
# Find what's using port 8080 on Windows:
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
# Backend tests
cd BE && mvn test

# Frontend build check
cd FE && ng build --configuration production
```

Both should complete with zero errors before you start working on any feature.
