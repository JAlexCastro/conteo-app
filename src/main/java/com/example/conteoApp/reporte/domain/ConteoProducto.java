package com.example.conteoApp.reporte.domain;

import com.example.conteoApp.shared.util.FormatoNumeroChile;

import java.math.BigDecimal;

/** Cantidad de un producto contada por un usuario en una ubicación. */
public record ConteoProducto(BigDecimal cantidad, String lote, String usuario, String bodega, String ubicacion) {
    public String loteVisible() { return lote == null || lote.isBlank() ? "Sin lote" : "Lote " + lote; }
    public String cantidadChile() { return FormatoNumeroChile.formatear(cantidad); }
}
