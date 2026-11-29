package cl.mpaz.mpaz_usuarios_service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.core.env.Environment;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/sesiones")
class SesionReservasController {
    private final Environment entorno;
    private final CuentaReservaRepository cuentas;
    private final Pbkdf2PasswordEncoder claves = Pbkdf2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    private final Map<String, Sesion> sesiones = new ConcurrentHashMap<>();

    SesionReservasController(Environment entorno, CuentaReservaRepository cuentas) {
        this.entorno = entorno;
        this.cuentas = cuentas;
    }

    @PostMapping(value = "/registro", consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    void registrar(@RequestParam("usuario") String usuario, @RequestParam("clave") String clave,
                   @RequestParam("documento") org.springframework.web.multipart.MultipartFile documento) {
        validarDocumento(documento);
        registrar(new Credenciales(usuario, clave));
    }

    private void validarDocumento(org.springframework.web.multipart.MultipartFile documento) {
        String nombre = documento.getOriginalFilename();
        String extension = nombre == null ? "" : nombre.toLowerCase(Locale.ROOT);
        if (documento.isEmpty() || documento.getSize() > 5L * 1024 * 1024 ||
                !(extension.endsWith(".pdf") || extension.endsWith(".doc") || extension.endsWith(".docx"))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Adjunta un PDF o Word de hasta 5 MB");
        }
        try (var archivo = documento.getInputStream()) {
            byte[] cabecera = archivo.readNBytes(8);
            byte[] firma = extension.endsWith(".pdf") ? new byte[]{37, 80, 68, 70, 45}
                    : extension.endsWith(".docx") ? new byte[]{80, 75, 3, 4}
                    : new byte[]{(byte) 0xd0, (byte) 0xcf, 0x11, (byte) 0xe0, (byte) 0xa1, (byte) 0xb1, 0x1a, (byte) 0xe1};
            if (cabecera.length < firma.length || !java.util.Arrays.equals(firma, java.util.Arrays.copyOf(cabecera, firma.length))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El contenido no coincide con el tipo de archivo");
            }
        } catch (java.io.IOException error) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No fue posible leer el documento");
        }
    }

    void registrar(Credenciales datos) {
        String usuario = normalizar(datos.usuario());
        if (!usuario.matches("[a-z0-9._-]{1,64}@escuela\\.cl")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Usa un correo ficticio @escuela.cl");
        }
        validarClaveNueva(datos.clave());
        try {
            // Una inserción explícita impide reemplazar la clave de una cuenta existente.
            cuentas.insertar(usuario, claves.encode(datos.clave()));
        } catch (DataIntegrityViolationException error) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cuenta ya está registrada");
        }
    }

    @PostMapping
    Acceso iniciar(@RequestBody Credenciales datos) {
        String usuario = normalizar(datos.usuario());
        String rol = usuario.equals("inspector") ? "INSPECTOR" : "SOLICITANTE";
        if (!claveValida(usuario, datos.clave())) {
            throw noAutorizado();
        }
        Instant ahora = Instant.now();
        sesiones.values().removeIf(sesion -> !sesion.expira().isAfter(ahora));
        String token = UUID.randomUUID().toString();
        Identidad identidad = new Identidad(usuario, rol);
        sesiones.put(token, new Sesion(identidad, ahora.plusSeconds(3600)));
        return new Acceso(token, identidad.usuario(), identidad.rol());
    }

    @PostMapping("/actual/clave")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cambiarClave(@RequestHeader(value = "Authorization", required = false) String authorization,
                      @RequestBody CambioClave datos) {
        String usuario = actual(authorization).usuario();
        validarClaveNueva(datos.nueva());
        if (!claveValida(usuario, datos.actual())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La contraseña actual es incorrecta");
        }
        if (datos.nueva().equals(datos.actual())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingresa una contraseña distinta");
        }
        cuentas.save(new CuentaReserva(usuario, claves.encode(datos.nueva())));
    }

    @GetMapping("/actual")
    Identidad actual(@RequestHeader(value = "Authorization", required = false) String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw noAutorizado();
        }
        Sesion sesion = sesiones.get(authorization.substring(7));
        if (sesion == null || !sesion.expira().isAfter(Instant.now())) {
            throw noAutorizado();
        }
        return sesion.identidad();
    }

    private boolean claveValida(String usuario, String clave) {
        if (usuario.isBlank() || clave == null || clave.length() > 128) {
            return false;
        }
        var cuenta = cuentas.findById(usuario);
        if (cuenta.isPresent()) {
            return claves.matches(clave, cuenta.get().hashClave);
        }
        if (!usuario.equals("docente") && !usuario.equals("inspector")) {
            return false;
        }
        String configurada = entorno.getProperty("mpaz.reservas." + usuario + "-clave");
        return configurada != null && !configurada.isBlank() && MessageDigest.isEqual(
                configurada.getBytes(StandardCharsets.UTF_8), clave.getBytes(StandardCharsets.UTF_8));
    }

    private void validarClaveNueva(String clave) {
        if (clave == null || clave.length() < 6 || clave.length() > 128) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña debe tener entre 6 y 128 caracteres");
        }
    }

    private String normalizar(String usuario) {
        return usuario == null ? "" : usuario.trim().toLowerCase(Locale.ROOT);
    }

    private ResponseStatusException noAutorizado() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales o sesión inválidas");
    }

    record Credenciales(String usuario, String clave) {}
    record CambioClave(String actual, String nueva) {}
    record Acceso(String token, String usuario, String rol) {}
    record Identidad(String usuario, String rol) {}
    private record Sesion(Identidad identidad, Instant expira) {}
}
