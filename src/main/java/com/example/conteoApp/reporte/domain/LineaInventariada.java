package com.example.conteoApp.reporte.domain;

import com.example.conteoApp.producto.domain.Formato;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Un producto y lote contado en una ubicación. Rack, row y posición son null en bodegas sin racks. */
public record LineaInventariada(String bodega, String rack, String row, String posicion,
                                String codigo, String producto, String lote,
                                BigDecimal cantidad, Formato formato, LocalDate vencimiento,
                                String observaciones, String usuario, LocalDateTime fecha) { }
