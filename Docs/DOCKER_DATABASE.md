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

## Cómo levantar la base

### Opción A — automático (recomendado)

Al correr el backend, Maven levanta Docker solo:

```bash
cd BE
mvn spring-boot:run
```

Docker Desktop debe estar **abierto** antes de ejecutar ese comando.

### Opción B — manual

Desde la raíz del proyecto:

```bash
docker compose up -d
```

### Verificar que están corriendo

```bash
docker ps
```

Deberías ver dos contenedores: `tpi-pokemon-postgres` y `tpi-pokemon-pgadmin`.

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
