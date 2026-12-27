package com.example.conteoApp.bodega.presentation.dto;

import com.example.conteoApp.bodega.domain.NivelRack;

public class NivelRackForm {
    private String numero;
    private String cantidadPosiciones;
    public NivelRack toDomain() { return new NivelRack(numero, cantidadPosiciones); }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public String getCantidadPosiciones() { return cantidadPosiciones; }
    public void setCantidadPosiciones(String cantidadPosiciones) { this.cantidadPosiciones = cantidadPosiciones; }
}
