package com.example.conteoApp.database;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
class FlywaySchemaIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17");

    @Test
    void migraEsquemaYPermiteLineasDeStockConCodigoRepetido() throws Exception {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load()
                .migrate();

        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             Statement statement = connection.createStatement()) {
            ResultSet tables = statement.executeQuery("""
                    SELECT count(*) FROM information_schema.tables
                    WHERE table_schema = 'public'
                      AND table_name IN ('producto', 'stock_item', 'inventario',
                          'inventario_snapshot', 'conteo', 'detalle_conteo', 'bodega', 'rack', 'ubicacion')
                    """);
            tables.next();
            assertEquals(9, tables.getInt(1));

            statement.executeUpdate("INSERT INTO producto(codigo, nombre, formato) VALUES ('A-01', 'Producto A', 'UN')");
            statement.executeUpdate("INSERT INTO stock_item(producto_id, cantidad) SELECT id, 4 FROM producto WHERE codigo = 'A-01'");
            statement.executeUpdate("INSERT INTO stock_item(producto_id, cantidad) SELECT id, 9 FROM producto WHERE codigo = 'A-01'");

            ResultSet rows = statement.executeQuery("SELECT count(*) FROM stock_item");
            rows.next();
            assertEquals(2, rows.getInt(1));

            ResultSet constraints = statement.executeQuery("""
                    SELECT count(*) FROM information_schema.table_constraints
                    WHERE table_schema = 'public' AND constraint_type = 'FOREIGN KEY'
                    """);
            constraints.next();
            assertTrue(constraints.getInt(1) >= 8);
        }
    }
}
