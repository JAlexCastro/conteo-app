package com.example.conteoApp.inventario.domain;
import com.example.conteoApp.producto.domain.Formato;

import java.math.BigDecimal;
import jakarta.persistence.*;

@Entity
@Table(name = "inventario_snapshot")
public class ProductoSnapshot {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "inventario_id", nullable = false)
    private Inventario inventario;
    @Column(name = "producto_id")
    private Long productoId;
    @Column(name = "stock_item_origen_id", nullable = false)
    private Long stockItemId;
    @Column(nullable = false, length = 120)
    private String codigo;
    @Column(nullable = false, length = 500)
    private String nombre;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Formato formato;
    @Column(name = "cantidad_inicial", nullable = false, precision = 19, scale = 3)
    private BigDecimal cantidadInicial;

    @Column(name = "bodega_texto", length = 200)
    private String bodega;
    @Column(length = 200)
    private String lote;
    @Column(name = "ubicacion_texto", length = 300)
    private String ubicacion;

    protected ProductoSnapshot() {}

    public ProductoSnapshot(
            Long stockItemId,
            String codigo,
            String nombre,
            Formato formato,
            BigDecimal cantidadInicial,
            String bodega,
            String lote,
            String ubicacion) {

        this.stockItemId = stockItemId;
        this.codigo = codigo;
        this.nombre = nombre;
        this.formato = formato;
        this.cantidadInicial = cantidadInicial;
        this.bodega = bodega;
        this.lote = lote;
        this.ubicacion = ubicacion;
    }

    /** Las líneas con el mismo código y lote son el mismo producto. */
    public String claveProducto() {
        return normalizar(codigo) + "|" + normalizar(lote);
    }

    private static String normalizar(String valor) {
        return valor == null ? "" : valor.trim().toUpperCase(java.util.Locale.ROOT);
    }

    public Long getStockItemId() {
        return stockItemId;
    }
    public Long getId() { return id; }
    public Long getProductoId() { return productoId; }
    public void setProductoId(Long productoId) { this.productoId = productoId; }
    public Inventario getInventario() { return inventario; }
    public void setInventario(Inventario inventario) { this.inventario = inventario; }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public Formato getFormato() {
        return formato;
    }

    public BigDecimal getCantidadInicial() {
        return cantidadInicial;
    }

    public String getBodega() {
        return bodega;
    }

    public String getLote() {
        return lote;
    }

    public String getUbicacion() {
        return ubicacion;
    }
}
