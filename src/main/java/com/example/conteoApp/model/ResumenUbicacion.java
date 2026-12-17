
package com.example.conteoApp.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ResumenUbicacion {

    private Long rackId;
    private String rackCodigo;
    private Integer nivel;
    private Integer posicion;

    private List<ResumenProducto> productos = new ArrayList<>();

    public ResumenUbicacion() {
    }

    public ResumenUbicacion(
            Long rackId,
            String rackCodigo,
            Integer nivel,
            Integer posicion) {

        this.rackId = rackId;
        this.rackCodigo = rackCodigo;
        this.nivel = nivel;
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

    public Integer getNivel() {
        return nivel;
    }

    public void setNivel(Integer nivel) {
        this.nivel = nivel;
    }

    public Integer getPosicion() {
        return posicion;
    }

    public void setPosicion(Integer posicion) {
        this.posicion = posicion;
    }

    public List<ResumenProducto> getProductos() {
        return productos;
    }

    public void setProductos(List<ResumenProducto> productos) {
        this.productos = productos != null
                ? productos : new ArrayList<>();
    }

    // Cuenta los códigos de productos diferentes en esta ubicación.
    public int getTotalProductos() {
        return (int) productos.stream()
                .filter(Objects::nonNull)
                .map(ResumenProducto::getCodigo)
                .filter(Objects::nonNull)
                .distinct()
                .count();
    }

    // Cuenta los registros de producto y lote.
    public int getTotalRegistros() {
        return productos.size();
    }

    // Suma las cantidades físicas de todos los productos.
    public BigDecimal getCantidadTotal() {
        return productos.stream()
                .filter(Objects::nonNull)
                .map(ResumenProducto::getCantidadFisica)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // Agrega un producto o acumula su cantidad si ya existe
    // el mismo código y lote en esta ubicación.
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
