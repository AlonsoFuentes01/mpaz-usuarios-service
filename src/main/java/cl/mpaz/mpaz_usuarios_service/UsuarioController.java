package cl.mpaz.mpaz_usuarios_service;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService servicio;

    public UsuarioController(UsuarioService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/{id}")
    public ResponseEntity<UsuarioRespuesta> buscarPorId(@PathVariable("id") Long id) {
        return servicio.buscarPorId(id)
                .map(usuario -> ResponseEntity.ok(
                        new UsuarioRespuesta(usuario.getId(), usuario.getRol())
                ))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    public record UsuarioRespuesta(Long id, Rol rol) {
    }
}