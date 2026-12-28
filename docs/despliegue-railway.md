# Despliegue en Railway

La aplicación y PostgreSQL van en el mismo proyecto de Railway. Cada `git push` a `main` publica la versión nueva.

## Variables del servicio conteo-app

| Variable | Valor |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `produccion` |
| `DB_HOST` | `${{Postgres.PGHOST}}` |
| `DB_PORT` | `${{Postgres.PGPORT}}` |
| `DB_NAME` | `${{Postgres.PGDATABASE}}` |
| `DB_USER` | `${{Postgres.PGUSER}}` |
| `DB_PASSWORD` | `${{Postgres.PGPASSWORD}}` |
| `MASTER_USERNAME` | usuario inicial |
| `MASTER_PASSWORD` | clave de 12 a 72 caracteres |
| `SERVER_PORT` | `8080` |
| `JAVA_TOOL_OPTIONS` | `-Duser.timezone=America/Santiago -XX:MaxRAMPercentage=60` |

El perfil `produccion` activa las cookies seguras, así que solo permite iniciar sesión por HTTPS. No usarlo en el equipo local.

`MASTER_USERNAME` y `MASTER_PASSWORD` solo se usan si no existe un MASTER activo. Cambiarlas después no modifica la cuenta.

## Publicar

1. Agregar las variables y presionar **Deploy**.
2. Comprobar en **Deploy Logs** la línea `Started ConteoAppApplication`.
3. En **Settings → Networking**, generar el dominio con el puerto `8080`.
4. Entrar con el usuario MASTER, importar los Excel de racks y de stock, y crear las cuentas.

Mantener una sola réplica: las sesiones y los avisos en tiempo real se guardan en la memoria de la aplicación.
