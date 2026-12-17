package com.example.conteoApp.service;



import com.example.conteoApp.model.Bodega;
import com.example.conteoApp.model.Rack;
import com.example.conteoApp.model.NivelRack;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class BodegaService {

    private final Map<Long, Bodega> bodegas = new LinkedHashMap<>();

    private Long siguienteIdBodega = 1L;
    private Long siguienteIdRack = 1L;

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

        // Validar antes de modificar
        if (!bodega.isUtilizaRacks()
                && !existente.getRacks().isEmpty()) {

            throw new IllegalArgumentException(
                    "No puedes desactivar los racks mientras existan racks registrados."
            );
        }

        // Actualizar información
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

        boolean eliminado = bodega.getRacks()
                .removeIf(r -> Objects.equals(r.getId(), idRack));

        if (!eliminado) {
            throw new IllegalArgumentException(
                    "El rack no existe."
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

    private void validarRack(Rack rack) {

        if (rack == null) {
            throw new IllegalArgumentException(
                    "La información del rack es obligatoria."
            );
        }

        if (rack.getCodigo() == null
                || rack.getCodigo().isBlank()) {

            throw new IllegalArgumentException(
                    "La numeración del rack es obligatoria."
            );
        }

        if (rack.getNiveles() == null
                || rack.getNiveles().isEmpty()) {

            throw new IllegalArgumentException(
                    "El rack debe tener al menos un nivel."
            );
        }

        Set<Integer> numerosNiveles = new HashSet<>();

        for (NivelRack nivel : rack.getNiveles()) {

            if (nivel == null
                    || nivel.getNumero() == null
                    || nivel.getNumero() <= 0) {

                throw new IllegalArgumentException(
                        "El número del nivel debe ser mayor que cero."
                );
            }

            if (!numerosNiveles.add(nivel.getNumero())) {
                throw new IllegalArgumentException(
                        "No puede haber niveles duplicados en un rack."
                );
            }

            if (nivel.getCantidadPosiciones() == null
                    || nivel.getCantidadPosiciones() <= 0) {

                throw new IllegalArgumentException(
                        "Cada nivel debe tener al menos una posición."
                );
            }
        }
    }
}
