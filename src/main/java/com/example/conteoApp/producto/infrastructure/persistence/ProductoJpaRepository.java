package com.example.conteoApp.producto.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface ProductoJpaRepository extends JpaRepository<ProductoEntity, Long> {
    Optional<ProductoEntity> findByCodigo(String codigo);
    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);

    @Query("select p from ProductoEntity p where p.activo = true and " +
            "(:consulta = '' or lower(p.codigo) like lower(concat('%', :consulta, '%')) " +
            "or lower(p.nombre) like lower(concat('%', :consulta, '%'))) order by p.nombre, p.codigo")
    List<ProductoEntity> buscarActivos(@Param("consulta") String consulta);

    @Modifying
    @Transactional
    @Query("delete from ProductoEntity p where not exists (select s.id from StockRecordEntity s where s.producto = p)")
    int eliminarProductosSinStock();
}
