package cl.mpaz.mpaz_usuarios_service;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class CuentaReservaIntegrationTest {
    @Autowired
    private SesionReservasController sesiones;

    @Test
    void registraDocenteYConservaSuNombreAlCambiarLaClave() {
        var datos = new SesionReservasController.Credenciales(
                "prueba.perfil@escuela.cl", "prueba-inicial"
        );
        sesiones.registrar(datos.usuario(), datos.clave(), respaldoPdf(), " Juan ");

        var sesion = sesiones.iniciar(datos);
        assertEquals("SOLICITANTE", sesion.rol());
        assertEquals(datos.usuario(), sesion.usuario());
        assertEquals("Juan", sesion.nombre());
        assertEquals(409, assertThrows(ResponseStatusException.class, () -> sesiones.registrar(datos))
                .getStatusCode().value());

        String token = "Bearer " + sesion.token();
        assertEquals(403, assertThrows(ResponseStatusException.class, () -> sesiones.cambiarClave(
                token, new SesionReservasController.CambioClave("incorrecta", "prueba-nueva")
        )).getStatusCode().value());

        sesiones.cambiarClave(
                token, new SesionReservasController.CambioClave("prueba-inicial", "prueba-nueva")
        );
        assertEquals(401, assertThrows(ResponseStatusException.class, () -> sesiones.iniciar(datos))
                .getStatusCode().value());

        var nuevaSesion = sesiones.iniciar(
                new SesionReservasController.Credenciales(datos.usuario(), "prueba-nueva")
        );
        assertEquals("SOLICITANTE", nuevaSesion.rol());
        assertEquals("Juan", nuevaSesion.nombre());
    }

    @Test
    void registraSinNombreParaMantenerCompatibilidadConLaAppAnterior() {
        String correo = "prueba.sin.nombre@escuela.cl";
        String clave = "prueba-inicial";
        sesiones.registrar(correo, clave, respaldoPdf());

        var acceso = sesiones.iniciar(new SesionReservasController.Credenciales(correo, clave));
        assertEquals("prueba.sin.nombre", acceso.nombre());
    }

    @Test
    void rechazaUnNombreVacioOQueSuperaElLimite() {
        for (String nombre : new String[]{"   ", "x".repeat(81)}) {
            var error = assertThrows(ResponseStatusException.class, () -> sesiones.registrar(
                    "prueba.nombre@escuela.cl", "prueba-inicial", respaldoPdf(), nombre
            ));
            assertEquals(400, error.getStatusCode().value());
        }
    }

    @Test
    void exigeUnRespaldoConFormatoPermitido() {
        var invalido = new MockMultipartFile(
                "documento", "respaldo.docx", "application/octet-stream", new byte[]{1, 2, 3}
        );

        var error = assertThrows(ResponseStatusException.class, () -> sesiones.registrar(
                "sin.respaldo@escuela.cl", "prueba-inicial", invalido
        ));
        assertEquals(400, error.getStatusCode().value());
    }

    @Test
    void impideRegistrarseComoInspector() {
        var error = assertThrows(ResponseStatusException.class, () -> sesiones.registrar(
                new SesionReservasController.Credenciales("inspector", "prueba-inicial")
        ));
        assertEquals(400, error.getStatusCode().value());
    }

    @Test
    void actualizarPerfil_guardaNombreYFotoSinCambiarElCorreoNiLaClave() {
        var datos = new SesionReservasController.Credenciales("prueba.foto@escuela.cl", "prueba-inicial");
        sesiones.registrar(datos.usuario(), datos.clave(), respaldoPdf(), "Juan");
        var sesion = sesiones.iniciar(datos);
        String token = "Bearer " + sesion.token();

        assertEquals(401, assertThrows(ResponseStatusException.class, () ->
                sesiones.actualizarPerfil(null, new SesionReservasController.CambioPerfil("Juan", null)))
                .getStatusCode().value());
        assertEquals(400, assertThrows(ResponseStatusException.class, () ->
                sesiones.actualizarPerfil(token, new SesionReservasController.CambioPerfil("Juan", "invalida")))
                .getStatusCode().value());

        var perfil = sesiones.actualizarPerfil(
                token, new SesionReservasController.CambioPerfil("Juan Pérez", "/9j/2Q==")
        );
        assertEquals("Juan Pérez", perfil.nombre());
        sesiones.actualizarPerfil(token, new SesionReservasController.CambioPerfil("Juan P.", null));

        var actualizado = sesiones.iniciar(datos);
        assertEquals(datos.usuario(), actualizado.usuario());
        assertEquals("Juan P.", actualizado.nombre());
        assertEquals("/9j/2Q==", actualizado.fotoBase64());
    }

    private MockMultipartFile respaldoPdf() {
        return new MockMultipartFile(
                "documento", "respaldo.pdf", "application/pdf",
                "%PDF-1.4".getBytes(StandardCharsets.US_ASCII)
        );
    }
}