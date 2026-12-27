package com.example.conteoApp.bodega.presentation.dto;

import com.example.conteoApp.bodega.domain.Bodega;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class BodegaForm {
    private Long id;
    @NotBlank @Size(max = 200) private String nombre;
    @Size(max = 1000) private String descripcion;
    private boolean utilizaRacks = true;

    public static BodegaForm from(Bodega source) {
        BodegaForm form = new BodegaForm();
        form.id = source.getId(); form.nombre = source.getNombre();
        form.descripcion = source.getDescripcion(); form.utilizaRacks = source.isUtilizaRacks();
        return form;
    }
    public Bodega toDomain() { return new Bodega(id, nombre, descripcion, utilizaRacks); }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public boolean isUtilizaRacks() { return utilizaRacks; }
    public void setUtilizaRacks(boolean utilizaRacks) { this.utilizaRacks = utilizaRacks; }
}
