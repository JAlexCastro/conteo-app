package com.example.conteoApp.conteo.application;

import com.example.conteoApp.bodega.application.BodegaService;
import com.example.conteoApp.bodega.application.UbicacionValidationStrategy;
import com.example.conteoApp.bodega.domain.Bodega;
import com.example.conteoApp.conteo.domain.ConteoAuditoria;
import com.example.conteoApp.conteo.domain.ConteoAuditoriaPort;
import com.example.conteoApp.conteo.domain.DetalleConteo;
import com.example.conteoApp.conteo.domain.RegistroConteo;
import com.example.conteoApp.conteo.domain.RegistroConteoRepository;
import com.example.conteoApp.conteo.domain.event.ConteoGuardadoEvent;
import com.example.conteoApp.conteo.domain.exception.UbicacionYaContadaException;
import com.example.conteoApp.inventario.application.InventarioService;
import com.example.conteoApp.inventario.domain.EstadoInventario;
import com.example.conteoApp.inventario.domain.Inventario;
import com.example.conteoApp.inventario.domain.ProductoSnapshot;
import com.example.conteoApp.usuario.domain.RolUsuario;
import com.example.conteoApp.usuario.domain.UsuarioEntity;
import com.example.conteoApp.usuario.domain.UsuarioRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
@Transactional
public class ConteoService {
    private final InventarioService inventarioService;
    private final BodegaService bodegaService;
    private final List<UbicacionValidationStrategy> ubicacionStrategies;
    private final RegistroConteoRepository registroRepository;
    private final UsuarioRepository usuarioRepository;
    private final ConteoAuditoriaPort auditoriaRepository;
    private final ApplicationEventPublisher events;

    public ConteoService(InventarioService inventarioService,
                         BodegaService bodegaService, List<UbicacionValidationStrategy> ubicacionStrategies,
                         RegistroConteoRepository registroRepository,
                         UsuarioRepository usuarioRepository, ConteoAuditoriaPort auditoriaRepository,
                         ApplicationEventPublisher events) {
        this.inventarioService = inventarioService;
        this.bodegaService = bodegaService;
        this.ubicacionStrategies = ubicacionStrategies;
        this.registroRepository = registroRepository;
        this.usuarioRepository = usuarioRepository;
        this.auditoriaRepository = auditoriaRepository;
        this.events = events;
    }
    /**
     * Registra un conteo físico nuevo. Una posición de rack admite un solo conteo;
     * una bodega sin racks admite varios, porque el producto se guarda a piso.
     */
    public RegistroConteo registrarConteo(Long idInventario, RegistroConteo registro) {
        Inventario inventario = inventarioParaConteo(idInventario);
        UsuarioEntity actor = usuarioActual();

        validarRegistro(registro);
        // El formulario nunca define el ID: siempre se crea un registro nuevo.
        registro.setId(null);
        normalizarCamposUbicacion(registro);
        validarUbicacion(registro);
        validarDetalles(inventario, registro);
        validarEnvioNuevo(inventario, registro);
        if (registro.getRackId() != null) validarPosicionLibre(inventario, registro);

        registro.setUserId(actor.getId());
        registro.setFechaRegistro(LocalDateTime.now());
        registro.setInventario(inventario);
        registro.getDetalles().forEach(detalle -> detalle.setConteo(registro));

        RegistroConteo guardado = registroRepository.saveAndFlush(registro);
        for (DetalleConteo detalle : guardado.getDetalles()) {
            auditar(inventario, guardado, detalle, actor, "REGISTRAR", null, valorDetalle(detalle));
        }
        events.publishEvent(new ConteoGuardadoEvent(inventario.getId(), guardado.getId(), "REGISTRAR"));
        return guardado;
    }

    /**
     * Reemplaza el contenido de un conteo existente. La ubicación y el autor no cambian;
     * quien corrige queda en la auditoría.
     */
    public RegistroConteo corregirConteo(Long idInventario, Long idRegistro, Long version, RegistroConteo correccion) {
        Inventario inventario = inventarioParaConteo(idInventario);
        UsuarioEntity actor = usuarioActual();
        if (actor.getRole() == RolUsuario.CONTADOR) {
            throw new IllegalStateException("Solo MASTER o FISCALIZADOR pueden corregir un conteo.");
        }
        RegistroConteo existente = inventario.getRegistros().stream()
                .filter(registro -> Objects.equals(registro.getId(), idRegistro))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("El conteo ya no existe en este inventario."));
        if (version != null && version != existente.getVersion()) {
            throw new IllegalStateException("Otra persona modificó este conteo mientras lo corregías. Ábrelo de nuevo para ver los datos actuales.");
        }
        correccion.setBodegaId(existente.getBodegaId());
        validarRegistro(correccion);
        validarDetalles(inventario, correccion);

        Set<String> vigentes = new HashSet<>();
        for (DetalleConteo nuevo : correccion.getDetalles()) {
            vigentes.add(claveProducto(nuevo));
            DetalleConteo actual = existente.getDetalles().stream()
                    .filter(detalle -> claveProducto(detalle).equals(claveProducto(nuevo)))
                    .findFirst()
                    .orElse(null);
            if (actual == null) {
                nuevo.setConteo(existente);
                existente.getDetalles().add(nuevo);
                auditar(inventario, existente, nuevo, actor, "ACTUALIZAR", null, valorDetalle(nuevo));
                continue;
            }
            String anterior = valorDetalle(actual);
            actual.setCantidadFisica(nuevo.getCantidadFisica());
            actual.setFechaVencimiento(nuevo.getFechaVencimiento());
            actual.setObservaciones(nuevo.getObservaciones());
            if (!anterior.equals(valorDetalle(actual))) {
                auditar(inventario, existente, actual, actor, "ACTUALIZAR", anterior, valorDetalle(actual));
            }
        }
        // Lo que ya no está en la corrección se quita, por ejemplo un lote mal escrito.
        List<DetalleConteo> quitados = existente.getDetalles().stream()
                .filter(detalle -> !vigentes.contains(claveProducto(detalle)))
                .toList();
        for (DetalleConteo detalle : quitados) {
            auditar(inventario, existente, detalle, actor, "ELIMINAR", valorDetalle(detalle), null);
        }
        existente.getDetalles().removeAll(quitados);
        existente.setFechaRegistro(LocalDateTime.now());

        registroRepository.saveAndFlush(existente);
        events.publishEvent(new ConteoGuardadoEvent(inventario.getId(), existente.getId(), "ACTUALIZAR"));
        return existente;
    }

    private Inventario inventarioParaConteo(Long idInventario) {
        Inventario inventario = inventarioService.obtenerParaConteo(idInventario)
                .orElseThrow(() -> new IllegalArgumentException("Inventario no encontrado."));
        validarInventarioAbierto(inventario);
        return inventario;
    }

    private void validarEnvioNuevo(Inventario inventario, RegistroConteo registro) {
        registro.setEnvioId(textoONulo(registro.getEnvioId()));
        if (registro.getEnvioId() != null && inventario.getRegistros().stream()
                .anyMatch(existente -> registro.getEnvioId().equals(existente.getEnvioId()))) {
            throw new IllegalStateException("Este conteo ya se había guardado. Para registrar más productos, abre un conteo nuevo.");
        }
    }

    private void validarPosicionLibre(Inventario inventario, RegistroConteo registro) {
        inventario.getRegistros().stream()
                .filter(existente -> Objects.equals(existente.getBodegaId(), registro.getBodegaId())
                        && Objects.equals(existente.getRackId(), registro.getRackId())
                        && Objects.equals(existente.getNivel(), registro.getNivel())
                        && Objects.equals(existente.getFila(), registro.getFila())
                        && Objects.equals(existente.getPosicion(), registro.getPosicion()))
                .findFirst()
                .ifPresent(existente -> { throw new UbicacionYaContadaException(existente.getId()); });
    }

    private UsuarioEntity usuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            throw new IllegalStateException("Debes iniciar sesión para registrar un conteo.");
        }
        return usuarioRepository.buscarPorUsername(auth.getName())
                .filter(UsuarioEntity::isActive)
                .orElseThrow(() -> new IllegalStateException("La cuenta autenticada ya no está activa."));
    }

    private void auditar(Inventario inventario, RegistroConteo registro, DetalleConteo detalle, UsuarioEntity actor,
                         String accion, String anterior, String nuevo) {
        auditoriaRepository.guardar(new ConteoAuditoria(inventario.getId(), registro.getId(),
                detalle.getSnapshotId(), actor.getId(), actor.getUsername(), accion, anterior, nuevo));
    }

    private String valorDetalle(DetalleConteo detalle) {
        return "cantidad=" + detalle.getCantidadFisica() + "; lote=" + normalizarLote(detalle.getLote())
                + "; vencimiento=" + detalle.getFechaVencimiento() + "; observaciones=" + detalle.getObservaciones();
    }

    /** Dentro de un conteo, un producto se distingue por su lote. */
    private String claveProducto(DetalleConteo detalle) {
        return normalizarLote(detalle.getCodigoProducto()) + "|" + normalizarLote(detalle.getLote());
    }

    private String normalizarLote(String lote) {
        return lote == null ? "" : lote.trim().toUpperCase(java.util.Locale.ROOT);
    }

    private void validarRegistro(RegistroConteo registro) {

        if (registro == null) {
            throw new IllegalArgumentException(
                    "El registro de conteo es obligatorio."
            );
        }

        if (registro.getBodegaId() == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar una bodega."
            );
        }

        if (registro.getDetalles() == null
                || registro.getDetalles().isEmpty()) {
            throw new IllegalArgumentException(
                    "Debe agregar al menos un producto al conteo."
            );
        }
    }

    private void normalizarCamposUbicacion(RegistroConteo registro) {
        registro.setNivel(textoONulo(registro.getNivel()));
        registro.setFila(textoONulo(registro.getFila()));
        registro.setPosicion(textoONulo(registro.getPosicion()));
    }

    private String textoONulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private void validarUbicacion(RegistroConteo registro) {
        Bodega bodega = bodegaService.obtenerBodega(registro.getBodegaId());
        if (bodega == null) throw new IllegalArgumentException("La bodega seleccionada no existe.");
        UbicacionValidationStrategy strategy = ubicacionStrategies.stream()
                .filter(candidate -> candidate.soporta(bodega))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No existe una estrategia para validar la ubicación de esta bodega."));
        strategy.validar(bodega, registro);
    }

    /**
     * Valida cada línea mediante stockItemId.
     * No utiliza el código como identificador porque puede repetirse.
     */
    private void validarDetalles(
            Inventario inventario,
            RegistroConteo registro) {

        for (DetalleConteo detalle : registro.getDetalles()) {

            if (detalle == null) {
                throw new IllegalArgumentException(
                        "Existe un producto vacío en el conteo."
                );
            }

            if (detalle.getStockItemId() == null) {
                throw new IllegalArgumentException(
                        "Debe seleccionar un registro de Stock Actual."
                );
            }

            if (detalle.getCantidadFisica() == null
                    || detalle.getCantidadFisica()
                    .compareTo(BigDecimal.ZERO) < 0) {

                throw new IllegalArgumentException(
                        "La cantidad física no puede ser negativa."
                );
            }

            ProductoSnapshot producto = inventario.getStockInicial()
                    .stream()
                    .filter(p -> Objects.equals(
                            p.getStockItemId(),
                            detalle.getStockItemId()
                    ))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El registro seleccionado no pertenece al "
                                    + "stock inicial de este inventario."
                    ));

            // El producto proviene del snapshot.
            detalle.setCodigoProducto(producto.getCodigo());
            detalle.setNombreProducto(producto.getNombre());
            detalle.setFormato(producto.getFormato());
            // El lote es el que se lee en el pallet y es opcional: nunca se reemplaza por el del stock.
            detalle.setLote(textoONulo(normalizarLote(detalle.getLote())));
            detalle.setSnapshotId(producto.getId());
        }

        Set<String> productos = new HashSet<>();
        for (DetalleConteo detalle : registro.getDetalles()) {
            if (!productos.add(claveProducto(detalle))) {
                throw new IllegalStateException(detalle.getLote() == null
                        ? "El producto " + detalle.getCodigoProducto() + " está en más de una fila sin lote. Escribe el lote de cada una o júntalas en una sola."
                        : "El producto " + detalle.getCodigoProducto() + " con lote " + detalle.getLote() + " está repetido. Júntalo en una sola fila con la cantidad total.");
            }
        }
    }

    public void eliminarConteo(Long idInventario, Long idRegistro) {
        Inventario inventario = inventarioService.obtenerInventario(idInventario);
        validarInventarioAbierto(inventario);

        boolean eliminado = inventario.getRegistros().removeIf(
                registro -> Objects.equals(registro.getId(), idRegistro));
        if (!eliminado) {
            throw new IllegalArgumentException("El conteo ya no existe en este inventario.");
        }
    }

    private void validarInventarioAbierto(Inventario inventario) {
        if (inventario.getEstado() != EstadoInventario.EN_EJECUCION) {
            throw new IllegalStateException("El inventario no se encuentra en ejecución.");
        }
    }
}
