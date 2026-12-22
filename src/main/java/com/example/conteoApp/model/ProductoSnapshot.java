package com.example.conteoApp.model;

import java.math.BigDecimal;

public class ProductoSnapshot {

    private Long stockItemId;
    private String codigo;
    private String nombre;
    private Formato formato;
    private BigDecimal cantidadInicial;

    private String bodega;
    private String lote;
    private String ubicacion;

    public ProductoSnapshot(
            Long stockItemId,
            String codigo,
            String nombre,
            Formato formato,
            BigDecimal cantidadInicial,
            String bodega,
            String lote,
            String ubicacion) {

        this.stockItemId = stockItemId;
        this.codigo = codigo;
        this.nombre = nombre;
        this.formato = formato;
        this.cantidadInicial = cantidadInicial;
        this.bodega = bodega;
        this.lote = lote;
        this.ubicacion = ubicacion;
    }

    public Long getStockItemId() {
        return stockItemId;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public Formato getFormato() {
        return formato;
    }

    public BigDecimal getCantidadInicial() {
        return cantidadInicial;
    }

    public String getBodega() {
        return bodega;
    }

    public String getLote() {
        return lote;
    }

    public String getUbicacion() {
        return ubicacion;
    }
}