package com.GodOfGames.Usuarios.Z.config;

import com.GodOfGames.Usuarios.Z.models.Usuario;
import com.GodOfGames.Usuarios.Z.repositories.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DataInitializerTest {

    @Test
    void cargaTresUsuariosCuandoLaTablaEstaVacia() throws Exception {
        UsuarioRepository repo = mock(UsuarioRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(repo.count()).thenReturn(0L);
        when(encoder.encode(anyString())).thenReturn("hash");

        new DataInitializer().initData(repo, encoder).run();

        verify(repo, times(3)).save(any(Usuario.class));
        verify(encoder, times(3)).encode(argThat(clave -> clave != null && !clave.toString().isBlank()));
    }

    @Test
    void noCargaNadaSiYaExistenUsuarios() throws Exception {
        UsuarioRepository repo = mock(UsuarioRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        when(repo.count()).thenReturn(3L);

        new DataInitializer().initData(repo, encoder).run();

        verify(repo, never()).save(any(Usuario.class));
    }
}