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
        var respaldo = new org.springframework.mock.web.MockMultipartFile("documento", "respaldo.pdf",
                "application/pdf", "%PDF-1.4".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        sesiones.registrar(datos.usuario(), datos.clave(), respaldo);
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
    void exigeUnRespaldoConFormatoPermitido() {
        var invalido = new org.springframework.mock.web.MockMultipartFile("documento", "respaldo.docx",
                "application/octet-stream", new byte[]{1, 2, 3});
        var error = assertThrows(ResponseStatusException.class, () -> sesiones.registrar(
                "sin.respaldo@escuela.cl", "prueba-inicial", invalido));
        assertEquals(400, error.getStatusCode().value());
    }

    @Test
    void impideRegistrarseComoInspector() {
        assertEquals(400, assertThrows(ResponseStatusException.class, () -> sesiones.registrar(
                new SesionReservasController.Credenciales("inspector", "prueba-inicial"))).getStatusCode().value());
    }
}
