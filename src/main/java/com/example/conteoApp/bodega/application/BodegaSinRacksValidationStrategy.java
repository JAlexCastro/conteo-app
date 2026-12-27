package com.example.conteoApp.bodega.application;

import com.example.conteoApp.bodega.domain.Bodega;
import com.example.conteoApp.bodega.domain.Ubicacion;
import com.example.conteoApp.conteo.domain.RegistroConteo;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

@Component
public class BodegaSinRacksValidationStrategy implements UbicacionValidationStrategy {
    @Override public boolean soporta(Bodega bodega) { return !bodega.isUtilizaRacks(); }

    @Override
    public void validar(Bodega bodega, RegistroConteo registro) {
        if (registro.getRackId() != null || registro.getNivel() != null) {
            throw new IllegalArgumentException("Esta bodega no utiliza racks ni niveles.");
        }
        List<Ubicacion> ubicaciones = bodega.getUbicaciones();
        if (ubicaciones == null || ubicaciones.isEmpty()) {
            registro.setFila(null);
            registro.setPosicion(null);
            return;
        }
        requerido(registro.getFila(), "Debe seleccionar una fila.");
        requerido(registro.getPosicion(), "Debe seleccionar una posición.");
        if (ubicaciones.stream().filter(Objects::nonNull)
                .noneMatch(u -> Objects.equals(u.getFila(), registro.getFila())
                        && Objects.equals(u.getPosicion(), registro.getPosicion()))) {
            throw new IllegalArgumentException("La fila y posición no existen en esta bodega.");
        }
    }

    static void requerido(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) throw new IllegalArgumentException(mensaje);
    }
}
