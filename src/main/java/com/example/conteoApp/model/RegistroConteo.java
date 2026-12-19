
package com.example.conteoApp.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class RegistroConteo {

    private Long id;

    private Long bodegaId;
    private Long rackId;

    private String nivel;
    private String fila;
    private String posicion;

    private String responsableRegistro;
    private String integranteUno;
    private String integranteDos;

    private LocalDateTime fechaRegistro;

    private List<DetalleConteo> detalles = new ArrayList<>();

    public RegistroConteo() {
        this.fechaRegistro = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getBodegaId() {
        return bodegaId;
    }

    public void setBodegaId(Long bodegaId) {
        this.bodegaId = bodegaId;
    }

    public Long getRackId() {
        return rackId;
    }

    public void setRackId(Long rackId) {
        this.rackId = rackId;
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

    public String getResponsableRegistro() {
        return responsableRegistro;
    }

    public void setResponsableRegistro(String responsableRegistro) {
        this.responsableRegistro = responsableRegistro;
    }

    public String getIntegranteUno() {
        return integranteUno;
    }

    public void setIntegranteUno(String integranteUno) {
        this.integranteUno = integranteUno;
    }

    public String getIntegranteDos() {
        return integranteDos;
    }

    public void setIntegranteDos(String integranteDos) {
        this.integranteDos = integranteDos;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    public List<DetalleConteo> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<DetalleConteo> detalles) {
        this.detalles = detalles;
    }
}
