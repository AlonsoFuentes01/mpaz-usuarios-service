package cl.mpaz.mpaz_usuarios_service;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Transactional
class UsuarioRepositoryTest {

    @Autowired
    private UsuarioRepository repositorio;

    @Autowired
    private EntityManager entityManager;

    @Test
    void guardaYRecuperaUsuarioConSuRol() {
        Usuario usuario = new Usuario(
                "Ana Pérez", "ana@example.com", Rol.MANTENCION
        );

        Long id = repositorio.saveAndFlush(usuario).getId();
        entityManager.clear();

        Usuario recuperado = repositorio.findById(id).orElseThrow();

        assertEquals("ana@example.com", recuperado.getCorreo());
        assertEquals(Rol.MANTENCION, recuperado.getRol());
    }
}
