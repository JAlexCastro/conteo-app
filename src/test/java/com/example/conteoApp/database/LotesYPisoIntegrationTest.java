package com.example.conteoApp.database;

import com.example.conteoApp.bodega.application.BodegaService;
import com.example.conteoApp.bodega.domain.Bodega;
import com.example.conteoApp.bodega.domain.NivelRack;
import com.example.conteoApp.bodega.domain.Rack;
import com.example.conteoApp.bodega.domain.Ubicacion;
import com.example.conteoApp.conteo.application.ConteoService;
import com.example.conteoApp.conteo.domain.DetalleConteo;
import com.example.conteoApp.conteo.domain.RegistroConteo;
import com.example.conteoApp.conteo.domain.exception.UbicacionYaContadaException;
import com.example.conteoApp.inventario.application.InventarioService;
import com.example.conteoApp.producto.application.ProductoService;
import com.example.conteoApp.producto.domain.Formato;
import com.example.conteoApp.reporte.application.ComparacionInventarioService;
import com.example.conteoApp.stock.application.StockService;
import com.example.conteoApp.stock.domain.StockItem;
import com.example.conteoApp.usuario.domain.RolUsuario;
import com.example.conteoApp.usuario.domain.UsuarioEntity;
import com.example.conteoApp.usuario.infrastructure.persistence.UsuarioJpaRepository;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
class LotesYPisoIntegrationTest {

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
    @Autowired BodegaService bodegaService;
    @Autowired InventarioService inventarioService;
    @Autowired ConteoService conteoService;
    @Autowired ComparacionInventarioService comparacionService;
    @Autowired UsuarioJpaRepository usuarioRepository;
    MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        stockService.eliminarTodos();
        for (var cuenta : List.of(new UsuarioEntity("ana", "sin-uso", RolUsuario.CONTADOR),
                new UsuarioEntity("luis", "sin-uso", RolUsuario.CONTADOR),
                new UsuarioEntity("fiscal", "sin-uso", RolUsuario.FISCALIZADOR))) {
            if (!usuarioRepository.existeUsername(cuenta.getUsername())) usuarioRepository.save(cuenta);
        }
    }

    @AfterEach
    void salir() { SecurityContextHolder.clearContext(); }

    @Test
    void unPalletAdmiteVariosLotesYSeExportanConSuUbicacion() throws Exception {
        Bodega bodega = bodegaService.guardarBodega(new Bodega(null, "Central lotes", "", true));
        Rack nuevo = new Rack();
        nuevo.setCodigo("28");
        nuevo.setNiveles(new ArrayList<>(List.of(new NivelRack("P1", "001"), new NivelRack("P1", "002"))));
        bodegaService.guardarRack(bodega.getId(), nuevo);
        Rack rack = bodegaService.obtenerBodega(bodega.getId()).getRacks().get(0);
        Long trigo = stockService.guardar(item("1809004", "Trigo mote")).getId();
        Long girasol = stockService.guardar(item("1709006", "Girasol")).getId();
        Long inventario = inventarioService.crearInventario("Lotes").getId();

        entrar("ana", "CONTADOR");
        // El caso real: un pallet con dos lotes de girasol y uno de trigo.
        Long primero = conteoService.registrarConteo(inventario, enRack(bodega, rack, "001",
                fila(trigo, "S35369", "100"), fila(girasol, " 1ep37200 ", "500"), fila(girasol, "11156", "100"))).getId();
        // El mismo lote en otra ubicación también se guarda.
        conteoService.registrarConteo(inventario, enRack(bodega, rack, "002",
                fila(girasol, "1EP37200", "50"), fila(girasol, null, "5")));
        assertThrows(UbicacionYaContadaException.class, () -> conteoService.registrarConteo(inventario,
                enRack(bodega, rack, "001", fila(trigo, "OTRO", "1"))));

        var comparacion = comparacionService.comparar(inventario);
        assertEquals(2, comparacion.size(), "la comparación suma los lotes en una fila por producto");
        assertEquals(0, new BigDecimal("655").compareTo(comparacion.get(0).getCantidadInventariada()));
        assertEquals("11156, 1EP37200", comparacion.get(0).getLoteVisible());

        // Corregir reemplaza el contenido: el lote mal escrito desaparece y no se suma.
        entrar("fiscal", "FISCALIZADOR");
        conteoService.corregirConteo(inventario, primero, null, enRack(bodega, rack, "001",
                fila(trigo, "S35369", "100"), fila(girasol, "1EP37200", "450"), fila(girasol, "11157", "100")));
        assertThrows(IllegalStateException.class, () -> conteoService.corregirConteo(inventario, primero, 0L,
                enRack(bodega, rack, "001", fila(trigo, "S35369", "1"))), "no pisa cambios de otra persona");

        var fiscal = user("fiscal").roles("FISCALIZADOR");
        byte[] archivo = mvc.perform(get("/inventarios/" + inventario + "/exportar").with(fiscal))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(archivo))) {
            Sheet detalle = workbook.getSheet("Detalle");
            assertEquals(5, detalle.getLastRowNum() - 1);
            Row row = detalle.getRow(2);
            assertEquals("Central lotes", row.getCell(0).getStringCellValue());
            assertEquals("28", row.getCell(1).getStringCellValue());
            assertEquals("P1", row.getCell(2).getStringCellValue());
            assertEquals("001", row.getCell(3).getStringCellValue());
            assertEquals("1709006", row.getCell(4).getStringCellValue());
            assertEquals("11157", row.getCell(6).getStringCellValue());
            assertEquals(100.0, row.getCell(7).getNumericCellValue());
            assertEquals("ana", row.getCell(11).getStringCellValue());
            Sheet resumen = workbook.getSheet("Resumen por lote");
            assertEquals(4, resumen.getLastRowNum() - 1);
            Row lote = resumen.getRow(4);
            assertEquals("1EP37200", lote.getCell(2).getStringCellValue());
            assertEquals(500.0, lote.getCell(3).getNumericCellValue(), "450 + 50 en dos ubicaciones");
        }

        mvc.perform(get("/inventarios/" + inventario).with(fiscal)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Exportar inventariado")));
        mvc.perform(get("/inventarios/" + inventario + "/conteos/" + primero + "/corregir").with(fiscal))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"1EP37200\"")))
                .andExpect(content().string(containsString("Rack 28")));
        mvc.perform(get("/inventarios/" + inventario + "/conteos/" + primero + "/detalle").with(fiscal))
                .andExpect(status().isOk());
        var contador = user("ana").roles("CONTADOR");
        mvc.perform(get("/inventarios/" + inventario + "/exportar").with(contador)).andExpect(status().isForbidden());
        mvc.perform(get("/inventarios/" + inventario + "/conteos/" + primero + "/corregir").with(contador))
                .andExpect(status().isForbidden());
    }

    @Test
    void rechazaElMismoProductoYLoteRepetidoEnUnConteo() {
        Long bodega = bodegaService.guardarBodega(new Bodega(null, "Repetidos", "", false)).getId();
        Long girasol = stockService.guardar(item("REP-1", "Girasol")).getId();
        Long inventario = inventarioService.crearInventario("Repetidos").getId();
        entrar("ana", "CONTADOR");

        assertThrows(IllegalStateException.class, () -> conteoService.registrarConteo(inventario,
                aPiso(bodega, fila(girasol, "L1", "1"), fila(girasol, " l1 ", "2"))));
        assertThrows(IllegalStateException.class, () -> conteoService.registrarConteo(inventario,
                aPiso(bodega, fila(girasol, null, "1"), fila(girasol, " ", "2"))));
    }

    @Test
    void unaBodegaSinRacksAdmiteVariosConteosSinUbicacion() {
        Long bodega = bodegaService.guardarBodega(new Bodega(null, "Fraccionado", "", false)).getId();
        Long linea = stockService.guardar(item("PISO-1", "Producto a piso")).getId();
        Long inventario = inventarioService.crearInventario("Piso").getId();

        entrar("ana", "CONTADOR");
        RegistroConteo primero = aPiso(bodega, fila(linea, "A", "10"));
        primero.setEnvioId("envio-1");
        primero.setNivel("R1"); // aunque llegue una ubicación, a piso no se guarda
        primero.setPosicion("001");
        RegistroConteo guardado = conteoService.registrarConteo(inventario, primero);
        assertNull(guardado.getNivel());
        assertNull(guardado.getPosicion());
        conteoService.registrarConteo(inventario, aPiso(bodega, fila(linea, "B", "20")));
        entrar("luis", "CONTADOR");
        conteoService.registrarConteo(inventario, aPiso(bodega, fila(linea, "A", "5")));

        RegistroConteo repetido = aPiso(bodega, fila(linea, "A", "10"));
        repetido.setEnvioId("envio-1");
        assertThrows(IllegalStateException.class, () -> conteoService.registrarConteo(inventario, repetido),
                "reenviar el mismo formulario no duplica los kilos");

        assertEquals(3, inventarioService.obtenerInventario(inventario).getRegistros().size());
        assertEquals(0, new BigDecimal("35").compareTo(
                comparacionService.comparar(inventario).get(0).getCantidadInventariada()));
    }

    @Test
    void eliminarElStockTambienQuitaElProductoDelCatalogo() {
        Long primera = stockService.guardar(item("DEL-1", "Con dos líneas")).getId();
        Long segunda = stockService.guardar(item("DEL-1", "Con dos líneas")).getId();
        Long inventario = inventarioService.crearInventario("Antes de eliminar").getId();
        Long producto = productoService.buscar("DEL-1").get(0).id();

        assertThrows(IllegalArgumentException.class, () -> productoService.eliminar(producto), "tiene stock");
        assertFalse(stockService.eliminar(primera), "aún queda otra línea");
        assertEquals(1, productoService.buscar("DEL-1").size());
        assertTrue(stockService.eliminar(segunda));
        assertEquals(0, productoService.buscar("DEL-1").size());
        assertEquals(2, inventarioService.obtenerInventario(inventario).getStockInicial().size());

        Long sinStock = productoService.crear("DEL-2", "Creado a mano", Formato.KG).id();
        productoService.eliminar(sinStock);
        assertEquals(0, productoService.buscar("DEL-2").size());
    }

    private void entrar(String usuario, String rol) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                usuario, "sin-uso", List.of(new SimpleGrantedAuthority("ROLE_" + rol))));
    }

    private static DetalleConteo fila(Long linea, String lote, String cantidad) {
        DetalleConteo detalle = new DetalleConteo(null, null, null, lote, new BigDecimal(cantidad), null, null);
        detalle.setStockItemId(linea);
        return detalle;
    }

    private static RegistroConteo aPiso(Long bodega, DetalleConteo... filas) {
        RegistroConteo registro = new RegistroConteo();
        registro.setBodegaId(bodega);
        registro.setDetalles(new ArrayList<>(List.of(filas)));
        return registro;
    }

    private static RegistroConteo enRack(Bodega bodega, Rack rack, String posicion, DetalleConteo... filas) {
        RegistroConteo registro = aPiso(bodega.getId(), filas);
        Ubicacion ubicacion = rack.getUbicaciones().stream()
                .filter(item -> posicion.equals(item.getPosicion())).findFirst().orElseThrow();
        registro.setRackId(rack.getId());
        registro.setNivel(ubicacion.getFila());
        registro.setFila(ubicacion.getFila());
        registro.setPosicion(ubicacion.getPosicion());
        return registro;
    }

    private static StockItem item(String codigo, String nombre) {
        return new StockItem(null, codigo, nombre, Formato.KG, new BigDecimal("100"), null, null, null);
    }
}
