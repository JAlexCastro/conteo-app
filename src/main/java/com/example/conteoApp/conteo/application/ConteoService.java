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
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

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
     * Registra un conteo físico dentro de un inventario.
     */
    public RegistroConteo registrarConteo(
            Long idInventario,
            RegistroConteo registro,
            boolean actualizarExistente) {

        Inventario inventario = inventarioService.obtenerParaConteo(idInventario)
                .orElseThrow(() -> new IllegalArgumentException("Inventario no encontrado."));
        UsuarioEntity actor = usuarioActual();

        validarInventarioAbierto(inventario);
        validarRegistro(registro);
        // El formulario no es propietario del ID JPA; siempre se crea/actualiza
        // usando la entidad administrada por el repositorio y nunca un ID enviado.
        registro.setId(null);
        normalizarCamposUbicacion(registro);
        validarUbicacion(registro);
        validarDetalles(inventario, registro);

        RegistroConteo existente = inventario.getRegistros()
                .stream()
                .filter(r ->
                        Objects.equals(
                                r.getBodegaId(),
                                registro.getBodegaId()
                        )
                                && Objects.equals(
                                r.getRackId(),
                                registro.getRackId()
                        )
                                && Objects.equals(
                                r.getNivel(),
                                registro.getNivel()
                        )
                                && Objects.equals(
                                r.getFila(),
                                registro.getFila()
                        )
                                && Objects.equals(
                                r.getPosicion(),
                                registro.getPosicion()
                        )
                )
                .findFirst()
                .orElse(null);

        if (existente != null) {
            if (!actualizarExistente) {
                throw new UbicacionYaContadaException();
            }
            if (actor.getRole() == RolUsuario.CONTADOR) {
                throw new IllegalStateException("Esta ubicación ya fue contada. Solo MASTER o FISCALIZADOR pueden corregir el registro.");
            }
            java.util.Map<String, String> anteriores = new java.util.HashMap<>();
            for (DetalleConteo detalle : existente.getDetalles()) {
                anteriores.put(claveDetalle(detalle), valorDetalle(detalle));
            }
            List<DetalleConteo> reemplazados = incorporarDetalles(existente, registro);
            for (DetalleConteo detalle : reemplazados) {
                auditoriaRepository.guardar(new ConteoAuditoria(inventario.getId(), existente.getId(),
                        detalle.getSnapshotId(), actor.getId(), actor.getUsername(), "ELIMINAR",
                        valorDetalle(detalle), null));
            }
            existente.setFechaRegistro(LocalDateTime.now());
            // El conteo conserva a su autor; quien corrige queda en la auditoría.
            auditarDetalles(inventario, existente, existente.getDetalles(), actor, anteriores, "ACTUALIZAR");
            registroRepository.saveAndFlush(existente);
            events.publishEvent(new ConteoGuardadoEvent(inventario.getId(), existente.getId(), "ACTUALIZAR"));
            return existente;
        }

        registro.setUserId(actor.getId());
        registro.setFechaRegistro(LocalDateTime.now());
        registro.setInventario(inventario);
        registro.getDetalles().forEach(detalle -> detalle.setConteo(registro));

        RegistroConteo guardado = registroRepository.saveAndFlush(registro);
        auditarDetalles(inventario, guardado, guardado.getDetalles(), actor, java.util.Map.of(), "REGISTRAR");
        events.publishEvent(new ConteoGuardadoEvent(inventario.getId(), guardado.getId(), "REGISTRAR"));

        return guardado;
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

    private void auditarDetalles(Inventario inventario, RegistroConteo registro, List<DetalleConteo> detalles,
                                 UsuarioEntity actor, java.util.Map<String, String> anteriores, String action) {
        for (DetalleConteo detalle : detalles) {
            String anterior = anteriores.get(claveDetalle(detalle));
            auditoriaRepository.guardar(new ConteoAuditoria(inventario.getId(), registro.getId(),
                    detalle.getSnapshotId(), actor.getId(), actor.getUsername(), action,
                    anterior, valorDetalle(detalle)));
        }
    }

    private String claveDetalle(DetalleConteo detalle) {
        return detalle.getSnapshotId() + "|" + normalizarLote(detalle.getLote());
    }

    private String valorDetalle(DetalleConteo detalle) {
        return "cantidad=" + detalle.getCantidadFisica() + "; lote=" + normalizarLote(detalle.getLote())
                + "; vencimiento=" + detalle.getFechaVencimiento() + "; observaciones=" + detalle.getObservaciones();
    }

    /**
     * Actualiza la cantidad de cada producto en esta ubicación.
     * Devuelve los detalles repetidos del mismo producto que se quitaron para no sumarlos dos veces.
     */
    private List<DetalleConteo> incorporarDetalles(RegistroConteo existente, RegistroConteo nuevo) {
        if (existente.getDetalles() == null) {
            existente.setDetalles(new ArrayList<>());
        }
        List<DetalleConteo> reemplazados = new ArrayList<>();

        for (DetalleConteo detalleNuevo : nuevo.getDetalles()) {
            DetalleConteo detalleExistente = existente.getDetalles().stream()
                    .filter(detalle -> claveProducto(detalle).equals(claveProducto(detalleNuevo)))
                    .findFirst()
                    .orElse(null);

            if (detalleExistente == null) {
                detalleNuevo.setConteo(existente);
                existente.getDetalles().add(detalleNuevo);
                continue;
            }

            // Al volver a contar el mismo producto/lote se conserva la última cantidad ingresada.
            detalleExistente.setCantidadFisica(detalleNuevo.getCantidadFisica());
            detalleExistente.setFechaVencimiento(detalleNuevo.getFechaVencimiento());
            detalleExistente.setObservaciones(detalleNuevo.getObservaciones());

            List<DetalleConteo> repetidos = existente.getDetalles().stream()
                    .filter(detalle -> detalle != detalleExistente)
                    .filter(detalle -> claveProducto(detalle).equals(claveProducto(detalleNuevo)))
                    .toList();
            existente.getDetalles().removeAll(repetidos);
            reemplazados.addAll(repetidos);
        }
        return reemplazados;
    }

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

            // Los datos identificadores provienen del snapshot.
            detalle.setCodigoProducto(producto.getCodigo());
            detalle.setNombreProducto(producto.getNombre());
            detalle.setFormato(producto.getFormato());
            detalle.setLote(producto.getLote());
            detalle.setSnapshotId(producto.getId());
        }

        java.util.Set<String> productos = new java.util.HashSet<>();
        for (DetalleConteo detalle : registro.getDetalles()) {
            if (!productos.add(claveProducto(detalle))) {
                throw new IllegalStateException("El producto " + detalle.getCodigoProducto()
                        + " está repetido en este conteo. Regístralo en una sola fila con la cantidad total de la ubicación.");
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
