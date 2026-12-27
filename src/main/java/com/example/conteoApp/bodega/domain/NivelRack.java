
package com.example.conteoApp.bodega.domain;

public class NivelRack {

    private String numero;
    private String cantidadPosiciones;

    public NivelRack() {
    }

    public NivelRack(String numero, String cantidadPosiciones) {
        this.numero = numero;
        this.cantidadPosiciones = cantidadPosiciones;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public String getCantidadPosiciones() {
        return cantidadPosiciones;
    }

    public void setCantidadPosiciones(String cantidadPosiciones) {
        this.cantidadPosiciones = cantidadPosiciones;
    }
}
