package cl.mpaz.mpaz_usuarios_service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/sesiones")
class SesionReservasController {
    private final Environment entorno;
    private final Map<String, Sesion> sesiones = new ConcurrentHashMap<>();

    SesionReservasController(Environment entorno) {
        this.entorno = entorno;
    }

    @PostMapping
    Acceso iniciar(@RequestBody Credenciales datos) {
        if (datos.usuario() == null || datos.clave() == null) {
            throw noAutorizado();
        }
        String rol = switch (datos.usuario()) {
            case "docente" -> "SOLICITANTE";
            case "inspector" -> "INSPECTOR";
            default -> throw noAutorizado();
        };
        String clave = entorno.getProperty("mpaz.reservas." + datos.usuario() + "-clave");
        if (clave == null || clave.isBlank() || !java.security.MessageDigest.isEqual(
                clave.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                datos.clave().getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
            throw noAutorizado();
        }
        Instant ahora = Instant.now();
        sesiones.values().removeIf(sesion -> !sesion.expira().isAfter(ahora));
        String token = UUID.randomUUID().toString();
        Identidad identidad = new Identidad(datos.usuario(), rol);
        sesiones.put(token, new Sesion(identidad, ahora.plusSeconds(3600)));
        return new Acceso(token, identidad.usuario(), identidad.rol());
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

    private ResponseStatusException noAutorizado() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales o sesión inválidas");
    }

    record Credenciales(String usuario, String clave) {}
    record Acceso(String token, String usuario, String rol) {}
    record Identidad(String usuario, String rol) {}
    private record Sesion(Identidad identidad, Instant expira) {}
}
