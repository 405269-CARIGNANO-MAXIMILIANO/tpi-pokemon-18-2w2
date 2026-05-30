# Docker & Database

> La base de datos corre en Docker. No se instala PostgreSQL localmente.

---

## Contenedores

| Contenedor | Imagen | Puerto |
|------------|--------|--------|
| `tpi-pokemon-postgres` | postgres:15-alpine | `5432` |
| `tpi-pokemon-pgadmin` | dpage/pgadmin4:8 | `5050` |

Los datos persisten en volúmenes nombrados (`postgres-data`, `pgadmin-data`). Detener los contenedores **no borra los datos**.

---

## Requisito previo — archivo `.env`

Antes del primer arranque, crear el archivo `.env` en la **raíz del proyecto** (mismo nivel que `docker-compose.yml`):

```env
PROJECT_NAME=tpi-pokemon
DB_USER=postgres
DB_PASSWORD=postgres
DB_NAME=pokemon_db
DB_PORT=5432
PGADMIN_PORT=5050
```

> El `.env` está en `.gitignore` — cada dev lo crea localmente, no se sube al repo.

---

## Cómo levantar el proyecto

### Opción A — script todo-en-uno (recomendado)

Desde la **raíz del proyecto**, con Docker Desktop abierto:

```powershell
./dev.ps1
```

Este script:
1. Destruye los contenedores existentes (evita conflictos de estado)
2. Crea y levanta los contenedores nuevos, esperando que PostgreSQL esté healthy
3. Arranca el backend con Maven
4. Al hacer **Ctrl+C**, destruye los contenedores automáticamente

### Opción B — levantar Docker manualmente

Desde la raíz del proyecto:

```powershell
docker compose up -d --wait
```

Luego correr el backend desde IntelliJ (botón play) o:

```powershell
cd BE
mvn spring-boot:run
```

> Configurar en IntelliJ el **Before launch → External Tool** con `docker compose up -d --wait` para que el botón play haga todo solo.

### Verificar que están corriendo

```powershell
docker ps
```

Deberías ver dos contenedores: `tpi-pokemon-postgres` y `tpi-pokemon-pgadmin`.

---

## Puerto 8080 ocupado

Si el backend falla con "Port 8080 was already in use":

```powershell
netstat -ano | findstr :8080
taskkill /PID <pid> /F
```

---

## Credenciales de conexión

| Parámetro | Valor |
|-----------|-------|
| Host | `localhost` |
| Puerto | `5432` |
| Base de datos | `pokemon_db` |
| Usuario | `postgres` |
| Contraseña | `postgres` |

---

## Conectar desde DBeaver

1. Abrir DBeaver → **New Database Connection**
2. Seleccionar **PostgreSQL** → Next
3. Completar los campos:

| Campo | Valor |
|-------|-------|
| Host | `localhost` |
| Port | `5432` |
| Database | `pokemon_db` |
| Username | `postgres` |
| Password | `postgres` |

4. Clic en **Test Connection** → debe mostrar "Connected"
5. Clic en **Finish**

### Fix para Windows — error de TimeZone

Si DBeaver tira este error al conectar:

```
FATAL: invalid value for parameter "TimeZone": "America/Buenos_Aires"
```

Solución:

1. Click derecho en la conexión → **Edit Connection**
2. **Edit Driver Settings** (esquina inferior izquierda)
3. Pestaña **Driver Properties**
4. Agregar propiedad: `TimeZone` = `UTC`
5. **OK** → intentar conectar de nuevo

---

## pgAdmin (alternativa web)

URL: `http://localhost:5050`

| Campo | Valor |
|-------|-------|
| Email | `admin@local.com` |
| Contraseña | `admin` |

Para agregar el servidor de PostgreSQL dentro de pgAdmin:

1. Click derecho en **Servers** → **Register** → **Server**
2. Pestaña **General**: Name = `pokemon-local`
3. Pestaña **Connection**:

| Campo | Valor |
|-------|-------|
| Host name/address | `postgres` |
| Port | `5432` |
| Maintenance database | `pokemon_db` |
| Username | `postgres` |
| Password | `postgres` |

> Usar `postgres` como host (nombre del contenedor en la red Docker), no `localhost`.

---

## Comandos útiles

```bash
# Ver los contenedores corriendo
docker ps

# Ver logs de PostgreSQL
docker logs tpi-pokemon-postgres

# Detener los contenedores (los datos se conservan)
docker compose down

# Detener Y borrar los datos (reset completo)
docker compose down -v

# Volver a levantar
docker compose up -d
```

---

## Migraciones

Flyway aplica las migraciones automáticamente al arrancar el backend. No hay que correrlas manualmente.

Ver historial de migraciones aplicadas en DBeaver: tabla `flyway_schema_history`.

Para más detalles sobre las migraciones del proyecto: `FLYWAY_MIGRATIONS.md` (si existe).
