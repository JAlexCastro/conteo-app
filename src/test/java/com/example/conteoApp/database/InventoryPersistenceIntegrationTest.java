package com.example.conteoApp.database;
import com.example.conteoApp.bodega.domain.Bodega;
import com.example.conteoApp.bodega.domain.NivelRack;
import com.example.conteoApp.bodega.domain.Rack;
import com.example.conteoApp.bodega.domain.Ubicacion;
import com.example.conteoApp.conteo.domain.DetalleConteo;
import com.example.conteoApp.conteo.domain.RegistroConteo;
import com.example.conteoApp.inventario.domain.EstadoInventario;
import com.example.conteoApp.inventario.domain.Inventario;
import com.example.conteoApp.producto.domain.Formato;
import com.example.conteoApp.stock.domain.StockItem;


import com.example.conteoApp.conteo.domain.exception.UbicacionYaContadaException;
import com.example.conteoApp.bodega.application.BodegaService;
import com.example.conteoApp.inventario.application.InventarioService;
import com.example.conteoApp.conteo.application.ConteoService;
import com.example.conteoApp.stock.application.StockService;
import com.example.conteoApp.producto.infrastructure.persistence.ProductoJpaRepository;
import com.example.conteoApp.usuario.domain.RolUsuario;
import com.example.conteoApp.usuario.domain.UsuarioEntity;
import com.example.conteoApp.usuario.infrastructure.persistence.UsuarioJpaRepository;
import com.example.conteoApp.usuario.application.UsuarioManagementService;
import com.example.conteoApp.usuario.presentation.dto.UsuarioRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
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
    @Autowired ConteoService conteoService;
    @Autowired ProductoJpaRepository productoRepository;
    @Autowired UsuarioJpaRepository usuarioRepository;
    @Autowired UsuarioManagementService usuarioManagementService;
    @Autowired PasswordEncoder passwordEncoder;

    @Test
    void persisteBodegaInventarioSnapshotYCantidadFisica() throws Exception {
        UsuarioRequest solicitudUsuario = new UsuarioRequest();
        solicitudUsuario.setUsername("alta-con-seguridad");
        solicitudUsuario.setRole(RolUsuario.CONTADOR);
        solicitudUsuario.setPassword("clave-de-prueba-segura");
        var respuestaUsuario = usuarioManagementService.crear(solicitudUsuario);
        UsuarioEntity usuarioCreado = usuarioRepository.findById(respuestaUsuario.id()).orElseThrow();
        assertTrue(passwordEncoder.matches("clave-de-prueba-segura", usuarioCreado.getPasswordHash()));
        assertFalse(respuestaUsuario.toString().contains("clave-de-prueba-segura"));
        usuarioManagementService.desactivar(respuestaUsuario.id());
        assertFalse(usuarioRepository.findById(respuestaUsuario.id()).orElseThrow().isActive());

        UsuarioEntity actor = usuarioRepository.save(new UsuarioEntity("integration-user", "unused-test-hash", RolUsuario.MASTER));
        UsuarioRequest degradarUltimoMaster = new UsuarioRequest();
        degradarUltimoMaster.setUsername(actor.getUsername());
        degradarUltimoMaster.setRole(RolUsuario.CONTADOR);
        assertThrows(IllegalArgumentException.class,
                () -> usuarioManagementService.actualizar(actor.getId(), degradarUltimoMaster));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                actor.getUsername(), "unused", List.of(new SimpleGrantedAuthority("ROLE_MASTER"))));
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
        var lineasConcurrentes = IntStream.range(0, 10)
                .mapToObj(index -> stockService.guardar(new StockItem(null, "INT-1", "Producto integración",
                        Formato.UN, BigDecimal.ONE, null, null, null)))
                .toList();
        StockItem stockParaCarrera = stockService.guardar(new StockItem(null, "INT-1", "Producto integración",
                Formato.UN, BigDecimal.ONE, null, null, null));
        StockItem stockParaCerrar = stockService.guardar(new StockItem(null, "INT-1", "Producto integración",
                Formato.UN, BigDecimal.ONE, null, null, null));
        Inventario inventario = inventarioService.crearInventario("Inventario integración");
        assertEquals(13, inventarioService.obtenerInventario(inventario.getId()).getStockInicial().size());

        RegistroConteo registro = new RegistroConteo();
        registro.setId(9999L); // un ID de formulario nunca puede convertirse en una entidad detached
        registro.setBodegaId(savedBodega.getId());
        registro.setNivel("");
        registro.setFila("");
        registro.setPosicion("");
        registro.setDetalles(new ArrayList<>(List.of(new DetalleConteo(
                null, null, null, null, new BigDecimal("4"), null, null))));
        registro.getDetalles().get(0).setStockItemId(stock.getId());
        RegistroConteo guardado = conteoService.registrarConteo(inventario.getId(), registro);
        assertNotEquals(9999L, guardado.getId());
        assertEquals(actor.getId(), guardado.getUserId());

        RegistroConteo actualizacion = new RegistroConteo();
        actualizacion.setBodegaId(savedBodega.getId());
        DetalleConteo detalleActualizado = new DetalleConteo(null, null, null, null,
                new BigDecimal("3"), null, null);
        detalleActualizado.setStockItemId(stock.getId());
        actualizacion.setDetalles(new ArrayList<>(List.of(detalleActualizado)));
        conteoService.corregirConteo(inventario.getId(), guardado.getId(), guardado.getVersion(), actualizacion);

        Inventario recuperado = inventarioService.obtenerInventario(inventario.getId());
        assertEquals(1, inventarioService.listarInventarios().size());
        assertEquals(1, recuperado.getRegistros().size());
        assertEquals(0, new BigDecimal("3").compareTo(
                recuperado.getRegistros().get(0).getDetalles().get(0).getCantidadFisica()));

        var bodegasConcurrentes = IntStream.range(0, 10)
                .mapToObj(index -> bodegaService.guardarBodega(
                        new Bodega(null, "Concurrente " + index, "", false)))
                .toList();
        var contadores = IntStream.range(0, 10)
                .mapToObj(index -> usuarioRepository.save(new UsuarioEntity(
                        "contador-" + index, "unused-test-hash", RolUsuario.CONTADOR)))
                .toList();
        var pool = Executors.newFixedThreadPool(10);
        var start = new CountDownLatch(1);
        try {
            var futures = IntStream.range(0, bodegasConcurrentes.size()).mapToObj(index -> pool.submit((Callable<Long>) () -> {
                UsuarioEntity contador = contadores.get(index);
                SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                        contador.getUsername(), "unused", List.of(new SimpleGrantedAuthority("ROLE_CONTADOR"))));
                try {
                    start.await(10, TimeUnit.SECONDS);
                    RegistroConteo conteo = new RegistroConteo();
                    conteo.setBodegaId(bodegasConcurrentes.get(index).getId());
                    conteo.setDetalles(new ArrayList<>(List.of(new DetalleConteo(
                            null, null, null, null, BigDecimal.ONE, null, null))));
                    conteo.getDetalles().get(0).setStockItemId(lineasConcurrentes.get(index).getId());
                    return conteoService.registrarConteo(inventario.getId(), conteo).getId();
                } finally {
                    SecurityContextHolder.clearContext();
                }
            })).toList();
            start.countDown();
            for (var future : futures) assertNotNull(future.get(30, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        assertEquals(11, inventarioService.obtenerInventario(inventario.getId()).getRegistros().size());
        // Dos contadores compiten por la misma ubicación: solo uno puede registrarla.
        Rack rackCompartido = recargada.getRacks().get(0);
        Ubicacion posicionCompartida = rackCompartido.getUbicaciones().get(0);
        var carrera = Executors.newFixedThreadPool(2);
        var inicioCarrera = new CountDownLatch(1);
        try {
            var intentos = IntStream.range(0, 2).mapToObj(index -> carrera.submit((Callable<Boolean>) () -> {
                UsuarioEntity contador = contadores.get(index);
                SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                        contador.getUsername(), "unused", List.of(new SimpleGrantedAuthority("ROLE_CONTADOR"))));
                try {
                    inicioCarrera.await(10, TimeUnit.SECONDS);
                    RegistroConteo conteo = new RegistroConteo();
                    ubicar(conteo, conRacks.getId(), rackCompartido, posicionCompartida);
                    conteo.setDetalles(new ArrayList<>(List.of(new DetalleConteo(
                            null, null, null, null, BigDecimal.ONE, null, null))));
                    conteo.getDetalles().get(0).setStockItemId(stockParaCarrera.getId());
                    conteoService.registrarConteo(inventario.getId(), conteo);
                    return true;
                } catch (UbicacionYaContadaException | DataIntegrityViolationException conflict) {
                    return false;
                } finally {
                    SecurityContextHolder.clearContext();
                }
            })).toList();
            inicioCarrera.countDown();
            long guardados = intentos.stream().filter(future -> {
                try { return future.get(30, TimeUnit.SECONDS); }
                catch (Exception exception) { throw new RuntimeException(exception); }
            }).count();
            assertEquals(1, guardados);
        } finally {
            carrera.shutdownNow();
        }
        assertEquals(12, inventarioService.obtenerInventario(inventario.getId()).getRegistros().size());
        RegistroConteo duplicado = new RegistroConteo();
        ubicar(duplicado, conRacks.getId(), rackCompartido, posicionCompartida);
        duplicado.setDetalles(new ArrayList<>(List.of(new DetalleConteo(
                null, null, null, null, BigDecimal.ONE, null, null))));
        duplicado.getDetalles().get(0).setStockItemId(stock.getId());
        assertThrows(UbicacionYaContadaException.class,
                () -> conteoService.registrarConteo(inventario.getId(), duplicado));
        RegistroConteo mismaLineaEnOtraUbicacion = new RegistroConteo();
        mismaLineaEnOtraUbicacion.setBodegaId(
                bodegaService.guardarBodega(new Bodega(null, "Otra ubicación", "", false)).getId());
        mismaLineaEnOtraUbicacion.setDetalles(new ArrayList<>(List.of(new DetalleConteo(
                null, null, null, null, BigDecimal.ONE, null, null))));
        mismaLineaEnOtraUbicacion.getDetalles().get(0).setStockItemId(stock.getId());
        // El mismo producto sí puede contarse en otra ubicación.
        assertNotNull(conteoService.registrarConteo(inventario.getId(), mismaLineaEnOtraUbicacion).getId());
        assertEquals(13, inventarioService.obtenerInventario(inventario.getId()).getRegistros().size());
        Bodega bodegaEnCierre = bodegaService.guardarBodega(new Bodega(null, "Cierre concurrente", "", false));
        var poolCierre = Executors.newFixedThreadPool(2);
        var iniciarCierre = new CountDownLatch(1);
        try {
            var registroConcurrente = poolCierre.submit((Callable<Boolean>) () -> {
                SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                        contadores.get(0).getUsername(), "unused", List.of(new SimpleGrantedAuthority("ROLE_CONTADOR"))));
                try {
                    iniciarCierre.await(10, TimeUnit.SECONDS);
                    RegistroConteo conteo = new RegistroConteo();
                    conteo.setBodegaId(bodegaEnCierre.getId());
                    conteo.setDetalles(new ArrayList<>(List.of(new DetalleConteo(
                            null, null, null, null, BigDecimal.ONE, null, null))));
                    conteo.getDetalles().get(0).setStockItemId(stockParaCerrar.getId());
                    conteoService.registrarConteo(inventario.getId(), conteo);
                    return true;
                } catch (IllegalStateException closed) {
                    return false;
                } finally { SecurityContextHolder.clearContext(); }
            });
            var cierreConcurrente = poolCierre.submit((Callable<Void>) () -> {
                SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                        actor.getUsername(), "unused", List.of(new SimpleGrantedAuthority("ROLE_MASTER"))));
                try { iniciarCierre.await(10, TimeUnit.SECONDS); inventarioService.cerrarInventario(inventario.getId()); return null; }
                finally { SecurityContextHolder.clearContext(); }
            });
            iniciarCierre.countDown();
            registroConcurrente.get(30, TimeUnit.SECONDS);
            cierreConcurrente.get(30, TimeUnit.SECONDS);
        } finally { poolCierre.shutdownNow(); }
        assertEquals(EstadoInventario.CERRADO, inventarioService.obtenerInventario(inventario.getId()).getEstado());
        RegistroConteo posteriorAlCierre = new RegistroConteo();
        posteriorAlCierre.setBodegaId(bodegasConcurrentes.get(0).getId());
        posteriorAlCierre.setDetalles(new ArrayList<>(List.of(new DetalleConteo(
                null, null, null, null, BigDecimal.ONE, null, null))));
        posteriorAlCierre.getDetalles().get(0).setStockItemId(stock.getId());
        assertThrows(IllegalStateException.class,
                () -> conteoService.registrarConteo(inventario.getId(), posteriorAlCierre));
        SecurityContextHolder.clearContext();

        stockService.eliminarTodos();
        // Eliminar el stock también elimina sus productos, sin tocar los inventarios creados.
        assertEquals(0, productoRepository.count());
        assertEquals(13, inventarioService.obtenerInventario(inventario.getId()).getStockInicial().size());
    }

    private static void ubicar(RegistroConteo conteo, Long bodegaId, Rack rack, Ubicacion ubicacion) {
        conteo.setBodegaId(bodegaId);
        conteo.setRackId(rack.getId());
        conteo.setNivel(ubicacion.getFila());
        conteo.setFila(ubicacion.getFila());
        conteo.setPosicion(ubicacion.getPosicion());
    }
}
