package com.example.conteoApp.database;

import com.example.conteoApp.bodega.application.BodegaService;
import com.example.conteoApp.bodega.domain.Bodega;
import com.example.conteoApp.conteo.application.ConteoService;
import com.example.conteoApp.conteo.domain.DetalleConteo;
import com.example.conteoApp.conteo.domain.RegistroConteo;
import com.example.conteoApp.inventario.application.InventarioService;
import com.example.conteoApp.producto.domain.Formato;
import com.example.conteoApp.stock.application.StockService;
import com.example.conteoApp.stock.domain.StockItem;
import com.example.conteoApp.usuario.application.UsuarioManagementService;
import com.example.conteoApp.usuario.domain.RolUsuario;
import com.example.conteoApp.usuario.presentation.dto.UsuarioRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** Usa la app por la red con la configuración de producción, como si estuviera detrás de Railway. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles({"test", "produccion"})
class PublicacionIntegrationTest {

    private static final String DOMINIO = "conteo.example";
    private static final String CLAVE = "clave-de-prueba-123";

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Value("${local.server.port}") int port;
    @Autowired UsuarioManagementService usuarios;
    @Autowired StockService stockService;
    @Autowired BodegaService bodegaService;
    @Autowired InventarioService inventarioService;
    @Autowired ConteoService conteoService;

    @Test
    void cambiarElAccesoCierraLasSesionesAbiertas() throws Exception {
        Long id = usuarios.crear(cuenta("carla", RolUsuario.CONTADOR)).id();
        usuarios.crear(cuenta("otro", RolUsuario.CONTADOR));
        Navegador otro = iniciarSesion("otro", CLAVE);
        assertTrue(otro.cookieInicial.contains("Secure"));
        assertTrue(otro.cookieInicial.contains("HttpOnly"));
        assertTrue(otro.cookieInicial.contains("SameSite=Lax"));

        Navegador carla = iniciarSesion("carla", CLAVE);
        usuarios.restablecerPassword(id, "otra-clave-segura-456");
        assertSesionCerrada(carla);

        carla = iniciarSesion("carla", "otra-clave-segura-456");
        usuarios.actualizar(id, cuenta("carla", RolUsuario.FISCALIZADOR));
        assertSesionCerrada(carla);

        carla = iniciarSesion("carla", "otra-clave-segura-456");
        usuarios.desactivar(id);
        assertSesionCerrada(carla);

        assertEquals(200, otro.get("/inventarios/contar").statusCode(), "las demás sesiones siguen abiertas");
    }

    @Test
    void elContadorRecibeEnTiempoRealLosConteosDeOtros() throws Exception {
        usuarios.crear(cuenta("ana", RolUsuario.CONTADOR));
        usuarios.crear(cuenta("luis", RolUsuario.CONTADOR));
        Long bodega = bodegaService.guardarBodega(new Bodega(null, "Tiempo real", "", false)).getId();
        Long linea = stockService.guardar(new StockItem(null, "WS-1", "Producto", Formato.KG,
                BigDecimal.TEN, null, null, null)).getId();
        Long inventario = inventarioService.crearInventario("Tiempo real").getId();

        Navegador ana = iniciarSesion("ana", CLAVE);
        String pagina = ana.get("/inventarios/" + inventario + "/conteo").body();
        String token = extraer(pagina, "name=\"csrf-token\" content=\"([^\"]+)\"");
        String encabezado = extraer(pagina, "name=\"csrf-header\" content=\"([^\"]+)\"");

        Conexion sinToken = ana.conectar();
        sinToken.enviar("CONNECT\naccept-version:1.2\n\n\0");
        assertFalse(sinToken.recibir().startsWith("CONNECTED"), "sin token no se acepta la conexión");

        Conexion conexion = ana.conectar();
        conexion.enviar("CONNECT\naccept-version:1.2\nheart-beat:0,0\n" + encabezado + ":" + token + "\n\n\0");
        String respuesta = conexion.recibir();
        assertTrue(respuesta.startsWith("CONNECTED"), respuesta);
        conexion.enviar("SUBSCRIBE\nid:prueba\ndestination:/topic/inventarios/" + inventario + "/conteos\n\n\0");
        Thread.sleep(1000); // la suscripción se procesa en segundo plano

        contar("luis", inventario, bodega, linea);

        String aviso = conexion.recibir();
        assertTrue(aviso.startsWith("MESSAGE"), aviso);
        assertTrue(aviso.contains("REGISTRAR"), aviso);
    }

    private void contar(String usuario, Long inventario, Long bodega, Long linea) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                usuario, "sin-uso", List.of(new SimpleGrantedAuthority("ROLE_CONTADOR"))));
        try {
            DetalleConteo detalle = new DetalleConteo(null, null, null, null, BigDecimal.ONE, null, null);
            detalle.setStockItemId(linea);
            RegistroConteo registro = new RegistroConteo();
            registro.setBodegaId(bodega);
            registro.setDetalles(new ArrayList<>(List.of(detalle)));
            conteoService.registrarConteo(inventario, registro, false);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private UsuarioRequest cuenta(String nombre, RolUsuario rol) {
        UsuarioRequest request = new UsuarioRequest();
        request.setUsername(nombre);
        request.setPassword(CLAVE);
        request.setRole(rol);
        return request;
    }

    private Navegador iniciarSesion(String usuario, String clave) throws Exception {
        Navegador navegador = new Navegador();
        String token = extraer(navegador.get("/login").body(), "name=\"_csrf\"[^>]*value=\"([^\"]+)\"");
        HttpResponse<String> respuesta = navegador.post("/login", "username=" + codificar(usuario)
                + "&password=" + codificar(clave) + "&_csrf=" + codificar(token));
        String destino = respuesta.headers().firstValue("Location").orElse("");
        assertFalse(destino.isEmpty() || destino.contains("/login"), "no pudo iniciar sesión: " + destino);
        return navegador;
    }

    private void assertSesionCerrada(Navegador navegador) throws Exception {
        HttpResponse<String> respuesta = navegador.get("/inventarios/contar");
        String destino = respuesta.headers().firstValue("Location").orElse("");
        // 302 y 303 son redirecciones válidas; lo importante es que ya no entregue la página.
        assertEquals(3, respuesta.statusCode() / 100, "la sesión debería estar cerrada");
        assertTrue(destino.endsWith("/login?expired"), destino);
    }

    private static String extraer(String html, String patron) {
        Matcher matcher = Pattern.compile(patron).matcher(html);
        assertTrue(matcher.find(), "no se encontró " + patron);
        return matcher.group(1);
    }

    private static String codificar(String valor) { return URLEncoder.encode(valor, StandardCharsets.UTF_8); }

    /** Cliente mínimo que conserva la cookie de sesión y envía los encabezados que agrega Railway. */
    private class Navegador {
        private final HttpClient http = HttpClient.newHttpClient();
        private String cookie = "";
        private String cookieInicial = "";

        HttpResponse<String> get(String ruta) throws Exception { return enviar(peticion(ruta).GET()); }

        HttpResponse<String> post(String ruta, String formulario) throws Exception {
            return enviar(peticion(ruta).header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(formulario)));
        }

        Conexion conectar() throws Exception {
            Conexion conexion = new Conexion();
            conexion.socket = http.newWebSocketBuilder()
                    .header("Cookie", cookie)
                    .header("Origin", "https://" + DOMINIO)
                    .header("X-Forwarded-Proto", "https")
                    .header("X-Forwarded-Host", DOMINIO)
                    .buildAsync(URI.create("ws://localhost:" + port + "/ws"), conexion)
                    .get(10, TimeUnit.SECONDS);
            return conexion;
        }

        private HttpRequest.Builder peticion(String ruta) {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + ruta))
                    .header("X-Forwarded-Proto", "https")
                    .header("X-Forwarded-Host", DOMINIO);
            return cookie.isEmpty() ? builder : builder.header("Cookie", cookie);
        }

        private HttpResponse<String> enviar(HttpRequest.Builder peticion) throws Exception {
            HttpResponse<String> respuesta = http.send(peticion.build(), HttpResponse.BodyHandlers.ofString());
            for (String nueva : respuesta.headers().allValues("Set-Cookie")) {
                if (nueva.startsWith("JSESSIONID=")) {
                    if (cookieInicial.isEmpty()) cookieInicial = nueva;
                    cookie = nueva.split(";", 2)[0];
                }
            }
            return respuesta;
        }
    }

    private static class Conexion implements WebSocket.Listener {
        private final BlockingQueue<String> mensajes = new LinkedBlockingQueue<>();
        private final StringBuilder parcial = new StringBuilder();
        private WebSocket socket;

        void enviar(String mensaje) throws Exception { socket.sendText(mensaje, true).get(10, TimeUnit.SECONDS); }

        String recibir() throws Exception {
            String mensaje = mensajes.poll(10, TimeUnit.SECONDS);
            assertNotNull(mensaje, "no llegó ningún mensaje");
            return mensaje;
        }

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence texto, boolean ultimo) {
            parcial.append(texto);
            if (ultimo) {
                mensajes.add(parcial.toString());
                parcial.setLength(0);
            }
            webSocket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int codigo, String motivo) {
            mensajes.add("CERRADA " + codigo);
            return null;
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) { mensajes.add("CERRADA " + error); }
    }
}
