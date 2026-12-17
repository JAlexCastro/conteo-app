package com.example.conteoApp.model;

import java.util.ArrayList;
import java.util.List;

public class Rack {

    private Long id;
    private String codigo;

    private List<NivelRack> niveles = new ArrayList<>();

    public Rack() {
    }

    public Rack(Long id, String codigo) {
        this.id = id;
        this.codigo = codigo;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public List<NivelRack> getNiveles() {
        return niveles;
    }

    public void setNiveles(List<NivelRack> niveles) {
        this.niveles = niveles;
    }
}
