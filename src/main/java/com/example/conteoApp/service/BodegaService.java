
package com.example.conteoApp.service;

import com.example.conteoApp.model.Bodega;
import com.example.conteoApp.model.Rack;
import com.example.conteoApp.model.NivelRack;
import com.example.conteoApp.model.Ubicacion;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class BodegaService {

    private final Map<Long, Bodega> bodegas = new LinkedHashMap<>();

    private Long siguienteIdBodega = 1L;
    private Long siguienteIdRack = 1L;
    private Long siguienteIdUbicacion = 1L;

    // =================================
    // GESTION DE BODEGAS
    // =================================

    public List<Bodega> listarBodegas() {
        return new ArrayList<>(bodegas.values());
    }

    public Bodega obtenerBodega(Long id) {
        return bodegas.get(id);
    }

    public Bodega guardarBodega(Bodega bodega) {

        validarBodega(bodega);

        // Registrar nueva bodega
        if (bodega.getId() == null) {

            bodega.setId(siguienteIdBodega++);

            if (bodega.getRacks() == null) {
                bodega.setRacks(new ArrayList<>());
            }

            if (bodega.getUbicaciones() == null) {
                bodega.setUbicaciones(new ArrayList<>());
            }

            bodegas.put(bodega.getId(), bodega);

            return bodega;
        }

        // Buscar bodega existente
        Bodega existente = bodegas.get(bodega.getId());

        if (existente == null) {
            throw new IllegalArgumentException(
                    "La bodega no existe."
            );
        }

        // No permitir desactivar racks si existen racks registrados
        if (!bodega.isUtilizaRacks()
                && !existente.getRacks().isEmpty()) {

            throw new IllegalArgumentException(
                    "No puedes desactivar los racks mientras existan racks registrados."
            );
        }

        existente.setNombre(bodega.getNombre().trim());
        existente.setDescripcion(bodega.getDescripcion());
        existente.setUtilizaRacks(bodega.isUtilizaRacks());

        return existente;
    }

    public void eliminarBodega(Long id) {

        Bodega bodega = obtenerBodega(id);

        if (bodega == null) {
            throw new IllegalArgumentException(
                    "La bodega no existe."
            );
        }

        if (!bodega.getRacks().isEmpty()) {
            throw new IllegalArgumentException(
                    "No puedes eliminar una bodega que contiene racks."
            );
        }

        if (!bodega.getUbicaciones().isEmpty()) {
            throw new IllegalArgumentException(
                    "No puedes eliminar una bodega que contiene ubicaciones."
            );
        }

        bodegas.remove(id);
    }

    // =================================
    // GESTION DE RACKS
    // =================================

    public Rack guardarRack(Long idBodega, Rack rack) {

        Bodega bodega = obtenerBodega(idBodega);

        if (bodega == null) {
            throw new IllegalArgumentException(
                    "La bodega no existe."
            );
        }

        if (!bodega.isUtilizaRacks()) {
            throw new IllegalArgumentException(
                    "Esta bodega no utiliza racks."
            );
        }

        validarRack(rack);

        String codigo = rack.getCodigo().trim();

        // Validar numeración duplicada
        boolean duplicado = bodega.getRacks().stream()
                .anyMatch(r ->
                        r.getCodigo().equalsIgnoreCase(codigo)
                                && !Objects.equals(r.getId(), rack.getId())
                );

        if (duplicado) {
            throw new IllegalArgumentException(
                    "Ya existe un rack con esa numeración en esta bodega."
            );
        }

        // Registrar nuevo rack
        if (rack.getId() == null) {

            rack.setId(siguienteIdRack++);
            rack.setCodigo(codigo);

            if (rack.getUbicaciones() == null) {
                rack.setUbicaciones(new ArrayList<>());
            }

            bodega.getRacks().add(rack);

            return rack;
        }

        // Actualizar rack existente
        Rack existente = obtenerRack(bodega, rack.getId());

        if (existente == null) {
            throw new IllegalArgumentException(
                    "El rack no existe."
            );
        }

        existente.setCodigo(codigo);

        existente.setNiveles(
                rack.getNiveles() != null
                        ? rack.getNiveles()
                        : new ArrayList<>()
        );

        // No reemplazamos las ubicaciones existentes.
        // Así se conservan al editar el rack.

        return existente;
    }

    public Rack obtenerRack(Bodega bodega, Long idRack) {

        if (bodega == null || bodega.getRacks() == null) {
            return null;
        }

        return bodega.getRacks().stream()
                .filter(r -> Objects.equals(r.getId(), idRack))
                .findFirst()
                .orElse(null);
    }

    public void eliminarRack(Long idBodega, Long idRack) {

        Bodega bodega = obtenerBodega(idBodega);

        if (bodega == null) {
            throw new IllegalArgumentException(
                    "La bodega no existe."
            );
        }

        Rack rack = obtenerRack(bodega, idRack);

        if (rack == null) {
            throw new IllegalArgumentException(
                    "El rack no existe."
            );
        }

        if (rack.getUbicaciones() != null
                && !rack.getUbicaciones().isEmpty()) {

            throw new IllegalArgumentException(
                    "No puedes eliminar un rack que contiene ubicaciones."
            );
        }

        bodega.getRacks().remove(rack);
    }

    // =================================
    // UBICACIONES DIRECTAS DE BODEGA
    // =================================

    public Ubicacion guardarUbicacionBodega(
            Long idBodega,
            Ubicacion ubicacion) {

        Bodega bodega = obtenerBodega(idBodega);

        if (bodega == null) {
            throw new IllegalArgumentException(
                    "La bodega no existe."
            );
        }

        if (bodega.isUtilizaRacks()) {
            throw new IllegalArgumentException(
                    "Esta bodega utiliza racks. Registra la ubicación dentro de un rack."
            );
        }

        validarUbicacion(ubicacion);

        if (bodega.getUbicaciones() == null) {
            bodega.setUbicaciones(new ArrayList<>());
        }

        validarUbicacionDuplicada(
                bodega.getUbicaciones(),
                ubicacion
        );

        ubicacion.setId(siguienteIdUbicacion++);

        bodega.getUbicaciones().add(ubicacion);

        return ubicacion;
    }

    public void eliminarUbicacionBodega(
            Long idBodega,
            Long idUbicacion) {

        Bodega bodega = obtenerBodega(idBodega);

        if (bodega == null) {
            throw new IllegalArgumentException(
                    "La bodega no existe."
            );
        }

        boolean eliminado = bodega.getUbicaciones()
                .removeIf(u -> Objects.equals(u.getId(), idUbicacion));

        if (!eliminado) {
            throw new IllegalArgumentException(
                    "La ubicación no existe."
            );
        }
    }

    // =================================
    // UBICACIONES DE RACK
    // =================================

    public Ubicacion guardarUbicacionRack(
            Long idBodega,
            Long idRack,
            Ubicacion ubicacion) {

        Bodega bodega = obtenerBodega(idBodega);

        if (bodega == null) {
            throw new IllegalArgumentException(
                    "La bodega no existe."
            );
        }

        if (!bodega.isUtilizaRacks()) {
            throw new IllegalArgumentException(
                    "Esta bodega no utiliza racks."
            );
        }

        Rack rack = obtenerRack(bodega, idRack);

        if (rack == null) {
            throw new IllegalArgumentException(
                    "El rack no existe en esta bodega."
            );
        }

        validarUbicacion(ubicacion);

        if (rack.getUbicaciones() == null) {
            rack.setUbicaciones(new ArrayList<>());
        }

        validarUbicacionDuplicada(
                rack.getUbicaciones(),
                ubicacion
        );

        ubicacion.setId(siguienteIdUbicacion++);

        rack.getUbicaciones().add(ubicacion);

        return ubicacion;
    }

    public void eliminarUbicacionRack(
            Long idBodega,
            Long idRack,
            Long idUbicacion) {

        Bodega bodega = obtenerBodega(idBodega);

        if (bodega == null) {
            throw new IllegalArgumentException(
                    "La bodega no existe."
            );
        }

        Rack rack = obtenerRack(bodega, idRack);

        if (rack == null) {
            throw new IllegalArgumentException(
                    "El rack no existe."
            );
        }

        boolean eliminado = rack.getUbicaciones()
                .removeIf(u -> Objects.equals(u.getId(), idUbicacion));

        if (!eliminado) {
            throw new IllegalArgumentException(
                    "La ubicación no existe."
            );
        }
    }

    // =================================
    // VALIDACIONES
    // =================================

    private void validarBodega(Bodega bodega) {

        if (bodega == null) {
            throw new IllegalArgumentException(
                    "La información de la bodega es obligatoria."
            );
        }

        if (bodega.getNombre() == null
                || bodega.getNombre().isBlank()) {

            throw new IllegalArgumentException(
                    "El nombre de la bodega es obligatorio."
            );
        }

        String nombre = bodega.getNombre().trim();

        boolean duplicado = bodegas.values().stream()
                .anyMatch(b ->
                        b.getNombre().equalsIgnoreCase(nombre)
                                && !Objects.equals(b.getId(), bodega.getId())
                );

        if (duplicado) {
            throw new IllegalArgumentException(
                    "Ya existe una bodega con ese nombre."
            );
        }
    }

    // =================================
    // VALIDAR RACK Y NIVELES DE TEXTO
    // =================================

    private void validarRack(Rack rack) {

        if (rack.getNiveles() == null || rack.getNiveles().isEmpty()) {
            throw new IllegalArgumentException(
                    "El rack debe tener al menos una ROW."
            );
        }

        for (int i = 0; i < rack.getNiveles().size(); i++) {

            NivelRack actual = rack.getNiveles().get(i);

            if (actual == null
                    || actual.getNumero() == null
                    || actual.getNumero().isBlank()
                    || actual.getCantidadPosiciones() == null
                    || actual.getCantidadPosiciones().isBlank()) {

                throw new IllegalArgumentException(
                        "Todos los campos ROW y posición son obligatorios."
                );
            }

            for (int j = 0; j < i; j++) {

                NivelRack anterior = rack.getNiveles().get(j);

                boolean mismaRow = actual.getNumero().trim()
                        .equalsIgnoreCase(anterior.getNumero().trim());

                boolean mismaPosicion = actual.getCantidadPosiciones().trim()
                        .equalsIgnoreCase(anterior.getCantidadPosiciones().trim());

                if (mismaRow && mismaPosicion) {
                    throw new IllegalArgumentException(
                            "No puede repetirse la combinación ROW y posición."
                    );
                }
            }
        }
    }

    // =================================
    // VALIDAR UBICACION
    // =================================

    private void validarUbicacion(Ubicacion ubicacion) {

        if (ubicacion == null) {
            throw new IllegalArgumentException(
                    "La información de la ubicación es obligatoria."
            );
        }

        if (ubicacion.getFila() == null
                || ubicacion.getFila().isBlank()) {

            throw new IllegalArgumentException(
                    "La fila es obligatoria."
            );
        }

        if (ubicacion.getPosicion() == null
                || ubicacion.getPosicion().isBlank()) {

            throw new IllegalArgumentException(
                    "La posición es obligatoria."
            );
        }

        ubicacion.setFila(ubicacion.getFila().trim());
        ubicacion.setPosicion(ubicacion.getPosicion().trim());
    }

    // =================================
    // VALIDAR UBICACIONES DUPLICADAS
    // =================================

    private void validarUbicacionDuplicada(
            List<Ubicacion> ubicaciones,
            Ubicacion nueva) {

        boolean duplicada = ubicaciones.stream()
                .anyMatch(u ->
                        u.getFila().equalsIgnoreCase(nueva.getFila())
                                && u.getPosicion().equalsIgnoreCase(nueva.getPosicion())
                );

        if (duplicada) {
            throw new IllegalArgumentException(
                    "Ya existe esa combinación de fila y posición."
            );
        }
    }
}
