# ConteoApp

Aplicación web Spring MVC con vistas Thymeleaf para administrar productos, stock actual, bodegas/racks/ubicaciones y conteos físicos. Permite importar y exportar información con Excel. Al crear un inventario copia el stock como fotografía inicial; los registros de conteo se validan contra esa fotografía y se agrupan después en resúmenes por bodega y ubicación.

## Ejecución

El proyecto Maven de la raíz es la aplicación completa. Requiere Java 17 y Docker. Copia `.env.example` a `.env`, configura `MASTER_USERNAME` y una contraseña local segura en `MASTER_PASSWORD`, y ejecuta:

```powershell
docker compose up -d postgres
./mvnw spring-boot:run
```

En Windows también puedes usar `mvnw.cmd spring-boot:run`. PostgreSQL queda disponible en `localhost:5433`. Flyway administra las tablas; Hibernate valida el esquema con `ddl-auto=validate`.

Las pruebas de integración requieren Docker y ejecutan PostgreSQL 17 mediante Testcontainers:

```powershell
./mvnw test
```

## Persistencia y accesos

Stock, productos, bodegas/racks/ubicaciones, inventarios, snapshots, conteos, usuarios y auditoría usan PostgreSQL. Flyway aplica las migraciones V1–V7 y Hibernate valida el esquema con `ddl-auto=validate`. Cada inventario conserva una fotografía independiente del stock. V7 exige que cada línea del snapshot tenga como máximo un detalle de conteo por inventario; si encuentra duplicados históricos, detiene la migración sin borrar datos para que se revisen antes de continuar.

El primer usuario MASTER se inicializa con `MASTER_USERNAME` y `MASTER_PASSWORD`. La aplicación falla al iniciar si faltan, para evitar desplegarla sin una cuenta administrativa. Las contraseñas se guardan con BCrypt. MASTER y FISCALIZADOR administran la aplicación; CONTADOR solo registra conteos.

El pool HikariCP se configura con diez conexiones por defecto. Los conteos llevan el identificador del usuario y dejan auditoría. PostgreSQL evita duplicar una ubicación dentro del inventario; el segundo intento recibe el flujo de conflicto existente. La suscripción STOMP publica cambios después de confirmar la transacción y el navegador vuelve a consultar PostgreSQL al reconectarse.

## Estado y límites conocidos

- Las pantallas y controladores existentes conservan su organización anterior; la migración a paquetes por funcionalidad sigue pendiente.
- La sincronización en tiempo real informa y vuelve a cargar el estado persistido; el conteo sigue siendo una operación REST transaccional.
- El avance compara registros históricos con la configuración actual de ubicaciones. El resultado puede cambiar al modificar bodegas después de iniciar un inventario; el porcentaje ahora se limita a 100, pero no se congela el denominador.
- `conteoApp/` contiene un segundo proyecto Maven con solo la clase de arranque y una prueba básica. No es el árbol completo que se ejecuta desde la raíz y puede confundir la compilación desde el directorio equivocado.
- Los controladores no comparten un manejo uniforme de errores: algunas operaciones muestran mensajes y otras dejan que las excepciones lleguen al manejo genérico de Spring.

## Usuario inicial

No uses una contraseña de ejemplo en un entorno compartido. Configura los valores de `MASTER_USERNAME` y `MASTER_PASSWORD` en `.env` antes del primer inicio y conserva esa contraseña en un gestor seguro.
