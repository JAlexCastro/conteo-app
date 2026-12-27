package com.example.conteoApp.producto.infrastructure.persistence;

import com.example.conteoApp.producto.domain.Formato;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "producto")
public class ProductoEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 120)
    private String codigo;
    @Column(nullable = false, length = 500)
    private String nombre;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Formato formato;
    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn = Instant.now();
    @Column(nullable = false)
    private boolean activo = true;
    @Version
    private long version;

    protected ProductoEntity() {}
    public ProductoEntity(String codigo, String nombre, Formato formato) {
        this.codigo = codigo; this.nombre = nombre; this.formato = formato;
    }
    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public Formato getFormato() { return formato; }
    public void setFormato(Formato formato) { this.formato = formato; }
    public Instant getCreadoEn() { return creadoEn; }
    public boolean isActivo() { return activo; }
}
