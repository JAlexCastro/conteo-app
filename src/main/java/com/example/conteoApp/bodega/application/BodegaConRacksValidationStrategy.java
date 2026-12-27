package com.example.conteoApp.bodega.application;

import com.example.conteoApp.bodega.domain.Bodega;
import com.example.conteoApp.bodega.domain.Rack;
import com.example.conteoApp.bodega.domain.Ubicacion;
import com.example.conteoApp.conteo.domain.RegistroConteo;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

@Component
public class BodegaConRacksValidationStrategy implements UbicacionValidationStrategy {
    @Override public boolean soporta(Bodega bodega) { return bodega.isUtilizaRacks(); }

    @Override
    public void validar(Bodega bodega, RegistroConteo registro) {
        if (registro.getRackId() == null) throw new IllegalArgumentException("Debe seleccionar un rack.");
        Rack rack = bodega.getRacks() == null ? null : bodega.getRacks().stream()
                .filter(Objects::nonNull).filter(item -> Objects.equals(item.getId(), registro.getRackId()))
                .findFirst().orElse(null);
        if (rack == null) throw new IllegalArgumentException("El rack seleccionado no existe.");
        List<Ubicacion> ubicaciones = rack.getUbicaciones();
        if (ubicaciones == null || ubicaciones.isEmpty()) {
            registro.setNivel(null); registro.setFila(null); registro.setPosicion(null); return;
        }
        BodegaSinRacksValidationStrategy.requerido(registro.getNivel(), "Debe seleccionar una ROW.");
        BodegaSinRacksValidationStrategy.requerido(registro.getPosicion(), "Debe seleccionar una posición.");
        registro.setFila(registro.getNivel());
        boolean nivelValido = rack.getNiveles() != null && rack.getNiveles().stream()
                .anyMatch(n -> n != null && Objects.equals(n.getNumero(), registro.getNivel()));
        if (!nivelValido) throw new IllegalArgumentException("La ROW seleccionada no existe en este rack.");
        boolean ubicacionValida = ubicaciones.stream().filter(Objects::nonNull)
                .anyMatch(u -> Objects.equals(u.getFila(), registro.getFila())
                        && Objects.equals(u.getPosicion(), registro.getPosicion()));
        if (!ubicacionValida) throw new IllegalArgumentException("La ROW y posición indicadas no existen en este rack.");
    }
}
