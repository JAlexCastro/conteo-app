package com.example.conteoApp.reporte.application;

import com.example.conteoApp.bodega.application.BodegaService;
import com.example.conteoApp.bodega.domain.Bodega;
import com.example.conteoApp.bodega.domain.Rack;
import com.example.conteoApp.conteo.domain.DetalleConteo;
import com.example.conteoApp.conteo.domain.RegistroConteo;
import com.example.conteoApp.inventario.domain.Inventario;
import com.example.conteoApp.reporte.domain.LineaInventariada;
import com.example.conteoApp.usuario.domain.UsuarioEntity;
import com.example.conteoApp.usuario.domain.UsuarioRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Reúne todo lo contado en un inventario, con su lote y ubicación. */
@Service
public class InventariadoService {
    private final BodegaService bodegaService;
    private final UsuarioRepository usuarioRepository;

    public InventariadoService(BodegaService bodegaService, UsuarioRepository usuarioRepository) {
        this.bodegaService = bodegaService;
        this.usuarioRepository = usuarioRepository;
    }

    public List<LineaInventariada> listar(Inventario inventario) {
        Map<Long, String> usuarios = new HashMap<>();
        for (UsuarioEntity usuario : usuarioRepository.buscarTodos()) {
            usuarios.put(usuario.getId(), usuario.getUsername());
        }
        Map<Long, Bodega> bodegas = new HashMap<>();
        for (Bodega bodega : bodegaService.listarBodegas()) {
            bodegas.put(bodega.getId(), bodega);
        }

        List<LineaInventariada> lineas = new ArrayList<>();
        for (RegistroConteo registro : inventario.getRegistros()) {
            Bodega bodega = bodegas.get(registro.getBodegaId());
            Rack rack = bodegaService.obtenerRack(bodega, registro.getRackId());
            String usuario = registro.getUserId() == null ? null : usuarios.get(registro.getUserId());
            for (DetalleConteo detalle : registro.getDetalles()) {
                lineas.add(new LineaInventariada(
                        bodega == null ? "No disponible" : bodega.getNombre(),
                        rack == null ? null : rack.getCodigo(), registro.getFila(), registro.getPosicion(),
                        detalle.getCodigoProducto(), detalle.getNombreProducto(), detalle.getLote(),
                        detalle.getCantidadFisica(), detalle.getFormato(), detalle.getFechaVencimiento(),
                        detalle.getObservaciones(), usuario == null ? "Sin usuario" : usuario,
                        registro.getFechaRegistro()));
            }
        }
        lineas.sort(por(LineaInventariada::bodega).thenComparing(por(LineaInventariada::rack))
                .thenComparing(por(LineaInventariada::row)).thenComparing(por(LineaInventariada::posicion))
                .thenComparing(por(LineaInventariada::codigo)).thenComparing(por(LineaInventariada::lote)));
        return lineas;
    }

    private static Comparator<LineaInventariada> por(Function<LineaInventariada, String> campo) {
        return Comparator.comparing(campo, Comparator.nullsFirst(String.CASE_INSENSITIVE_ORDER));
    }
}
