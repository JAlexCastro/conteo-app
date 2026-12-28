package com.example.conteoApp.stock.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface StockRecordJpaRepository extends JpaRepository<StockRecordEntity, Long> {
    @Query("""
            select s from StockRecordEntity s join fetch s.producto p
            where :consulta = '' or lower(p.codigo) like lower(concat('%', :consulta, '%'))
               or lower(p.nombre) like lower(concat('%', :consulta, '%'))
            order by s.id
            """)
    List<StockRecordEntity> buscar(@Param("consulta") String consulta);

    @Query("select count(s) > 0 from StockRecordEntity s where s.producto.id = :productoId")
    boolean existePorProducto(@Param("productoId") Long productoId);

    @Query("select distinct s.producto.id from StockRecordEntity s")
    List<Long> listarProductosConStock();

    @Query("select s from StockRecordEntity s join fetch s.producto order by s.id")
    List<StockRecordEntity> listarConProducto();

    @Query("select s from StockRecordEntity s join fetch s.producto where s.id = :id")
    java.util.Optional<StockRecordEntity> buscarPorIdConProducto(@Param("id") Long id);
}
