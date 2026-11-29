package cl.mpaz.mpaz_usuarios_service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class CuentaReservaIntegrationTest {
    @Autowired
    private SesionReservasController sesiones;

    @Test
    void registraUnaCuentaDocenteYPermiteCambiarSuClave() {
        var datos = new SesionReservasController.Credenciales("prueba.perfil@escuela.cl", "prueba-inicial");
        sesiones.registrar(datos);
        var sesion = sesiones.iniciar(datos);
        assertEquals("SOLICITANTE", sesion.rol());
        assertEquals(409, assertThrows(ResponseStatusException.class, () -> sesiones.registrar(datos))
                .getStatusCode().value());
        String token = "Bearer " + sesion.token();
        assertEquals(403, assertThrows(ResponseStatusException.class, () -> sesiones.cambiarClave(token,
                new SesionReservasController.CambioClave("incorrecta", "prueba-nueva")))
                .getStatusCode().value());
        sesiones.cambiarClave(token, new SesionReservasController.CambioClave("prueba-inicial", "prueba-nueva"));
        assertEquals(401, assertThrows(ResponseStatusException.class, () -> sesiones.iniciar(datos))
                .getStatusCode().value());
        assertEquals("SOLICITANTE", sesiones.iniciar(
                new SesionReservasController.Credenciales(datos.usuario(), "prueba-nueva")).rol());
    }

    @Test
    void impideRegistrarseComoInspector() {
        assertEquals(400, assertThrows(ResponseStatusException.class, () -> sesiones.registrar(
                new SesionReservasController.Credenciales("inspector", "prueba-inicial"))).getStatusCode().value());
    }
}
