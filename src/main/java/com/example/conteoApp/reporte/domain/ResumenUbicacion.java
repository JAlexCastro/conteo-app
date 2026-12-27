
package com.example.conteoApp.reporte.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ResumenUbicacion {

    private Long rackId;
    private String rackCodigo;
    private String nivel;
    private String fila;
    private String posicion;

    private List<ResumenProducto> productos = new ArrayList<>();

    public ResumenUbicacion() {
    }

    public ResumenUbicacion(
            Long rackId,
            String rackCodigo,
            String nivel,
            String fila,
            String posicion) {

        this.rackId = rackId;
        this.rackCodigo = rackCodigo;
        this.nivel = nivel;
        this.fila = fila;
        this.posicion = posicion;
    }

    public Long getRackId() {
        return rackId;
    }

    public void setRackId(Long rackId) {
        this.rackId = rackId;
    }

    public String getRackCodigo() {
        return rackCodigo;
    }

    public void setRackCodigo(String rackCodigo) {
        this.rackCodigo = rackCodigo;
    }

    public String getNivel() {
        return nivel;
    }

    public void setNivel(String nivel) {
        this.nivel = nivel;
    }

    public String getFila() {
        return fila;
    }

    public void setFila(String fila) {
        this.fila = fila;
    }

    public String getPosicion() {
        return posicion;
    }

    public void setPosicion(String posicion) {
        this.posicion = posicion;
    }

    public List<ResumenProducto> getProductos() {
        return productos;
    }

    public void setProductos(List<ResumenProducto> productos) {
        this.productos = productos != null
                ? productos : new ArrayList<>();
    }

    public int getTotalProductos() {
        return (int) productos.stream()
                .filter(Objects::nonNull)
                .map(ResumenProducto::getCodigo)
                .filter(Objects::nonNull)
                .distinct()
                .count();
    }

    public int getTotalRegistros() {
        return productos.size();
    }

    public BigDecimal getCantidadTotal() {
        return productos.stream()
                .filter(Objects::nonNull)
                .map(ResumenProducto::getCantidadFisica)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void agregarProducto(ResumenProducto nuevo) {

        if (nuevo == null) {
            return;
        }

        ResumenProducto existente = productos.stream()
                .filter(Objects::nonNull)
                .filter(p -> Objects.equals(
                        p.getCodigo(), nuevo.getCodigo()))
                .filter(p -> Objects.equals(
                        p.getLote(), nuevo.getLote()))
                .findFirst()
                .orElse(null);

        if (existente != null) {
            existente.sumarCantidad(nuevo.getCantidadFisica());
        } else {
            productos.add(nuevo);
        }
    }
}
