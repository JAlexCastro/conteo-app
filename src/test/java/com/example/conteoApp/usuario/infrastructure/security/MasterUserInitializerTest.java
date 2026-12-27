package com.example.conteoApp.usuario.infrastructure.security;

import com.example.conteoApp.usuario.domain.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class MasterUserInitializerTest {
    @Test
    void noExigeCredencialesDeInicializacionCuandoYaHayUnMasterActivo() {
        UsuarioRepository users = mock(UsuarioRepository.class);
        when(users.existeMasterActivo()).thenReturn(true);
        MasterUserInitializer initializer = new MasterUserInitializer(users, mock(PasswordEncoder.class), "", "");

        assertDoesNotThrow(() -> initializer.run(new DefaultApplicationArguments(new String[0])));
        verify(users, never()).guardar(any());
    }

    @Test
    void exigeCredencialesSegurasCuandoTodaviaNoHayMasterActivo() {
        UsuarioRepository users = mock(UsuarioRepository.class);
        when(users.existeMasterActivo()).thenReturn(false);
        MasterUserInitializer initializer = new MasterUserInitializer(users, mock(PasswordEncoder.class), "", "corta");

        assertThrows(IllegalStateException.class,
                () -> initializer.run(new DefaultApplicationArguments(new String[0])));
    }
}
