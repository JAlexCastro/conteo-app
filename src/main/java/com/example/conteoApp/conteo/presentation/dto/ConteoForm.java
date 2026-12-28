package com.example.conteoApp.conteo.presentation.dto;

import com.example.conteoApp.conteo.domain.RegistroConteo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.ArrayList;
import java.util.List;

public class ConteoForm {
    @NotNull private Long bodegaId;
    private Long rackId;
    private String nivel;
    private String fila;
    private String posicion;
    private String envioId;
    private Long version;
    @Valid @NotEmpty private List<DetalleConteoForm> detalles = new ArrayList<>();

    public RegistroConteo toDomain() {
        RegistroConteo registro = new RegistroConteo();
        registro.setBodegaId(bodegaId); registro.setRackId(rackId); registro.setNivel(nivel);
        registro.setFila(fila); registro.setPosicion(posicion);
        registro.setDetalles(detalles == null ? new ArrayList<>() : detalles.stream().map(DetalleConteoForm::toDomain).toList());
        registro.setEnvioId(envioId);
        return registro;
    }

    /** Formulario con los datos ya contados, para corregirlos. */
    public static ConteoForm from(RegistroConteo registro) {
        ConteoForm form = new ConteoForm();
        form.bodegaId = registro.getBodegaId();
        form.version = registro.getVersion();
        form.detalles = new ArrayList<>(registro.getDetalles().stream().map(DetalleConteoForm::from).toList());
        return form;
    }

    public String getEnvioId() { return envioId; }
    public void setEnvioId(String envioId) { this.envioId = envioId; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
    public Long getBodegaId() { return bodegaId; }
    public void setBodegaId(Long bodegaId) { this.bodegaId = bodegaId; }
    public Long getRackId() { return rackId; }
    public void setRackId(Long rackId) { this.rackId = rackId; }
    public String getNivel() { return nivel; }
    public void setNivel(String nivel) { this.nivel = nivel; }
    public String getFila() { return fila; }
    public void setFila(String fila) { this.fila = fila; }
    public String getPosicion() { return posicion; }
    public void setPosicion(String posicion) { this.posicion = posicion; }
    public List<DetalleConteoForm> getDetalles() { return detalles; }
    public void setDetalles(List<DetalleConteoForm> detalles) { this.detalles = detalles; }
}
