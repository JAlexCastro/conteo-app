package com.example.conteoApp.bodega.application;

import com.example.conteoApp.bodega.domain.Bodega;
import com.example.conteoApp.conteo.domain.RegistroConteo;

public interface UbicacionValidationStrategy {
    boolean soporta(Bodega bodega);
    void validar(Bodega bodega, RegistroConteo registro);
}
