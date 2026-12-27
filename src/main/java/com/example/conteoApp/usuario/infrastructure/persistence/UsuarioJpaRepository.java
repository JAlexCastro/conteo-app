package com.example.conteoApp.usuario.infrastructure.persistence;

import com.example.conteoApp.usuario.domain.UsuarioRepository;
import com.example.conteoApp.usuario.domain.UsuarioEntity;
import com.example.conteoApp.usuario.domain.RolUsuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;

import java.util.Optional;
import java.util.List;
import java.util.ArrayList;

public interface UsuarioJpaRepository extends JpaRepository<UsuarioEntity, Long>, UsuarioRepository {
    Optional<UsuarioEntity> findByUsernameIgnoreCase(String username);
    boolean existsByUsernameIgnoreCase(String username);
    boolean existsByRoleAndActiveTrue(RolUsuario role);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UsuarioEntity u where u.active = true")
    List<UsuarioEntity> findActiveForUpdate();

    @Override default List<UsuarioEntity> buscarTodos() { return findAll(); }
    @Override default Optional<UsuarioEntity> buscarPorId(Long id) { return findById(id); }
    @Override default Optional<UsuarioEntity> buscarPorUsername(String username) { return findByUsernameIgnoreCase(username); }
    @Override default boolean existeUsername(String username) { return existsByUsernameIgnoreCase(username); }
    @Override default boolean existeMasterActivo() { return existsByRoleAndActiveTrue(RolUsuario.MASTER); }
    @Override default List<UsuarioEntity> buscarActivosForUpdate() { return findActiveForUpdate(); }
    @Override default UsuarioEntity guardar(UsuarioEntity usuario) { return save(usuario); }
}
