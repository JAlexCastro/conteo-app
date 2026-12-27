package com.example.conteoApp.database;

import com.example.conteoApp.producto.domain.Formato;
import com.example.conteoApp.stock.domain.StockItem;
import com.example.conteoApp.stock.application.StockService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class StockPersistenceIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private StockService stockService;

    @Test
    void conservaIdsDeLineasAunqueElCodigoSeRepita() {
        stockService.eliminarTodos();
        StockItem first = new StockItem(null, "REP-01", "Producto repetible", Formato.UN,
                new BigDecimal("3.000"), null, "LOTE-A", null);
        StockItem second = new StockItem(null, "REP-01", "Producto repetible", Formato.UN,
                new BigDecimal("8.000"), null, "LOTE-B", null);

        StockItem savedFirst = stockService.guardar(first);
        StockItem savedSecond = stockService.guardar(second);

        assertNotEquals(savedFirst.getId(), savedSecond.getId());
        assertEquals(2, stockService.buscar("rep-01").size());
        assertEquals(new BigDecimal("8.000"), stockService.obtener(savedSecond.getId()).getCantidad());
    }
}
