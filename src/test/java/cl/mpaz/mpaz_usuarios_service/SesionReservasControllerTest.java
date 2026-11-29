package cl.mpaz.mpaz_usuarios_service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class SesionReservasControllerTest {
    private final SesionReservasController controlador = new SesionReservasController(new MockEnvironment()
            .withProperty("mpaz.reservas.docente-clave", "docente-prueba")
            .withProperty("mpaz.reservas.inspector-clave", "inspector-prueba"), org.mockito.Mockito.mock(CuentaReservaRepository.class));

    @Test
    void iniciaSesionYRecuperaElPerfilDelServidor() {
        var sesion = controlador.iniciar(new SesionReservasController.Credenciales("inspector", "inspector-prueba"));
        assertEquals("INSPECTOR", sesion.rol());
        assertEquals("inspector", controlador.actual("Bearer " + sesion.token()).usuario());
    }

    @Test
    void rechazaClaveIncorrectaYTokenDesconocido() {
        assertEquals(401, assertThrows(ResponseStatusException.class, () -> controlador.iniciar(
                new SesionReservasController.Credenciales("docente", "incorrecta"))).getStatusCode().value());
        assertEquals(401, assertThrows(ResponseStatusException.class,
                () -> controlador.actual("Bearer inexistente")).getStatusCode().value());
    }
}
