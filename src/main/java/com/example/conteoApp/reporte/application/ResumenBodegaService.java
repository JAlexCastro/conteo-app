
package com.example.conteoApp.reporte.application;
import com.example.conteoApp.bodega.application.BodegaService;
import com.example.conteoApp.inventario.application.InventarioService;

import com.example.conteoApp.bodega.domain.Bodega;
import com.example.conteoApp.conteo.domain.DetalleConteo;
import com.example.conteoApp.inventario.domain.Inventario;
import com.example.conteoApp.bodega.domain.Rack;
import com.example.conteoApp.conteo.domain.RegistroConteo;
import com.example.conteoApp.reporte.domain.ResumenBodega;
import com.example.conteoApp.reporte.domain.ResumenProducto;
import com.example.conteoApp.reporte.domain.ResumenUbicacion;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class ResumenBodegaService {

    private final InventarioService inventarioService;
    private final BodegaService bodegaService;

    public ResumenBodegaService(
            InventarioService inventarioService,
            BodegaService bodegaService) {

        this.inventarioService = inventarioService;
        this.bodegaService = bodegaService;
    }

    /**
     * Construye el resumen de las bodegas con registros de conteo.
     */
    public List<ResumenBodega> generarResumen(Long inventarioId) {

        Inventario inventario =
                inventarioService.obtenerInventario(inventarioId);

        List<ResumenBodega> resumenes = new ArrayList<>();

        for (RegistroConteo registro : inventario.getRegistros()) {

            Bodega bodega =
                    bodegaService.obtenerBodega(registro.getBodegaId());

            if (bodega == null) {
                continue;
            }

            // Obtiene o crea el resumen de la bodega.
            ResumenBodega resumen = resumenes.stream()
                    .filter(r -> Objects.equals(
                            r.getBodegaId(),
                            bodega.getId()))
                    .findFirst()
                    .orElseGet(() -> {

                        ResumenBodega nuevo = new ResumenBodega(
                                bodega.getId(),
                                bodega.getNombre());

                        resumenes.add(nuevo);

                        return nuevo;
                    });

            // Recupera el código del rack cuando corresponde.
            String rackCodigo = null;

            if (registro.getRackId() != null) {

                Rack rack = bodegaService.obtenerRack(
                        bodega,
                        registro.getRackId());

                if (rack != null) {
                    rackCodigo = rack.getCodigo();
                }
            }

            final String codigoRack = rackCodigo;

            // Identifica la ubicación completa.
            ResumenUbicacion ubicacion = resumen.getUbicaciones()
                    .stream()
                    .filter(u -> Objects.equals(
                            u.getRackId(),
                            registro.getRackId()))
                    .filter(u -> Objects.equals(
                            u.getNivel(),
                            registro.getNivel()))
                    .filter(u -> Objects.equals(
                            u.getFila(),
                            registro.getFila()))
                    .filter(u -> Objects.equals(
                            u.getPosicion(),
                            registro.getPosicion()))
                    .findFirst()
                    .orElseGet(() -> {

                        ResumenUbicacion nueva = new ResumenUbicacion(
                                registro.getRackId(),
                                codigoRack,
                                registro.getNivel(),
                                registro.getFila(),
                                registro.getPosicion());

                        resumen.getUbicaciones().add(nueva);

                        return nueva;
                    });

            // Incorpora cada producto y lote.
            for (DetalleConteo detalle : registro.getDetalles()) {

                ResumenProducto producto = new ResumenProducto(
                        detalle.getCodigoProducto(),
                        detalle.getNombreProducto(),
                        detalle.getFormato(),
                        detalle.getLote(),
                        detalle.getCantidadFisica(),
                        detalle.getFechaVencimiento(),
                        detalle.getObservaciones());

                ubicacion.agregarProducto(producto);
            }
        }

        return resumenes;
    }
}
