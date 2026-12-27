package com.example.conteoApp.usuario.presentation.dto;
import com.example.conteoApp.usuario.domain.RolUsuario;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class UsuarioRequest {
    @NotBlank @Size(max = 100)
    private String username;
    @NotNull
    private RolUsuario role;
    @Size(min = 12, max = 128)
    private String password;
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public RolUsuario getRole() { return role; }
    public void setRole(RolUsuario role) { this.role = role; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
