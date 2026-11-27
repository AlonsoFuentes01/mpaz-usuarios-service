package cl.mpaz.mpaz_usuarios_service;

import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class UsuarioService {

    private final UsuarioRepository repositorio;

    public UsuarioService(UsuarioRepository repositorio) {
        this.repositorio = repositorio;
    }

    public Optional<Usuario> buscarPorId(Long id) {
        return repositorio.findById(id);
    }
}