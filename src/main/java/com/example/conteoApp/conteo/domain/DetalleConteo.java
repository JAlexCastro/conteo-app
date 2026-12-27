package com.example.conteoApp.conteo.domain;
import com.example.conteoApp.producto.domain.Formato;

import java.math.BigDecimal;
import java.time.LocalDate;
import jakarta.persistence.*;

@Entity
@Table(name = "detalle_conteo")
public class DetalleConteo {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conteo_id", nullable = false)
    private RegistroConteo conteo;
    @Column(name = "snapshot_id", nullable = false)
    private Long snapshotId;

    // Identificador de la fila original del Stock Actual
    @Transient
    private Long stockItemId;

    @Transient
    private String codigoProducto;
    @Transient
    private String nombreProducto;
    @Transient
    private Formato formato;

    @Column(length = 200)
    private String lote;
    @Column(name = "cantidad_fisica", nullable = false, precision = 19, scale = 3)
    private BigDecimal cantidadFisica;

    @Column(name = "fecha_vencimiento")
    private LocalDate fechaVencimiento;
    @Column(length = 2000)
    private String observaciones;

    public DetalleConteo() {
    }

    public DetalleConteo(
            String codigoProducto,
            String nombreProducto,
            Formato formato,
            String lote,
            BigDecimal cantidadFisica,
            LocalDate fechaVencimiento,
            String observaciones) {

        this.codigoProducto = codigoProducto;
        this.nombreProducto = nombreProducto;
        this.formato = formato;
        this.lote = lote;
        this.cantidadFisica = cantidadFisica;
        this.fechaVencimiento = fechaVencimiento;
        this.observaciones = observaciones;
    }

    public Long getStockItemId() {
        return stockItemId;
    }
    public Long getId() { return id; }
    public Long getSnapshotId() { return snapshotId; }
    public void setSnapshotId(Long snapshotId) { this.snapshotId = snapshotId; }
    public RegistroConteo getConteo() { return conteo; }
    public void setConteo(RegistroConteo conteo) { this.conteo = conteo; }

    public void setStockItemId(Long stockItemId) {
        this.stockItemId = stockItemId;
    }

    public String getCodigoProducto() {
        return codigoProducto;
    }

    public void setCodigoProducto(String codigoProducto) {
        this.codigoProducto = codigoProducto;
    }

    public String getNombreProducto() {
        return nombreProducto;
    }

    public void setNombreProducto(String nombreProducto) {
        this.nombreProducto = nombreProducto;
    }

    public Formato getFormato() {
        return formato;
    }

    public void setFormato(Formato formato) {
        this.formato = formato;
    }

    public String getLote() {
        return lote;
    }

    public void setLote(String lote) {
        this.lote = lote;
    }

    public BigDecimal getCantidadFisica() {
        return cantidadFisica;
    }

    public void setCantidadFisica(BigDecimal cantidadFisica) {
        this.cantidadFisica = cantidadFisica;
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }
}
