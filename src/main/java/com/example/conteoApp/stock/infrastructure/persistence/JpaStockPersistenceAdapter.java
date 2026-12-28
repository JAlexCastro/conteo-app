package com.example.conteoApp.stock.infrastructure.persistence;
import com.example.conteoApp.producto.infrastructure.persistence.ProductoEntity;
import com.example.conteoApp.producto.infrastructure.persistence.ProductoJpaRepository;

import com.example.conteoApp.stock.domain.StockItem;
import com.example.conteoApp.stock.domain.StockPersistencePort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Repository
@Transactional
public class JpaStockPersistenceAdapter implements StockPersistencePort {
    private final StockRecordJpaRepository stockRepository;
    private final ProductoJpaRepository productoRepository;

    public JpaStockPersistenceAdapter(StockRecordJpaRepository stockRepository, ProductoJpaRepository productoRepository) {
        this.stockRepository = stockRepository;
        this.productoRepository = productoRepository;
    }

    @Override @Transactional(readOnly = true)
    public List<StockItem> listar() { return stockRepository.listarConProducto().stream().map(this::toDomain).toList(); }

    @Override @Transactional(readOnly = true)
    public List<StockItem> buscar(String consulta) {
        String normalized = consulta == null ? "" : consulta.trim().toLowerCase(Locale.ROOT);
        return stockRepository.buscar(normalized).stream().map(this::toDomain).toList();
    }

    @Override @Transactional(readOnly = true)
    public StockItem obtener(Long id) { return stockRepository.buscarPorIdConProducto(id).map(this::toDomain).orElse(null); }

    @Override
    public StockItem guardar(StockItem item) {
        StockRecordEntity entity = new StockRecordEntity(producto(item), item.getCantidad(), item.getBodega(), item.getLote(), item.getUbicacion());
        return toDomain(stockRepository.save(entity));
    }

    @Override
    public StockItem actualizar(Long id, StockItem item) {
        StockRecordEntity entity = stockRepository.buscarPorIdConProducto(id)
                .orElseThrow(() -> new IllegalArgumentException("El registro de stock ya no existe."));
        entity.setProducto(producto(item));
        entity.setCantidad(item.getCantidad());
        if (item.getBodega() != null) entity.setBodega(item.getBodega());
        entity.setLote(item.getLote());
        if (item.getUbicacion() != null) entity.setUbicacion(item.getUbicacion());
        return toDomain(stockRepository.save(entity));
    }

    @Override
    public void reemplazarTodos(List<StockItem> items) {
        stockRepository.deleteAllInBatch();
        for (StockItem item : items) {
            stockRepository.save(new StockRecordEntity(producto(item), item.getCantidad(), item.getBodega(), item.getLote(), item.getUbicacion()));
        }
        stockRepository.flush();
    }

    @Override
    public boolean eliminar(Long id) {
        StockRecordEntity linea = stockRepository.buscarPorIdConProducto(id)
                .orElseThrow(() -> new IllegalArgumentException("El registro de stock ya no existe."));
        Long productoId = linea.getProducto().getId();
        stockRepository.delete(linea);
        stockRepository.flush();
        if (stockRepository.existePorProducto(productoId)) return false;
        productoRepository.deleteById(productoId);
        productoRepository.flush();
        return true;
    }

    @Override
    public void eliminarTodos() {
        // Los productos creados a mano que no tienen stock se conservan.
        List<Long> productos = stockRepository.listarProductosConStock();
        stockRepository.deleteAllInBatch();
        productoRepository.deleteAllByIdInBatch(productos);
    }
    @Override @Transactional(readOnly = true) public int totalRegistros() { return Math.toIntExact(stockRepository.count()); }

    /**
     * Usa el producto del catálogo o lo crea si el código es nuevo.
     * Nunca modifica un producto existente: eso se hace desde el módulo Productos.
     */
    private ProductoEntity producto(StockItem item) {
        String codigo = item.getCodigoProducto().trim();
        return productoRepository.findFirstByCodigoIgnoreCaseOrderByIdAsc(codigo)
                .orElseGet(() -> productoRepository.save(
                        new ProductoEntity(codigo, item.getNombreProducto().trim(), item.getFormato())));
    }

    private StockItem toDomain(StockRecordEntity entity) {
        ProductoEntity p = entity.getProducto();
        StockItem item = new StockItem(entity.getId(), p.getCodigo(), p.getNombre(), p.getFormato(), entity.getCantidad(), entity.getBodega(), entity.getLote(), entity.getUbicacion());
        item.setProductoId(p.getId());
        return item;
    }
}
