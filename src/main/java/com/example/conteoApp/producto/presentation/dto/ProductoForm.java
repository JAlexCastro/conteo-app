package com.example.conteoApp.producto.presentation.dto;

import com.example.conteoApp.producto.domain.Formato;
import com.example.conteoApp.producto.domain.Producto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ProductoForm {
    private Long id;
    @NotBlank @Size(max = 120)
    private String codigo;
    @NotBlank @Size(max = 500)
    private String nombre;
    @NotNull
    private Formato formato;

    public static ProductoForm from(Producto producto) {
        ProductoForm form = new ProductoForm();
        form.setId(producto.id());
        form.setCodigo(producto.codigo()); form.setNombre(producto.nombre()); form.setFormato(producto.formato());
        return form;
    }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public Formato getFormato() { return formato; }
    public void setFormato(Formato formato) { this.formato = formato; }
}
