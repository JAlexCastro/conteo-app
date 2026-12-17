package com.example.conteoApp.model;


public class NivelRack {

    private Integer numero;
    private Integer cantidadPosiciones;

    public NivelRack() {
    }

    public NivelRack(Integer numero, Integer cantidadPosiciones) {
        this.numero = numero;
        this.cantidadPosiciones = cantidadPosiciones;
    }

    public Integer getNumero() {
        return numero;
    }

    public void setNumero(Integer numero) {
        this.numero = numero;
    }

    public Integer getCantidadPosiciones() {
        return cantidadPosiciones;
    }

    public void setCantidadPosiciones(Integer cantidadPosiciones) {
        this.cantidadPosiciones = cantidadPosiciones;
    }
}
