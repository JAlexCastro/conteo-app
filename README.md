# ConteoApp

Aplicación web Spring MVC con vistas Thymeleaf para administrar productos, stock actual, bodegas/racks/ubicaciones y conteos físicos. Permite importar y exportar información con Excel. Al crear un inventario copia el stock como fotografía inicial; los registros de conteo se validan contra esa fotografía y se agrupan después en resúmenes por bodega y ubicación.

## Ejecución

El proyecto Maven de la raíz es la aplicación completa. Requiere Java 17 y Docker. Copia `.env.example` a `.env`, completa una contraseña local y ejecuta:

```powershell
docker compose up -d postgres
./mvnw spring-boot:run
```

En Windows también puedes usar `mvnw.cmd spring-boot:run`. PostgreSQL queda disponible en `localhost:5433`. Flyway administra las tablas; Hibernate valida el esquema con `ddl-auto=validate`.

Las pruebas de integración requieren Docker:

```powershell
./mvnw test
```

## Migración PostgreSQL en curso

La configuración, el esquema inicial y la persistencia de Stock ya usan PostgreSQL. Los módulos Bodega e Inventario/Conteo todavía conservan almacenamiento en memoria y deben migrarse antes de considerar terminada la persistencia de la aplicación. Los datos que existían solo en memoria no se pueden recuperar ni migrar tras reiniciar el proceso.

## Estado y límites conocidos

- Los servicios guardan datos en mapas en memoria. Reiniciar el proceso borra productos, stock, bodegas e inventarios; una segunda instancia no comparte los datos.
- Las entidades mutables se exponen desde los servicios. Una vista/controlador puede modificar objetos compartidos fuera de las validaciones y sincronización del servicio.
- El avance compara registros históricos con la configuración actual de ubicaciones. El resultado puede cambiar al modificar bodegas después de iniciar un inventario; el porcentaje ahora se limita a 100, pero no se congela el denominador.
- `conteoApp/` contiene un segundo proyecto Maven con solo la clase de arranque y una prueba básica. No es el árbol completo que se ejecuta desde la raíz y puede confundir la compilación desde el directorio equivocado.
- Los controladores no comparten un manejo uniforme de errores: algunas operaciones muestran mensajes y otras dejan que las excepciones lleguen al manejo genérico de Spring.

## Siguiente refactor recomendado

Separar las operaciones de aplicación de los controladores, devolver DTO/copia inmutable en lugar de entidades mutables, centralizar el manejo de errores y definir si `Producto` y `StockItem` son dominios distintos. Para uso con datos reales o varias instancias, reemplazar los mapas por una base relacional y transacciones; definir primero claves e historial para conservar las fotografías de inventario y evitar borrar referencias usadas.
