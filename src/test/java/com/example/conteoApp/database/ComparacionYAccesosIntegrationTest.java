package com.example.conteoApp.database;

import com.example.conteoApp.bodega.application.BodegaService;
import com.example.conteoApp.bodega.domain.Bodega;
import com.example.conteoApp.conteo.application.ConteoService;
import com.example.conteoApp.conteo.domain.DetalleConteo;
import com.example.conteoApp.conteo.domain.RegistroConteo;
import com.example.conteoApp.inventario.application.InventarioService;
import com.example.conteoApp.producto.domain.Formato;
import com.example.conteoApp.reporte.application.ComparacionInventarioService;
import com.example.conteoApp.stock.application.StockService;
import com.example.conteoApp.stock.domain.StockItem;
import com.example.conteoApp.usuario.domain.RolUsuario;
import com.example.conteoApp.usuario.domain.UsuarioEntity;
import com.example.conteoApp.usuario.infrastructure.persistence.UsuarioJpaRepository;
import org.apache.poi.ss.usermodel.Sheet;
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
    void comparaPorLineaYExportaSegunUsuarioYBodega() throws Exception {
        usuarioRepository.save(new UsuarioEntity("ana", "sin-uso", RolUsuario.CONTADOR));
        usuarioRepository.save(new UsuarioEntity("luis", "sin-uso", RolUsuario.CONTADOR));
        usuarioRepository.save(new UsuarioEntity("fiscal", "sin-uso", RolUsuario.FISCALIZADOR));
        Long norte = bodegaService.guardarBodega(new Bodega(null, "Norte", "", false)).getId();
        Long sur = bodegaService.guardarBodega(new Bodega(null, "Sur", "", false)).getId();
        Long primera = stockService.guardar(item("10")).getId();
        Long segunda = stockService.guardar(item("20")).getId();
        stockService.guardar(item("30"));
        Long inventario = inventarioService.crearInventario("Comparación").getId();

        contar(inventario, "ana", "CONTADOR", norte, primera, "9", false);
        contar(inventario, "luis", "CONTADOR", sur, segunda, "20", false);
        contar(inventario, "fiscal", "FISCALIZADOR", norte, primera, "10", true);
        stockService.eliminarTodos(); // no debe afectar al inventario ya creado

        var lineas = comparacionService.comparar(inventario);
        assertEquals(3, lineas.size());
        assertEquals("ana", lineas.get(0).getUsuario(), "corregir no cambia al autor del conteo");
        assertEquals("Norte", lineas.get(0).getBodega());
        assertEquals("Coincide", lineas.get(0).getEstado());
        assertEquals("Sin Contar", lineas.get(2).getEstado());
        assertNull(lineas.get(2).getUsuario());

        var contador = user("ana").roles("CONTADOR");
        mvc.perform(get("/stock/comparar").param("inventarioId", inventario.toString()).with(contador))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-user=\"luis\"")))
                .andExpect(content().string(containsString("data-warehouse=\"Sur\"")));

        assertEquals(3, filasExportadas(inventario, null, null));
        assertEquals(1, filasExportadas(inventario, "luis", null));
        assertEquals(1, filasExportadas(inventario, null, "Norte"));
        assertEquals(0, filasExportadas(inventario, "luis", "Norte"));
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

    private int filasExportadas(Long inventario, String usuario, String bodega) throws Exception {
        var solicitud = get("/stock/comparar/exportar").param("inventarioId", inventario.toString());
        if (usuario != null) solicitud.param("usuario", usuario);
        if (bodega != null) solicitud.param("bodega", bodega);
        byte[] archivo = mvc.perform(solicitud.with(user("ana").roles("CONTADOR")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(archivo))) {
            Sheet hoja = workbook.getSheetAt(0);
            return hoja.getLastRowNum() - 2; // título, filtros y encabezado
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
            conteoService.registrarConteo(inventario, registro, corregir);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private StockItem item(String cantidad) {
        return new StockItem(null, "CMP-1", "Producto comparado", Formato.KG,
                new BigDecimal(cantidad), null, null, null);
    }
}
