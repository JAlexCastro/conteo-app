package com.example.conteoApp.usuario.domain;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository {
    List<UsuarioEntity> buscarTodos();
    Optional<UsuarioEntity> buscarPorId(Long id);
    Optional<UsuarioEntity> buscarPorUsername(String username);
    boolean existeUsername(String username);
    boolean existeMasterActivo();
    List<UsuarioEntity> buscarActivosForUpdate();
    UsuarioEntity guardar(UsuarioEntity usuario);
}
