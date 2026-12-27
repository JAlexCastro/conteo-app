
package com.example.conteoApp.bodega.domain;

import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.*;

@Entity
@Table(name = "bodega")
public class Bodega {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 200)
    private String nombre;
    @Column(length = 1000)
    private String descripcion;
    @Column(name = "utiliza_racks", nullable = false)
    private boolean utilizaRacks;
    @Version
    private long version;

    @OneToMany(mappedBy = "bodega", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<Rack> racks = new ArrayList<>();
    @OneToMany(mappedBy = "bodega", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<Ubicacion> ubicaciones = new ArrayList<>();

    public Bodega() {
    }

    public Bodega(Long id, String nombre,
                  String descripcion, boolean utilizaRacks) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.utilizaRacks = utilizaRacks;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public boolean isUtilizaRacks() {
        return utilizaRacks;
    }

    public void setUtilizaRacks(boolean utilizaRacks) {
        this.utilizaRacks = utilizaRacks;
    }

    public List<Rack> getRacks() {
        return racks;
    }

    public void setRacks(List<Rack> racks) {
        this.racks = racks;
    }

    public List<Ubicacion> getUbicaciones() {
        return ubicaciones;
    }

    public void setUbicaciones(List<Ubicacion> ubicaciones) {
        this.ubicaciones = ubicaciones;
    }
}
