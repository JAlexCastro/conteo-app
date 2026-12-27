package com.example.conteoApp.reporte.domain;

import com.example.conteoApp.shared.util.FormatoNumeroChile;

import java.math.BigDecimal;

/** Cantidad de un producto contada por un usuario en una ubicación. */
public record ConteoProducto(BigDecimal cantidad, String usuario, String bodega, String ubicacion) {
    public String cantidadChile() { return FormatoNumeroChile.formatear(cantidad); }
}
