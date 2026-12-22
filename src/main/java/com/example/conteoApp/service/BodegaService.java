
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

    public synchronized List<Bodega> listarBodegas() {
        return new ArrayList<>(bodegas.values());
    }

    public synchronized Bodega obtenerBodega(Long id) {
        return bodegas.get(id);
    }

    /**
     * Reemplaza todas las bodegas por las recibidas.
     * Se utiliza en la importación masiva de Excel.
     */
    public synchronized void reemplazarTodasLasBodegas(List<Bodega> nuevasBodegas) {

        if (nuevasBodegas == null || nuevasBodegas.isEmpty()) {
            throw new IllegalArgumentException(
                    "No hay bodegas para importar.");
        }

        // Validar nombres duplicados antes de modificar la lista.
        Set<String> nombres = new HashSet<>();

        for (Bodega bodega : nuevasBodegas) {

            if (bodega == null || bodega.getNombre() == null
                    || bodega.getNombre().isBlank()) {
                throw new IllegalArgumentException(
                        "Todas las bodegas deben tener un nombre.");
            }

            String nombre = normalizarTexto(bodega.getNombre());

            if (!nombres.add(nombre)) {
                throw new IllegalArgumentException(
                        "Bodega duplicada: " + bodega.getNombre());
            }

            if (bodega.getRacks() == null || bodega.getRacks().isEmpty()) {
                throw new IllegalArgumentException(
                        "La bodega " + bodega.getNombre()
                                + " no contiene racks.");
            }

            Set<String> codigosRack = new HashSet<>();

            for (Rack rack : bodega.getRacks()) {

                if (rack == null || rack.getCodigo() == null
                        || rack.getCodigo().isBlank()) {
                    throw new IllegalArgumentException(
                            "Hay un rack sin código en la bodega "
                                    + bodega.getNombre());
                }

                if (!codigosRack.add(normalizarTexto(rack.getCodigo()))) {
                    throw new IllegalArgumentException(
                            "Rack duplicado: " + rack.getCodigo()
                                    + " en la bodega " + bodega.getNombre());
                }

                if (rack.getUbicaciones() == null
                        || rack.getUbicaciones().isEmpty()) {
                    throw new IllegalArgumentException(
                            "El rack " + rack.getCodigo()
                                    + " no contiene ubicaciones.");
                }
            }
        }

        // La validación terminó. Ahora se reemplaza la lista central.
        bodegas.clear();

        siguienteIdBodega = 1L;
        siguienteIdRack = 1L;
        siguienteIdUbicacion = 1L;

        for (Bodega bodega : nuevasBodegas) {

            bodega.setId(siguienteIdBodega++);
            bodega.setNombre(bodega.getNombre().trim());
            bodega.setUtilizaRacks(true);
            bodega.setDescripcion(
                    bodega.getDescripcion() == null
                            ? ""
                            : bodega.getDescripcion());

            if (bodega.getUbicaciones() == null) {
                bodega.setUbicaciones(new ArrayList<>());
            }

            for (Rack rack : bodega.getRacks()) {

                rack.setId(siguienteIdRack++);
                rack.setCodigo(rack.getCodigo().trim());

                if (rack.getNiveles() == null) {
                    rack.setNiveles(new ArrayList<>());
                }

                for (Ubicacion ubicacion : rack.getUbicaciones()) {
                    ubicacion.setId(siguienteIdUbicacion++);
                }
            }

            bodegas.put(bodega.getId(), bodega);
        }
    }

    public synchronized Bodega guardarBodega(Bodega bodega) {

        validarBodega(bodega);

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

        Bodega existente = bodegas.get(bodega.getId());

        if (existente == null) {
            throw new IllegalArgumentException("La bodega no existe.");
        }

        if (!bodega.isUtilizaRacks()
                && !existente.getRacks().isEmpty()) {
            throw new IllegalArgumentException(
                    "No puedes desactivar los racks mientras existan racks registrados.");
        }

        existente.setNombre(bodega.getNombre().trim());
        existente.setDescripcion(bodega.getDescripcion());
        existente.setUtilizaRacks(bodega.isUtilizaRacks());

        return existente;
    }


    public synchronized void eliminarBodega(Long id) {

        Bodega bodega = obtenerBodega(id);

        if (bodega == null) {
            throw new IllegalArgumentException("La bodega no existe.");
        }

        // Eliminar todos los racks y sus ubicaciones asociadas.
        if (bodega.getRacks() != null) {
            bodega.getRacks().clear();
        }

        // Eliminar ubicaciones directas de la bodega.
        if (bodega.getUbicaciones() != null) {
            bodega.getUbicaciones().clear();
        }

        // Eliminar la bodega de la lista central.
        bodegas.remove(id);
    }


    // =================================
    // GESTION DE RACKS
    // =================================


    public synchronized Rack guardarRack(Long idBodega, Rack rack) {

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

        // Validar código duplicado dentro de la bodega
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

        // =================================
        // REGISTRAR NUEVO RACK
        // =================================

        if (rack.getId() == null) {

            rack.setId(siguienteIdRack++);
            rack.setCodigo(codigo);

            if (rack.getUbicaciones() == null) {
                rack.setUbicaciones(new ArrayList<>());
            }

            // Crear las ubicaciones correspondientes a cada ROW y posición
            for (NivelRack nivel : rack.getNiveles()) {

                String fila = nivel.getNumero().trim();
                String posicion = nivel.getCantidadPosiciones().trim();

                Ubicacion ubicacion = new Ubicacion(
                        siguienteIdUbicacion++,
                        fila,
                        posicion
                );

                rack.getUbicaciones().add(ubicacion);
            }

            bodega.getRacks().add(rack);

            return rack;
        }

        // =================================
        // ACTUALIZAR RACK EXISTENTE
        // =================================

        Rack existente = obtenerRack(bodega, rack.getId());

        if (existente == null) {
            throw new IllegalArgumentException(
                    "El rack no existe."
            );
        }

        // Obtener ubicaciones anteriores
        List<Ubicacion> ubicacionesAnteriores =
                existente.getUbicaciones() != null
                        ? existente.getUbicaciones()
                        : new ArrayList<>();

        // Construir nuevas ubicaciones según el formulario
        List<Ubicacion> ubicacionesActualizadas = new ArrayList<>();

        for (NivelRack nivel : rack.getNiveles()) {

            String fila = nivel.getNumero().trim();
            String posicion = nivel.getCantidadPosiciones().trim();

            // Buscar si la combinación ya existía
            Ubicacion ubicacionExistente = ubicacionesAnteriores.stream()
                    .filter(u ->
                            u.getFila() != null
                                    && u.getPosicion() != null
                                    && u.getFila().equalsIgnoreCase(fila)
                                    && u.getPosicion().equalsIgnoreCase(posicion)
                    )
                    .findFirst()
                    .orElse(null);

            if (ubicacionExistente != null) {

                // Mantener la ubicación y su ID
                ubicacionesActualizadas.add(ubicacionExistente);

            } else {

                // Registrar nueva combinación
                Ubicacion nuevaUbicacion = new Ubicacion(
                        siguienteIdUbicacion++,
                        fila,
                        posicion
                );

                ubicacionesActualizadas.add(nuevaUbicacion);
            }
        }

        // Actualizar información del rack
        existente.setCodigo(codigo);

        existente.setNiveles(
                new ArrayList<>(rack.getNiveles())
        );

        // Reemplazar las ubicaciones con las del formulario
        // Las combinaciones eliminadas dejan de existir
        existente.setUbicaciones(ubicacionesActualizadas);

        return existente;
    }


    public synchronized Rack obtenerRack(Bodega bodega, Long idRack) {

        if (bodega == null || bodega.getRacks() == null) {
            return null;
        }

        return bodega.getRacks().stream()
                .filter(r -> Objects.equals(r.getId(), idRack))
                .findFirst()
                .orElse(null);
    }


    public synchronized void eliminarRack(Long idBodega, Long idRack) {

        Bodega bodega = obtenerBodega(idBodega);

        if (bodega == null) {
            throw new IllegalArgumentException("La bodega no existe.");
        }

        Rack rack = obtenerRack(bodega, idRack);

        if (rack == null) {
            throw new IllegalArgumentException("El rack no existe.");
        }

        // Eliminar todas las ubicaciones del rack.
        if (rack.getUbicaciones() != null) {
            rack.getUbicaciones().clear();
        }

        // Eliminar todas las ROW configuradas.
        if (rack.getNiveles() != null) {
            rack.getNiveles().clear();
        }

        // Eliminar el rack de la bodega.
        bodega.getRacks().remove(rack);
    }


    // =================================
    // UBICACIONES DIRECTAS DE BODEGA
    // =================================

    public synchronized Ubicacion guardarUbicacionBodega(
            Long idBodega,
            Ubicacion ubicacion) {

        Bodega bodega = obtenerBodega(idBodega);

        if (bodega == null) {
            throw new IllegalArgumentException("La bodega no existe.");
        }

        if (bodega.isUtilizaRacks()) {
            throw new IllegalArgumentException(
                    "Esta bodega utiliza racks. Registra la ubicación dentro de un rack.");
        }

        validarUbicacion(ubicacion);

        if (bodega.getUbicaciones() == null) {
            bodega.setUbicaciones(new ArrayList<>());
        }

        validarUbicacionDuplicada(bodega.getUbicaciones(), ubicacion);

        ubicacion.setId(siguienteIdUbicacion++);
        bodega.getUbicaciones().add(ubicacion);

        return ubicacion;
    }

    public synchronized void eliminarUbicacionBodega(
            Long idBodega,
            Long idUbicacion) {

        Bodega bodega = obtenerBodega(idBodega);

        if (bodega == null) {
            throw new IllegalArgumentException("La bodega no existe.");
        }

        boolean eliminado = bodega.getUbicaciones()
                .removeIf(u -> Objects.equals(u.getId(), idUbicacion));

        if (!eliminado) {
            throw new IllegalArgumentException("La ubicación no existe.");
        }
    }

    // =================================
    // UBICACIONES DE RACK
    // =================================

    public synchronized Ubicacion guardarUbicacionRack(
            Long idBodega,
            Long idRack,
            Ubicacion ubicacion) {

        Bodega bodega = obtenerBodega(idBodega);

        if (bodega == null) {
            throw new IllegalArgumentException("La bodega no existe.");
        }

        if (!bodega.isUtilizaRacks()) {
            throw new IllegalArgumentException(
                    "Esta bodega no utiliza racks.");
        }

        Rack rack = obtenerRack(bodega, idRack);

        if (rack == null) {
            throw new IllegalArgumentException(
                    "El rack no existe en esta bodega.");
        }

        validarUbicacion(ubicacion);

        if (rack.getUbicaciones() == null) {
            rack.setUbicaciones(new ArrayList<>());
        }

        validarUbicacionDuplicada(rack.getUbicaciones(), ubicacion);

        ubicacion.setId(siguienteIdUbicacion++);
        rack.getUbicaciones().add(ubicacion);

        return ubicacion;
    }

    public synchronized void eliminarUbicacionRack(
            Long idBodega,
            Long idRack,
            Long idUbicacion) {

        Bodega bodega = obtenerBodega(idBodega);

        if (bodega == null) {
            throw new IllegalArgumentException("La bodega no existe.");
        }

        Rack rack = obtenerRack(bodega, idRack);

        if (rack == null) {
            throw new IllegalArgumentException("El rack no existe.");
        }

        boolean eliminado = rack.getUbicaciones()
                .removeIf(u -> Objects.equals(u.getId(), idUbicacion));

        if (!eliminado) {
            throw new IllegalArgumentException("La ubicación no existe.");
        }
    }

    // =================================
    // VALIDACIONES
    // =================================

    private void validarBodega(Bodega bodega) {

        if (bodega == null) {
            throw new IllegalArgumentException(
                    "La información de la bodega es obligatoria.");
        }

        if (bodega.getNombre() == null
                || bodega.getNombre().isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre de la bodega es obligatorio.");
        }

        String nombre = bodega.getNombre().trim();

        boolean duplicado = bodegas.values().stream()
                .anyMatch(b ->
                        b.getNombre().equalsIgnoreCase(nombre)
                                && !Objects.equals(b.getId(), bodega.getId()));

        if (duplicado) {
            throw new IllegalArgumentException(
                    "Ya existe una bodega con ese nombre.");
        }
    }

    private void validarRack(Rack rack) {

        if (rack.getNiveles() == null || rack.getNiveles().isEmpty()) {
            throw new IllegalArgumentException(
                    "El rack debe tener al menos una ROW.");
        }

        for (int i = 0; i < rack.getNiveles().size(); i++) {

            NivelRack actual = rack.getNiveles().get(i);

            if (actual == null
                    || actual.getNumero() == null
                    || actual.getNumero().isBlank()
                    || actual.getCantidadPosiciones() == null
                    || actual.getCantidadPosiciones().isBlank()) {
                throw new IllegalArgumentException(
                        "Todos los campos ROW y posición son obligatorios.");
            }

            for (int j = 0; j < i; j++) {

                NivelRack anterior = rack.getNiveles().get(j);

                boolean mismaRow = actual.getNumero().trim()
                        .equalsIgnoreCase(anterior.getNumero().trim());

                boolean mismaPosicion = actual.getCantidadPosiciones().trim()
                        .equalsIgnoreCase(anterior.getCantidadPosiciones().trim());

                if (mismaRow && mismaPosicion) {
                    throw new IllegalArgumentException(
                            "No puede repetirse la combinación ROW y posición.");
                }
            }
        }
    }

    private void validarUbicacion(Ubicacion ubicacion) {

        if (ubicacion == null) {
            throw new IllegalArgumentException(
                    "La información de la ubicación es obligatoria.");
        }

        if (ubicacion.getFila() == null
                || ubicacion.getFila().isBlank()) {
            throw new IllegalArgumentException("La fila es obligatoria.");
        }

        if (ubicacion.getPosicion() == null
                || ubicacion.getPosicion().isBlank()) {
            throw new IllegalArgumentException("La posición es obligatoria.");
        }

        ubicacion.setFila(ubicacion.getFila().trim());
        ubicacion.setPosicion(ubicacion.getPosicion().trim());
    }

    private void validarUbicacionDuplicada(
            List<Ubicacion> ubicaciones,
            Ubicacion nueva) {

        boolean duplicada = ubicaciones.stream()
                .anyMatch(u ->
                        u.getFila().equalsIgnoreCase(nueva.getFila())
                                && u.getPosicion().equalsIgnoreCase(nueva.getPosicion()));

        if (duplicada) {
            throw new IllegalArgumentException(
                    "Ya existe esa combinación de fila y posición.");
        }
    }

    private String normalizarTexto(String texto) {
        return texto == null
                ? ""
                : texto.trim().replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }
}
