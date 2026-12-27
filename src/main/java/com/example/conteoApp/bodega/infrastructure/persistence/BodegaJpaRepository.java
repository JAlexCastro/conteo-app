package com.example.conteoApp.bodega.infrastructure.persistence;

import com.example.conteoApp.bodega.domain.Bodega;
import com.example.conteoApp.bodega.domain.BodegaRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface BodegaJpaRepository extends JpaRepository<Bodega, Long>, BodegaRepository {
    @Override default List<Bodega> buscarTodos() { return findAll(); }
    @Override default Optional<Bodega> buscarPorId(Long id) { return findById(id); }
    @Override default Bodega guardar(Bodega bodega) { return save(bodega); }
    @Override default List<Bodega> guardarTodos(List<Bodega> bodegas) { return saveAll(bodegas); }
    @Override default void eliminar(Bodega bodega) { delete(bodega); }
    @Override default void eliminarTodos() { deleteAll(); }

    @Query(value = "select count(*) from conteo where bodega_id = :id", nativeQuery = true)
    long contarConteosBodega(@Param("id") Long id);

    @Query(value = "select count(*) from conteo where rack_id = :id", nativeQuery = true)
    long contarConteosRack(@Param("id") Long id);

    @Query(value = "select count(*) from conteo where bodega_id = :bodega and rack_id is null and coalesce(fila, '') = :fila and coalesce(posicion, '') = :posicion", nativeQuery = true)
    long contarConteosUbicacionDirecta(@Param("bodega") Long bodega, @Param("fila") String fila, @Param("posicion") String posicion);

    @Query(value = "select count(*) from conteo where bodega_id = :bodega and rack_id = :rack and coalesce(fila, '') = :fila and coalesce(posicion, '') = :posicion", nativeQuery = true)
    long contarConteosUbicacionRack(@Param("bodega") Long bodega, @Param("rack") Long rack, @Param("fila") String fila, @Param("posicion") String posicion);
}
