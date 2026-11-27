package cl.mpaz.mpaz_usuarios_service;

import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UsuarioServiceTest {

    @Test
    void buscarPorId_devuelveElUsuarioEncontrado() {
        UsuarioRepository repositorio = mock(UsuarioRepository.class);
        Usuario usuario = new Usuario(
                "Ana Pérez", "ana@example.com", Rol.MANTENCION
        );
        when(repositorio.findById(1L)).thenReturn(Optional.of(usuario));

        UsuarioService servicio = new UsuarioService(repositorio);

        assertEquals(Optional.of(usuario), servicio.buscarPorId(1L));
    }
}