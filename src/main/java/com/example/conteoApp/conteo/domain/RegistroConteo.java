
package com.example.conteoApp.conteo.domain;
import com.example.conteoApp.inventario.domain.Inventario;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.*;

@Entity
@Table(name = "conteo")
public class RegistroConteo {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "inventario_id", nullable = false)
    private Inventario inventario;

    @Column(name = "bodega_id", nullable = false)
    private Long bodegaId;
    @Column(name = "user_id")
    private Long userId;
    @Column(name = "rack_id")
    private Long rackId;

    @Column(length = 120)
    private String nivel;
    @Column(length = 120)
    private String fila;
    @Column(length = 120)
    private String posicion;

    @Column(name = "equipo", length = 200)
    private String responsableRegistro;
    @Column(name = "integrante_uno", length = 500)
    private String integranteUno;
    @Column(name = "integrante_dos", length = 500)
    private String integranteDos;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro;

    @OneToMany(mappedBy = "conteo", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<DetalleConteo> detalles = new ArrayList<>();

    /** Identificador del envío del formulario; evita guardar dos veces el mismo conteo. */
    @Column(name = "envio_id", length = 36, updatable = false)
    private String envioId;
    @Version
    private long version;

    public RegistroConteo() {
        this.fechaRegistro = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }
    public long getVersion() { return version; }
    public String getEnvioId() { return envioId; }
    public void setEnvioId(String envioId) { this.envioId = envioId; }
    public Inventario getInventario() { return inventario; }
    public void setInventario(Inventario inventario) { this.inventario = inventario; }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getBodegaId() {
        return bodegaId;
    }

    public void setBodegaId(Long bodegaId) {
        this.bodegaId = bodegaId;
    }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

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
