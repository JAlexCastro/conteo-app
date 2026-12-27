package com.example.conteoApp.usuario.infrastructure.security;
import com.example.conteoApp.usuario.domain.RolUsuario;
import com.example.conteoApp.usuario.domain.UsuarioEntity;
import com.example.conteoApp.usuario.domain.UsuarioRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("!test")
public class MasterUserInitializer implements ApplicationRunner {
    private final UsuarioRepository users;
    private final PasswordEncoder passwords;
    private final String username;
    private final String password;

    public MasterUserInitializer(UsuarioRepository users, PasswordEncoder passwords,
                                 @Value("${MASTER_USERNAME:}") String username,
                                 @Value("${MASTER_PASSWORD:}") String password) {
        this.users = users;
        this.passwords = passwords;
        this.username = username;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.existeMasterActivo()) {
            return;
        }
        if (username.isBlank() || password.length() < 12 || password.length() > 128) {
            throw new IllegalStateException("No hay un usuario MASTER activo. Configura MASTER_USERNAME y una MASTER_PASSWORD de entre 12 y 128 caracteres para inicializarlo.");
        }
        if (users.existeUsername(username.trim())) {
            throw new IllegalStateException("MASTER_USERNAME ya pertenece a otra cuenta. Configura un nombre de usuario disponible.");
        }
        users.guardar(new UsuarioEntity(username.trim(), passwords.encode(password), RolUsuario.MASTER));
    }
}
