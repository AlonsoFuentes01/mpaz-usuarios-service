package cl.mpaz.mpaz_usuarios_service;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UsuarioControllerTest {

    @Test
    void buscarPorId_responde200ConIdYRol() throws Exception {
        UsuarioService servicio = mock(UsuarioService.class);
        Usuario usuario = mock(Usuario.class);
        when(usuario.getId()).thenReturn(1L);
        when(usuario.getRol()).thenReturn(Rol.MANTENCION);
        when(servicio.buscarPorId(1L)).thenReturn(Optional.of(usuario));

        MockMvc mvc = MockMvcBuilders
                .standaloneSetup(new UsuarioController(servicio))
                .build();

        mvc.perform(get("/api/usuarios/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.rol").value("MANTENCION"));
    }
}