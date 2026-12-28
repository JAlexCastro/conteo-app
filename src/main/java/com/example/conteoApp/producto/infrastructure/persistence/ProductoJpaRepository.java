package com.example.conteoApp.producto.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductoJpaRepository extends JpaRepository<ProductoEntity, Long> {
    Optional<ProductoEntity> findFirstByCodigoIgnoreCaseOrderByIdAsc(String codigo);
    boolean existsByCodigoIgnoreCase(String codigo);
    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);

    @Query("select count(s) > 0 from StockRecordEntity s where s.producto.id = :id")
    boolean tieneStock(@Param("id") Long id);

    @Query("select p from ProductoEntity p where p.activo = true and " +
            "(:consulta = '' or lower(p.codigo) like lower(concat('%', :consulta, '%')) " +
            "or lower(p.nombre) like lower(concat('%', :consulta, '%'))) order by p.nombre, p.codigo")
    List<ProductoEntity> buscarActivos(@Param("consulta") String consulta);
}
