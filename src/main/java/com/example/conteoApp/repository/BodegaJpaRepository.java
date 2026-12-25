package com.example.conteoApp.repository;

import com.example.conteoApp.model.Bodega;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BodegaJpaRepository extends JpaRepository<Bodega, Long> {
    @Query(value = "select count(*) from conteo where bodega_id = :id", nativeQuery = true)
    long contarConteosBodega(@Param("id") Long id);

    @Query(value = "select count(*) from conteo where rack_id = :id", nativeQuery = true)
    long contarConteosRack(@Param("id") Long id);

    @Query(value = "select count(*) from conteo where bodega_id = :bodega and rack_id is null and coalesce(fila, '') = :fila and coalesce(posicion, '') = :posicion", nativeQuery = true)
    long contarConteosUbicacionDirecta(@Param("bodega") Long bodega, @Param("fila") String fila, @Param("posicion") String posicion);

    @Query(value = "select count(*) from conteo where bodega_id = :bodega and rack_id = :rack and coalesce(fila, '') = :fila and coalesce(posicion, '') = :posicion", nativeQuery = true)
    long contarConteosUbicacionRack(@Param("bodega") Long bodega, @Param("rack") Long rack, @Param("fila") String fila, @Param("posicion") String posicion);
}
