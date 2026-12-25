# Diagnóstico y plan de migración

## Diagnóstico del código actual

- La aplicación ejecutable es el Maven de la raíz (`conteoApp/` es un proyecto de arranque incompleto que no contiene las funciones de la aplicación).
- Java 17, Spring Boot, Spring MVC, Thymeleaf y Apache POI ya están configurados. No hay dependencias de JPA, JDBC, PostgreSQL, Flyway ni Bean Validation.
- `StockService`, `BodegaService` e `InventarioService` mantienen mapas mutables en memoria y generan IDs locales. Los registros desaparecen al reiniciar y no se comparten entre procesos.
- `StockItem` representa una línea de stock e incluye datos descriptivos de producto. La clave de esa línea es su ID; el código puede repetirse. El módulo Productos edita estas líneas importadas.
- `InventarioService` crea el snapshot copiando cada línea de stock y valida que los detalles de conteo se refieran a una línea de ese snapshot. También valida el estado del inventario y la ubicación.
- `BodegaService` mantiene bodegas, racks y ubicaciones como agregados anidados. Una ubicación de rack es la pareja ROW/posición; `NivelRack` refleja esas parejas en formularios y puede repetir una ROW.
- `ResumenBodegaService` y `ComparacionInventarioService` calculan vistas derivadas; sus modelos no necesitan tablas propias.
- Los controladores coordinan servicios, enlazan objetos de dominio directamente desde formularios y construyen atributos de vista. Excel se lee/escribe en servicios separados.
- No hay dependencias circulares directas. Sí hay acoplamiento de casos de uso: inventarios llaman a stock y bodegas, y reportes llaman a inventarios/bodegas. Los controladores y servicios dependen de implementaciones concretas.
- No hay DTOs de entrada/salida formales ni un manejo global uniforme de errores. Las reglas de validación se reparten entre servicios y controladores.
- Las vistas están mayormente planas en `templates/`; CSS y JS están organizados por pantalla, pero no por componente/base. Thymeleaf y JavaScript comparten nombres de campos que deben conservarse durante el traslado.

## Esquema relacional propuesto

- `producto`: catálogo de identidad del producto, con código único, nombre, formato, fecha de creación y estado.
- `stock_item`: una fila por existencia, con ID propio, FK a producto, cantidad y campos opcionales de bodega/lote/ubicación. Varias filas pueden apuntar al mismo producto.
- `bodega`, `rack` y `ubicacion`: bodegas con racks opcionales; una ubicación de rack es una fila y posición. Las ubicaciones directas pertenecen a una bodega sin racks.
- `inventario`: nombre, estado y fechas, más una columna `version` para concurrencia optimista.
- `inventario_snapshot`: una fila por `stock_item` original, con FK a producto y copias inmutables de código, descripción, formato, cantidad y datos opcionales de ubicación/lote; el ID original de stock se guarda como dato histórico, no como FK que pueda romperse al reemplazar stock.
- `conteo`: inventario, ubicación y metadatos del equipo. Un índice único funcional garantiza una sola fila por ubicación e inventario incluso cuando rack/nivel/fila/posición son nulos.
- `detalle_conteo`: conteo, FK a snapshot, lote opcional, cantidad obligatoria, vencimiento opcional y observaciones.

Los resúmenes y comparaciones se calculan desde stock, snapshots y conteos. No se duplican como tablas. Flyway crea el esquema desde cero: como el sistema actual solo guarda memoria, no hay una fuente persistente de la que se pueda migrar automáticamente el contenido de sesiones anteriores.

## Etapas

1. Inventariar rutas, formularios, recursos y reglas; baseline de compilación.
2. Crear módulos por funcionalidad (`producto`, `stock`, `bodega`, `inventario`, `conteo`, `reporte`, `shared`) con capas `presentation`, `application`, `domain` e `infrastructure`.
3. Añadir PostgreSQL 17, configuración por variables de entorno, Compose, pool Hikari, JPA, validación, transacciones y Flyway (`ddl-auto=validate`).
4. Implementar entidades, repositorios/adaptadores y restricciones SQL, preservando IDs de línea y snapshots.
5. Adaptar casos de uso y controladores con DTOs/mapper; conservar rutas, importaciones Excel, comparación, resúmenes y vistas.
6. Organizar plantillas y recursos estáticos por módulo sin rediseñar pantallas.
7. Agregar pruebas de negocio, persistencia e integración PostgreSQL/Testcontainers; compilar y ejecutar lo que permita el entorno.

## Verificación y operación

### Trabajo aplicado en esta rama

- Maven mantiene Java 17 y agrega JPA, Bean Validation, PostgreSQL, Flyway y Testcontainers.
- `compose.yaml`, `.env.example` y `application.properties` definen PostgreSQL 17, el puerto 5433, Hikari, `ddl-auto=validate` y configuración por variables. `.env` se ignora en Git.
- Flyway V1 crea el modelo relacional y V2 agrega el control de concurrencia optimista del catálogo.
- `StockService` ya no usa mapas: delega por un puerto a un adaptador JPA. Las líneas de stock mantienen ID independiente y pueden compartir código de producto.
- La entidad de producto y las líneas de stock tienen `@Version` para evitar sobrescrituras concurrentes silenciosas.
- Testcontainers cubre migración y persistencia de líneas con código repetido.

Se verificó `mvnw compile`, `mvnw test` con Testcontainers/PostgreSQL 17.12 y el arranque local contra `localhost:5433`; Flyway aplicó V1/V2 y Hibernate validó las entidades de Producto/Stock.

### Pendiente antes de considerar terminada la migración

`BodegaService` e `InventarioService` siguen manteniendo estado en memoria. Aunque sus tablas y relaciones ya existen, todavía no se usan desde los casos de uso ni se han migrado los controladores a DTOs. Por eso no debe usarse todavía como persistencia integral: bodegas, inventarios y conteos se perderían al reiniciar. La siguiente etapa es migrar esos agregados, empezando por bodegas y ubicaciones, y luego inventarios/snapshots/conteos dentro de transacciones. Las rutas y formularios deben conservarse durante esa migración.

Las credenciales se leen desde variables de entorno o un `.env` local ignorado por Git; `.env.example` solo lleva valores de ejemplo. El contenido histórico almacenado solo en memoria no tiene fuente disponible para migración automática.
