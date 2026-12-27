package com.example.conteoApp.database;

import com.example.conteoApp.conteo.presentation.dto.ConteoForm;
import com.example.conteoApp.conteo.presentation.dto.DetalleConteoForm;
import com.example.conteoApp.inventario.application.InventarioService;
import com.example.conteoApp.inventario.domain.Inventario;
import com.example.conteoApp.producto.application.ProductoService;
import com.example.conteoApp.producto.domain.Formato;
import com.example.conteoApp.producto.domain.Producto;
import com.example.conteoApp.stock.application.StockService;
import com.example.conteoApp.stock.domain.StockItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class ConteoYCatalogoIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired WebApplicationContext context;
    @Autowired StockService stockService;
    @Autowired ProductoService productoService;
    @Autowired InventarioService inventarioService;
    MockMvc mvc;

    @BeforeEach
    void prepararNavegador() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void laPantallaDeConteoAbreYConservaElProductoTrasUnError() throws Exception {
        StockItem linea = stockService.guardar(item("PAG-1", "Producto de pantalla"));
        Inventario inventario = inventarioService.crearInventario("Inventario de pantalla");
        String url = "/inventarios/" + inventario.getId() + "/conteo";

        mvc.perform(get(url).with(user("contador").roles("CONTADOR")))
                .andExpect(status().isOk());

        DetalleConteoForm detalle = new DetalleConteoForm();
        detalle.setStockItemId(linea.getId());
        ConteoForm pendiente = new ConteoForm();
        pendiente.setDetalles(new ArrayList<>(List.of(detalle)));
        mvc.perform(get(url).with(user("contador").roles("CONTADOR"))
                        .flashAttr("registroPendiente", pendiente))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("PAG-1 - Producto de pantalla")));
    }

    @Test
    void importarCreaCodigosNuevosSinModificarNiEliminarLosExistentes() {
        Producto manual = productoService.crear("MAN-1", "Nombre manual", Formato.KG);
        Producto sinStock = productoService.crear("MAN-2", "Sin stock", Formato.CJ);

        stockService.reemplazarTodos(List.of(
                item("MAN-1", "Nombre del Excel"), item("EXC-1", "Creado por Excel")));

        assertEquals("NOMBRE MANUAL", productoService.obtener(manual.id()).nombre());
        assertEquals(Formato.KG, productoService.obtener(manual.id()).formato());
        assertEquals(1, productoService.buscar("EXC-1").size());

        stockService.eliminarTodos();

        assertEquals(1, productoService.buscar("EXC-1").size());
        assertNotNull(productoService.obtener(sinStock.id()));
    }

    @Test
    void creaProductosDesdeElModuloYRechazaCodigosRepetidos() throws Exception {
        var master = user("master").roles("MASTER");
        mvc.perform(get("/productos").param("nuevo", "true").with(master))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("action=\"/productos/crear\"")));

        mvc.perform(post("/productos/crear").with(master).with(csrf())
                        .param("codigo", "web-1").param("nombre", "Producto web").param("formato", "KG"))
                .andExpect(redirectedUrl("/productos"));
        assertEquals(1, productoService.buscar("WEB-1").size());

        mvc.perform(post("/productos/crear").with(master).with(csrf())
                        .param("codigo", "WEB-1").param("nombre", "Repetido").param("formato", "KG"))
                .andExpect(redirectedUrl("/productos?nuevo=true"))
                .andExpect(flash().attribute("error", "Ya existe un producto con ese código."));
        assertEquals(1, productoService.buscar("WEB-1").size());
    }

    private StockItem item(String codigo, String nombre) {
        return new StockItem(null, codigo, nombre, Formato.UN, BigDecimal.ONE, null, null, null);
    }
}
