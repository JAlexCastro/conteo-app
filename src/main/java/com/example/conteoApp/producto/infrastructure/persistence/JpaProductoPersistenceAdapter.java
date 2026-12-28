package com.example.conteoApp.producto.infrastructure.persistence;

import com.example.conteoApp.producto.domain.Formato;
import com.example.conteoApp.producto.domain.Producto;
import com.example.conteoApp.producto.domain.ProductoRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class JpaProductoPersistenceAdapter implements ProductoRepository {
    private final ProductoJpaRepository repository;

    public JpaProductoPersistenceAdapter(ProductoJpaRepository repository) { this.repository = repository; }

    @Override @Transactional(readOnly = true)
    public List<Producto> buscarActivos(String consulta) {
        return repository.buscarActivos(consulta).stream().map(this::toDomain).toList();
    }

    @Override @Transactional(readOnly = true)
    public Optional<Producto> buscarPorId(Long id) {
        return repository.findById(id).filter(ProductoEntity::isActivo).map(this::toDomain);
    }

    @Override @Transactional(readOnly = true)
    public boolean existeConCodigo(String codigo) {
        return repository.existsByCodigoIgnoreCase(codigo);
    }

    @Override
    public Producto crear(String codigo, String nombre, Formato formato) {
        return toDomain(repository.saveAndFlush(new ProductoEntity(codigo, nombre, formato)));
    }

    @Override @Transactional(readOnly = true)
    public boolean existeOtroConCodigo(String codigo, Long id) {
        return repository.existsByCodigoIgnoreCaseAndIdNot(codigo, id);
    }

    @Override @Transactional(readOnly = true)
    public boolean tieneStock(Long id) { return repository.tieneStock(id); }

    @Override
    public void eliminar(Long id) {
        repository.deleteById(id);
        repository.flush();
    }

    @Override
    public Producto guardar(Producto producto) {
        ProductoEntity entity = repository.findById(producto.id())
                .filter(ProductoEntity::isActivo)
                .orElseThrow(() -> new IllegalArgumentException("Producto no encontrado."));
        entity.setCodigo(producto.codigo());
        entity.setNombre(producto.nombre());
        entity.setFormato(producto.formato());
        return toDomain(repository.save(entity));
    }

    private Producto toDomain(ProductoEntity entity) {
        return new Producto(entity.getId(), entity.getCodigo(), entity.getNombre(), entity.getFormato(),
                entity.getCreadoEn(), entity.isActivo());
    }
}
