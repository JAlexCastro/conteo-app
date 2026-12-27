package com.example.conteoApp.security;

public record UsuarioResponse(Long id, String username, RolUsuario role, boolean active) {
    static UsuarioResponse from(UsuarioEntity user) {
        return new UsuarioResponse(user.getId(), user.getUsername(), user.getRole(), user.isActive());
    }
}
