
package com.example.conteoApp.bodega.domain;

import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.*;

@Entity
@Table(name = "rack")
public class Rack {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 120)
    private String codigo;
    @Version
    private long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bodega_id", nullable = false)
    private Bodega bodega;

    @Transient
    private List<NivelRack> niveles = new ArrayList<>();
    @OneToMany(mappedBy = "rack", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<Ubicacion> ubicaciones = new ArrayList<>();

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

    public Bodega getBodega() { return bodega; }
    public void setBodega(Bodega bodega) { this.bodega = bodega; }

    @PostLoad
    private void reconstruirNiveles() {
        niveles = ubicaciones == null ? new ArrayList<>() : ubicaciones.stream()
                .map(u -> new NivelRack(u.getFila(), u.getPosicion()))
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    }

    public List<NivelRack> getNiveles() {
        return niveles;
    }

    public void setNiveles(List<NivelRack> niveles) {
        this.niveles = niveles;
    }

    public List<Ubicacion> getUbicaciones() {
        return ubicaciones;
    }

    public void setUbicaciones(List<Ubicacion> ubicaciones) {
        this.ubicaciones = ubicaciones;
    }

    // Cantidad de configuraciones de nivel registradas.
    public int getTotalPosiciones() {
        if (niveles == null) {
            return 0;
        }

        return (int) niveles.stream()
                .filter(n -> n != null
                        && n.getCantidadPosiciones() != null
                        && !n.getCantidadPosiciones().isBlank())
                .count();
    }
}
