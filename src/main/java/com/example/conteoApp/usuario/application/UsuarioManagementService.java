package com.example.conteoApp.usuario.application;
import com.example.conteoApp.usuario.domain.RolUsuario;
import com.example.conteoApp.usuario.domain.UsuarioEntity;
import com.example.conteoApp.usuario.domain.UsuarioRepository;
import com.example.conteoApp.usuario.domain.event.AccesoUsuarioModificadoEvent;
import com.example.conteoApp.usuario.presentation.dto.UsuarioRequest;
import com.example.conteoApp.usuario.presentation.dto.UsuarioResponse;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class UsuarioManagementService {
    private final UsuarioRepository users;
    private final PasswordEncoder passwords;
    private final ApplicationEventPublisher events;

    public UsuarioManagementService(UsuarioRepository users, PasswordEncoder passwords,
                                    ApplicationEventPublisher events) {
        this.users = users;
        this.passwords = passwords;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return users.buscarTodos().stream().map(UsuarioResponse::from).toList();
    }

    @Transactional
    public UsuarioResponse crear(UsuarioRequest input) {
        String username = normalizar(input.getUsername());
        if (users.existeUsername(username)) throw new IllegalArgumentException("Ese nombre de usuario ya existe.");
        validarPassword(input.getPassword());
        if (input.getRole() == null) throw new IllegalArgumentException("Debes seleccionar un rol.");
        return UsuarioResponse.from(users.guardar(new UsuarioEntity(username, passwords.encode(input.getPassword()), input.getRole())));
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, UsuarioRequest input) {
        List<UsuarioEntity> activos = users.buscarActivosForUpdate();
        UsuarioEntity user = obtener(id);
        String username = normalizar(input.getUsername());
        users.buscarPorUsername(username).filter(other -> !other.getId().equals(id))
                .ifPresent(other -> { throw new IllegalArgumentException("Ese nombre de usuario ya existe."); });
        if (input.getRole() == null) throw new IllegalArgumentException("Debes seleccionar un rol.");
        if (user.isActive() && user.getRole() == RolUsuario.MASTER && input.getRole() != RolUsuario.MASTER
                && activos.stream().filter(u -> u.getRole() == RolUsuario.MASTER).count() <= 1) {
            throw new IllegalArgumentException("No se puede cambiar el rol del último usuario MASTER activo.");
        }
        if (!user.getUsername().equals(username) || user.getRole() != input.getRole()) {
            events.publishEvent(new AccesoUsuarioModificadoEvent(user.getUsername()));
        }
        user.setUsername(username);
        user.setRole(input.getRole());
        return UsuarioResponse.from(user);
    }

    @Transactional
    public void restablecerPassword(Long id, String password) {
        UsuarioEntity user = obtener(id);
        validarPassword(password);
        user.setPasswordHash(passwords.encode(password));
        events.publishEvent(new AccesoUsuarioModificadoEvent(user.getUsername()));
    }

    @Transactional
    public void desactivar(Long id) {
        List<UsuarioEntity> activos = users.buscarActivosForUpdate();
        UsuarioEntity user = obtener(id);
        if (!user.isActive()) return;
        if (user.getRole() == RolUsuario.MASTER && activos.stream()
                .filter(u -> u.getRole() == RolUsuario.MASTER).count() <= 1) {
            throw new IllegalArgumentException("No se puede desactivar el último usuario MASTER activo.");
        }
        user.setActive(false);
        events.publishEvent(new AccesoUsuarioModificadoEvent(user.getUsername()));
    }

    private UsuarioEntity obtener(Long id) {
        return users.buscarPorId(id).orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
    }
    private String normalizar(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("El nombre de usuario es obligatorio.");
        return value.trim().toLowerCase(Locale.ROOT);
    }
    private void validarPassword(String password) {
        if (password == null || password.length() < 12 || password.length() > 128) {
            throw new IllegalArgumentException("La contraseña debe tener entre 12 y 128 caracteres.");
        }
    }
}
