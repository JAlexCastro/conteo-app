package com.example.conteoApp.database;

import com.example.conteoApp.model.*;
import com.example.conteoApp.service.BodegaService;
import com.example.conteoApp.service.InventarioService;
import com.example.conteoApp.service.StockService;
import com.example.conteoApp.stock.infrastructure.persistence.ProductoJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
class InventoryPersistenceIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired BodegaService bodegaService;
    @Autowired StockService stockService;
    @Autowired InventarioService inventarioService;
    @Autowired ProductoJpaRepository productoRepository;

    @Test
    void persisteBodegaInventarioSnapshotYCantidadFisica() {
        Bodega bodega = new Bodega(null, "Bodega integración", "test", false);
        Bodega savedBodega = bodegaService.guardarBodega(bodega);
        assertNotNull(bodegaService.obtenerBodega(savedBodega.getId()));
        Bodega conRacks = bodegaService.guardarBodega(new Bodega(null, "Bodega con rack", "", true));
        Rack rack = new Rack();
        rack.setCodigo("29");
        rack.setNiveles(new ArrayList<>(List.of(new NivelRack("01", "R3"), new NivelRack("01", "R2"))));
        bodegaService.guardarRack(conRacks.getId(), rack);
        Bodega recargada = bodegaService.obtenerBodega(conRacks.getId());
        assertEquals(2, recargada.getRacks().get(0).getUbicaciones().size());
        assertEquals(2, recargada.getRacks().get(0).getNiveles().size());

        stockService.eliminarTodos();
        StockItem stock = stockService.guardar(new StockItem(null, "INT-1", "Producto integración",
                Formato.UN, new BigDecimal("5"), null, null, null));
        Inventario inventario = inventarioService.crearInventario("Inventario integración");
        assertEquals(1, inventarioService.obtenerInventario(inventario.getId()).getStockInicial().size());

        RegistroConteo registro = new RegistroConteo();
        registro.setId(9999L); // un ID de formulario nunca puede convertirse en una entidad detached
        registro.setBodegaId(savedBodega.getId());
        registro.setNivel("");
        registro.setFila("");
        registro.setPosicion("");
        registro.setDetalles(new ArrayList<>(List.of(new DetalleConteo(
                null, null, null, null, new BigDecimal("4"), null, null))));
        registro.getDetalles().get(0).setStockItemId(stock.getId());
        RegistroConteo guardado = inventarioService.registrarConteo(inventario.getId(), registro, false);
        assertNotEquals(9999L, guardado.getId());

        RegistroConteo actualizacion = new RegistroConteo();
        actualizacion.setBodegaId(savedBodega.getId());
        DetalleConteo detalleActualizado = new DetalleConteo(null, null, null, null,
                new BigDecimal("3"), null, null);
        detalleActualizado.setStockItemId(stock.getId());
        actualizacion.setDetalles(new ArrayList<>(List.of(detalleActualizado)));
        inventarioService.registrarConteo(inventario.getId(), actualizacion, true);

        Inventario recuperado = inventarioService.obtenerInventario(inventario.getId());
        assertEquals(1, inventarioService.listarInventarios().size());
        assertEquals(1, recuperado.getRegistros().size());
        assertEquals(0, new BigDecimal("3").compareTo(
                recuperado.getRegistros().get(0).getDetalles().get(0).getCantidadFisica()));

        stockService.eliminarTodos();
        assertEquals(0, productoRepository.count());
        assertEquals(1, inventarioService.obtenerInventario(inventario.getId()).getStockInicial().size());
    }
}
