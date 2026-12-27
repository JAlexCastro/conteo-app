package com.example.conteoApp.stock.infrastructure.persistence;
import com.example.conteoApp.producto.infrastructure.persistence.ProductoEntity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "stock_item", indexes = {
        @Index(name = "ix_stock_producto", columnList = "producto_id"),
        @Index(name = "ix_stock_bodega", columnList = "bodega_id"),
        @Index(name = "ix_stock_lote", columnList = "lote")
})
public class StockRecordEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private ProductoEntity producto;
    @Column(nullable = false, precision = 19, scale = 3)
    private BigDecimal cantidad;
    @Column(name = "bodega_texto", length = 200)
    private String bodega;
    @Column(length = 200)
    private String lote;
    @Column(name = "ubicacion_texto", length = 300)
    private String ubicacion;
    @Column(name = "registrado_en", nullable = false, updatable = false)
    private Instant registradoEn = Instant.now();
    @Version
    private long version;

    protected StockRecordEntity() {}
    public StockRecordEntity(ProductoEntity producto, BigDecimal cantidad, String bodega, String lote, String ubicacion) {
        this.producto = producto; this.cantidad = cantidad; this.bodega = bodega; this.lote = lote; this.ubicacion = ubicacion;
    }
    public Long getId() { return id; }
    public ProductoEntity getProducto() { return producto; }
    public void setProducto(ProductoEntity producto) { this.producto = producto; }
    public BigDecimal getCantidad() { return cantidad; }
    public void setCantidad(BigDecimal cantidad) { this.cantidad = cantidad; }
    public String getBodega() { return bodega; }
    public void setBodega(String bodega) { this.bodega = bodega; }
    public String getLote() { return lote; }
    public void setLote(String lote) { this.lote = lote; }
    public String getUbicacion() { return ubicacion; }
    public void setUbicacion(String ubicacion) { this.ubicacion = ubicacion; }
}
