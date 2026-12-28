# Arquitectura y migración a PostgreSQL

## Diagnóstico inicial

La aplicación partía de servicios que mantenían stock, bodegas e inventarios en colecciones en memoria. Controladores enlazaban entidades directamente desde formularios y las clases de varias funcionalidades estaban agrupadas en paquetes globales. Al reiniciar el proceso, se perdían los datos operativos.

El sistema ya tenía reglas importantes que se conservaron: una línea de stock tiene identidad propia aunque se repita el código; cada inventario crea un snapshot independiente; los conteos se validan contra ese snapshot y la ubicación; algunas bodegas no usan racks; y el inventario cerrado no acepta escrituras.

## Arquitectura aplicada

El código se organiza por funcionalidad bajo `com.example.conteoApp`:

- `producto`, `stock`, `inventario`, `conteo`, `bodega`, `reporte`, `usuario` y `shared`.
- Cada módulo separa `presentation`, `application`, `domain` e `infrastructure` donde aporta una frontera real.
- Formularios de producto, inventario, conteo y bodega usan DTOs de entrada. Los servicios de producto y stock dependen de puertos de dominio con adaptadores JPA.
- El registro y corrección de conteos está en `ConteoService`; el ciclo de vida y snapshot del inventario está en `InventarioService` y `InventarioFactory`.
- Las entidades existentes conservan mapeo JPA para evitar reconstruir reglas y relaciones ya probadas. Es una arquitectura hexagonal ligera, no una capa de dominio libre de anotaciones JPA.

Las vistas se agrupan en `templates/{productos,stock,inventarios,conteos,bodegas,reportes,usuarios}`. CSS y JavaScript se agrupan en `static/css/{base,pages}` y `static/js/{components,pages}`. Se preservan rutas y pantallas, incluido `conteo.html` como una sola vista. Los formularios de la vista de administración de usuarios y sus tablas se adaptan a pantallas angostas.

## Persistencia e integridad

- PostgreSQL 17, Spring Data JPA/Hibernate, HikariCP, Bean Validation, transacciones y Flyway.
- Configuración de conexión por `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER` y `DB_PASSWORD`; el perfil local usa puerto 5433. Las credenciales reales no se guardan en código.
- `ddl-auto=validate`; las tablas se crean mediante migraciones versionadas V1–V9.
- `stock_item` tiene ID propio y referencia el catálogo `producto`. Importar/reemplazar/eliminar stock opera sobre sus líneas; Productos edita el catálogo existente sin importar o exportar stock.
- Cada inventario conserva sus snapshots, incluso después de cambios en stock.
- Los usuarios se almacenan con contraseña BCrypt, roles MASTER/FISCALIZADOR/CONTADOR, desactivación lógica y usuario autenticado asociado a la auditoría del conteo.
- `@Version`, bloqueos pesimistas en operaciones exclusivas y restricciones únicas protegen modificaciones. La restricción por ubicación mantiene un solo conteo en cada posición de rack (V9 excluye las bodegas a piso); un segundo escritor recibe conflicto y no sobrescribe el primero. Desde V8 un producto puede contarse en varias ubicaciones y sus cantidades se suman.
- STOMP/WebSocket publica el evento de conteo después del commit. REST y PostgreSQL siguen siendo la fuente de verdad.
- Factory y eventos de inventario dejan explícitas la creación del snapshot y los puntos de extensión de ciclo de vida.

## Funcionalidad conservada

Se mantienen las rutas de stock, importación/exportación Excel, edición del catálogo de productos, administración de bodegas/racks/ubicaciones, creación/cierre/consulta de inventarios, conteos físicos, correcciones autorizadas, reportes, comparación y sincronización en vivo. Las reglas para bodegas con y sin racks permanecen en el caso de uso de conteo. No se añadió una nueva regla de negocio para ubicación.

## Verificación

La aplicación se compila con Java 17. Las pruebas de integración usan Testcontainers con PostgreSQL 17 y ejecutan Flyway desde cero. `InventoryPersistenceIntegrationTest` verifica persistencia, snapshots, roles, auditoría, diez conteos en paralelo en registros distintos, conflicto entre escritores sobre una misma línea y cierre concurrente del inventario. Las demás pruebas cubren esquema y persistencia de stock.

Antes de desplegar una base que ya tenga datos, validar V7: la migración falla de forma intencional si ya existen más de un detalle vigente por snapshot; no borra ni decide cuál registro conservar.

## Operación local

Configura las variables de base de datos y `MASTER_USERNAME`/`MASTER_PASSWORD` en un `.env` ignorado por Git y levanta PostgreSQL con Docker Compose. La contraseña inicial MASTER requiere 12–128 caracteres y se guarda solamente como BCrypt. El contenido que existió únicamente en memoria antes de PostgreSQL no tiene una fuente persistente para recuperarlo.
