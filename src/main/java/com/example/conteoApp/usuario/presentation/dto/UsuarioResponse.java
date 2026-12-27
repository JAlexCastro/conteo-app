package com.example.conteoApp.usuario.presentation.dto;
import com.example.conteoApp.usuario.domain.RolUsuario;
import com.example.conteoApp.usuario.domain.UsuarioEntity;

public record UsuarioResponse(Long id, String username, RolUsuario role, boolean active) {
    public static UsuarioResponse from(UsuarioEntity user) {
        return new UsuarioResponse(user.getId(), user.getUsername(), user.getRole(), user.isActive());
    }
}
