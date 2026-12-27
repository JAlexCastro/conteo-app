package com.example.conteoApp.bodega.presentation.dto;

import com.example.conteoApp.bodega.domain.Rack;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import java.util.ArrayList;
import java.util.List;

public class RackForm {
    private Long id;
    @NotBlank private String codigo;
    @Valid private List<NivelRackForm> niveles = new ArrayList<>();
    public static RackForm from(Rack rack) {
        RackForm form = new RackForm(); form.id = rack.getId(); form.codigo = rack.getCodigo();
        form.niveles = rack.getNiveles() == null ? new ArrayList<>() : rack.getNiveles().stream().map(nivel -> {
            NivelRackForm item = new NivelRackForm(); item.setNumero(nivel.getNumero()); item.setCantidadPosiciones(nivel.getCantidadPosiciones()); return item;
        }).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        return form;
    }
    public Rack toDomain() {
        Rack rack = new Rack(); rack.setId(id); rack.setCodigo(codigo);
        rack.setNiveles(niveles == null ? new ArrayList<>() : niveles.stream().map(NivelRackForm::toDomain).collect(java.util.stream.Collectors.toCollection(ArrayList::new)));
        return rack;
    }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public List<NivelRackForm> getNiveles() { return niveles; }
    public void setNiveles(List<NivelRackForm> niveles) { this.niveles = niveles; }
}
