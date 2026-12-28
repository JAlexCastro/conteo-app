package com.example.conteoApp.bodega.application;

import com.example.conteoApp.bodega.domain.Bodega;
import com.example.conteoApp.conteo.domain.RegistroConteo;
import org.springframework.stereotype.Component;


@Component
public class BodegaSinRacksValidationStrategy implements UbicacionValidationStrategy {
    @Override public boolean soporta(Bodega bodega) { return !bodega.isUtilizaRacks(); }

    /** El producto se guarda a piso: el conteo pertenece a la bodega, no a una ubicación. */
    @Override
    public void validar(Bodega bodega, RegistroConteo registro) {
        registro.setRackId(null);
        registro.setNivel(null);
        registro.setFila(null);
        registro.setPosicion(null);
    }

    static void requerido(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) throw new IllegalArgumentException(mensaje);
    }
}
