
package com.example.conteoApp.reporte.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ResumenBodega {

    private Long bodegaId;
    private String nombre;

    private List<ResumenUbicacion> ubicaciones = new ArrayList<>();

    public ResumenBodega() {
    }

    public ResumenBodega(Long bodegaId, String nombre) {
        this.bodegaId = bodegaId;
        this.nombre = nombre;
    }

    public Long getBodegaId() {
        return bodegaId;
    }

    public void setBodegaId(Long bodegaId) {
        this.bodegaId = bodegaId;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public List<ResumenUbicacion> getUbicaciones() {
        return ubicaciones;
    }

    public void setUbicaciones(List<ResumenUbicacion> ubicaciones) {
        this.ubicaciones = ubicaciones != null
                ? ubicaciones : new ArrayList<>();
    }

    // Cuenta las ubicaciones registradas en la bodega.
    public int getTotalUbicaciones() {
        return ubicaciones.size();
    }

    // Cuenta los códigos de productos diferentes en toda la bodega.
    public int getTotalProductos() {
        return (int) ubicaciones.stream()
                .filter(Objects::nonNull)
                .flatMap(u -> u.getProductos().stream())
                .filter(Objects::nonNull)
                .map(ResumenProducto::getCodigo)
                .filter(Objects::nonNull)
                .distinct()
                .count();
    }

    // Cuenta todos los registros producto/lote de la bodega.
    public int getTotalRegistros() {
        return ubicaciones.stream()
                .filter(Objects::nonNull)
                .mapToInt(ResumenUbicacion::getTotalRegistros)
                .sum();
    }

    // Calcula la cantidad física total de la bodega.
    public BigDecimal getCantidadTotal() {
        return ubicaciones.stream()
                .filter(Objects::nonNull)
                .map(ResumenUbicacion::getCantidadTotal)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
