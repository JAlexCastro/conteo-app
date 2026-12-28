package com.example.conteoApp.database;

import com.example.conteoApp.bodega.application.BodegaService;
import com.example.conteoApp.bodega.domain.Bodega;
import com.example.conteoApp.conteo.application.ConteoService;
import com.example.conteoApp.conteo.domain.DetalleConteo;
import com.example.conteoApp.conteo.domain.RegistroConteo;
import com.example.conteoApp.inventario.application.InventarioService;
import com.example.conteoApp.producto.domain.Formato;
import com.example.conteoApp.reporte.application.ComparacionInventarioService;
import com.example.conteoApp.reporte.domain.ConteoProducto;
import com.example.conteoApp.stock.application.StockService;
import com.example.conteoApp.stock.domain.StockItem;
import com.example.conteoApp.usuario.domain.RolUsuario;
import com.example.conteoApp.usuario.domain.UsuarioEntity;
import com.example.conteoApp.usuario.infrastructure.persistence.UsuarioJpaRepository;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class ComparacionYAccesosIntegrationTest {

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
    @Autowired BodegaService bodegaService;
    @Autowired InventarioService inventarioService;
    @Autowired ConteoService conteoService;
    @Autowired ComparacionInventarioService comparacionService;
    @Autowired UsuarioJpaRepository usuarioRepository;
    MockMvc mvc;

    @BeforeEach
    void prepararNavegador() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void sumaElMismoProductoContadoEnVariasUbicaciones() throws Exception {
        usuarioRepository.save(new UsuarioEntity("ana", "sin-uso", RolUsuario.CONTADOR));
        usuarioRepository.save(new UsuarioEntity("luis", "sin-uso", RolUsuario.CONTADOR));
        usuarioRepository.save(new UsuarioEntity("fiscal", "sin-uso", RolUsuario.FISCALIZADOR));
        Long norte = bodegaService.guardarBodega(new Bodega(null, "Norte", "", false)).getId();
        Long sur = bodegaService.guardarBodega(new Bodega(null, "Sur", "", false)).getId();
        Long centro = bodegaService.guardarBodega(new Bodega(null, "Centro", "", false)).getId();
        Long primera = stockService.guardar(item("CMP-1", "10")).getId();
        Long segunda = stockService.guardar(item("CMP-1", "20")).getId();
        stockService.guardar(item("CMP-1", "30"));
        stockService.guardar(item("CMP-2", "40"));
        Long inventario = inventarioService.crearInventario("Comparación").getId();

        contar(inventario, "ana", "CONTADOR", norte, primera, "9", false);
        contar(inventario, "luis", "CONTADOR", sur, primera, "5", false);
        contar(inventario, "ana", "CONTADOR", centro, primera, "7", false);
        // Corregir usando otra línea del mismo producto reemplaza la cantidad, no la suma dos veces.
        contar(inventario, "fiscal", "FISCALIZADOR", norte, segunda, "10", true);

        // Al contar, el producto se ofrece una sola vez aunque el Excel traiga tres líneas.
        var contador = user("ana").roles("CONTADOR");
        String pantalla = mvc.perform(get("/inventarios/" + inventario + "/conteo").with(contador))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertEquals(2, pantalla.split("data-code=\"CMP-1\"", -1).length);

        stockService.eliminarTodos(); // no debe afectar al inventario ya creado

        var productos = comparacionService.comparar(inventario);
        assertEquals(2, productos.size());
        var contado = productos.get(0);
        assertEquals(0, new BigDecimal("60").compareTo(contado.getStockInicial()));
        assertEquals(0, new BigDecimal("22").compareTo(contado.getCantidadInventariada()));
        assertEquals("Faltante", contado.getEstado());
        assertEquals(List.of("ana", "ana", "luis"),
                contado.getConteos().stream().map(ConteoProducto::usuario).sorted().toList(),
                "corregir no cambia al autor del conteo");
        assertEquals("Sin Contar", productos.get(1).getEstado());

        mvc.perform(get("/stock/comparar").param("inventarioId", inventario.toString()).with(contador))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-user=\"luis\"")))
                .andExpect(content().string(containsString("data-warehouse=\"Sur\"")));

        assertExportacion(inventario, null, null, 2, 3);
        assertExportacion(inventario, "ana", null, 1, 2);
        assertExportacion(inventario, null, "Norte", 1, 1);
        assertExportacion(inventario, "luis", "Norte", 0, 0);
    }

    @Test
    void elContadorVeTodosLosModulosPeroSoloAbreLosPermitidos() throws Exception {
        var contador = user("contador").roles("CONTADOR");
        mvc.perform(get("/inventarios/contar").with(contador))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bodegas y Racks")))
                .andExpect(content().string(containsString("nav-item-disabled")))
                .andExpect(content().string(containsString("href=\"/stock/comparar\"")))
                .andExpect(content().string(not(containsString("href=\"/productos\""))));
        mvc.perform(get("/").with(contador)).andExpect(redirectedUrl("/inventarios/contar"));
        mvc.perform(get("/productos").with(contador)).andExpect(status().isForbidden());

        mvc.perform(get("/productos").with(user("master").roles("MASTER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/usuarios/administrar\"")))
                .andExpect(content().string(not(containsString("nav-item-disabled"))));
    }

    @Test
    void muestraUnaPaginaClaraCuandoFaltanPermisos() throws Exception {
        mvc.perform(get("/error").accept(MediaType.TEXT_HTML)
                        .requestAttr("jakarta.servlet.error.status_code", 403))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString("No tienes acceso a este módulo")));
    }

    private void assertExportacion(Long inventario, String usuario, String bodega,
                                   int productos, int conteos) throws Exception {
        var solicitud = get("/stock/comparar/exportar").param("inventarioId", inventario.toString());
        if (usuario != null) solicitud.param("usuario", usuario);
        if (bodega != null) solicitud.param("bodega", bodega);
        byte[] archivo = mvc.perform(solicitud.with(user("ana").roles("CONTADOR")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(archivo))) {
            // Las tres primeras filas son título, filtros y encabezado.
            assertEquals(productos, workbook.getSheet("Stock vs inventario").getLastRowNum() - 2);
            assertEquals(conteos, workbook.getSheet("Detalle de conteos").getLastRowNum() - 2);
        }
    }

    private void contar(Long inventario, String usuario, String rol, Long bodega, Long linea,
                        String cantidad, boolean corregir) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                usuario, "sin-uso", List.of(new SimpleGrantedAuthority("ROLE_" + rol))));
        try {
            DetalleConteo detalle = new DetalleConteo(null, null, null, null, new BigDecimal(cantidad), null, null);
            detalle.setStockItemId(linea);
            RegistroConteo registro = new RegistroConteo();
            registro.setBodegaId(bodega);
            registro.setDetalles(new ArrayList<>(List.of(detalle)));
            if (corregir) {
                RegistroConteo existente = inventarioService.obtenerInventario(inventario).getRegistros().stream()
                        .filter(item -> item.getBodegaId().equals(bodega)).findFirst().orElseThrow();
                conteoService.corregirConteo(inventario, existente.getId(), existente.getVersion(), registro);
            } else {
                conteoService.registrarConteo(inventario, registro);
            }
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private StockItem item(String codigo, String cantidad) {
        return new StockItem(null, codigo, "Producto comparado", Formato.KG,
                new BigDecimal(cantidad), null, null, null);
    }
}
