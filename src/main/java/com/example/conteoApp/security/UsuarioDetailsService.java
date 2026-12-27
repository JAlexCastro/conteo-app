package com.example.conteoApp.security;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioDetailsService implements UserDetailsService {
    private final UsuarioJpaRepository usuarios;
    public UsuarioDetailsService(UsuarioJpaRepository usuarios) { this.usuarios = usuarios; }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UsuarioEntity usuario = usuarios.findByUsernameIgnoreCase(username)
                .filter(UsuarioEntity::isActive)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario o contraseña incorrectos."));
        return User.withUsername(usuario.getUsername())
                .password(usuario.getPasswordHash())
                .roles(usuario.getRole().name())
                .disabled(!usuario.isActive())
                .build();
    }
}
