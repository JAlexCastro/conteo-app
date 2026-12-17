
package com.example.conteoApp.model;

import java.math.BigDecimal;

/**
 * Representa una copia de los datos principales de un producto
 * al momento de iniciar un inventario.
 *
 * Permite conservar el stock inicial aunque posteriormente
 * se modifique el producto original.
 */
public class ProductoSnapshot {

    private String codigo;
    private String nombre;
    private Formato formato;
    private BigDecimal cantidadInicial;

    /**
     * Constructor para crear una copia del producto.
     */
    public ProductoSnapshot(String codigo, String nombre,
                            Formato formato, BigDecimal cantidadInicial) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.formato = formato;
        this.cantidadInicial = cantidadInicial;
    }

    /**
     * Obtiene el código del producto.
     */
    public String getCodigo() {
        return codigo;
    }

    /**
     * Obtiene el nombre del producto.
     */
    public String getNombre() {
        return nombre;
    }

    /**
     * Obtiene el formato del producto.
     */
    public Formato getFormato() {
        return formato;
    }

    /**
     * Obtiene la cantidad inicial registrada al comenzar el inventario.
     */
    public BigDecimal getCantidadInicial() {
        return cantidadInicial;
    }
}
