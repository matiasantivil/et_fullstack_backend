package cl.duoc.pixelzone.service;

import cl.duoc.pixelzone.dto.CambioPasswordRequest;
import cl.duoc.pixelzone.dto.PerfilRequest;
import cl.duoc.pixelzone.dto.UsuarioRequest;
import cl.duoc.pixelzone.dto.UsuarioResponse;
import cl.duoc.pixelzone.exception.RecursoNoEncontradoException;
import cl.duoc.pixelzone.exception.ReglaNegocioException;
import cl.duoc.pixelzone.model.Rol;
import cl.duoc.pixelzone.model.Usuario;
import cl.duoc.pixelzone.repository.ComunaRepository;
import cl.duoc.pixelzone.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final ComunaRepository comunas;
    private final PasswordEncoder encoder;

    public UsuarioService(UsuarioRepository usuarios, ComunaRepository comunas, PasswordEncoder encoder) {
        this.usuarios = usuarios;
        this.comunas = comunas;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarios.findAll().stream().map(UsuarioResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtener(Long id) {
        return UsuarioResponse.de(buscar(id));
    }

    @Transactional(readOnly = true)
    public UsuarioResponse obtenerPorCorreo(String correo) {
        return usuarios.findByCorreoIgnoreCase(correo).map(UsuarioResponse::de)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
    }

    public UsuarioResponse crear(UsuarioRequest req) {
        if (req.rol() == null) throw new ReglaNegocioException("El tipo de usuario es obligatorio");
        return UsuarioResponse.de(crearEntidad(req, req.rol()));
    }

    Usuario crearEntidad(UsuarioRequest req, Rol rol) {
        String run = req.run().trim().toUpperCase();
        if (usuarios.existsByRun(run)) throw new ReglaNegocioException("Ya existe un usuario con ese RUN");
        if (usuarios.existsByCorreoIgnoreCase(req.correo())) throw new ReglaNegocioException("Ese correo ya está registrado");
        if (req.password() == null || req.password().isBlank()) throw new ReglaNegocioException("La contraseña es obligatoria");
        Usuario u = new Usuario();
        copiar(req, u);
        u.setRun(run);
        u.setRol(rol);
        u.setPassword(encoder.encode(req.password()));
        return usuarios.save(u);
    }

    public UsuarioResponse actualizar(Long id, UsuarioRequest req) {
        Usuario u = buscar(id);
        String run = req.run().trim().toUpperCase();
        if (!u.getRun().equals(run) && usuarios.existsByRun(run)) throw new ReglaNegocioException("Ya existe un usuario con ese RUN");
        if (!u.getCorreo().equalsIgnoreCase(req.correo()) && usuarios.existsByCorreoIgnoreCase(req.correo())) {
            throw new ReglaNegocioException("Ese correo ya está registrado");
        }
        copiar(req, u);
        u.setRun(run);
        if (req.rol() != null) u.setRol(req.rol());
        if (req.password() != null && !req.password().isBlank()) u.setPassword(encoder.encode(req.password()));
        return UsuarioResponse.de(u);
    }

    /** El usuario autenticado actualiza sus propios datos (no puede cambiar RUN, correo ni rol). */
    public UsuarioResponse actualizarPerfil(String correo, PerfilRequest req) {
        Usuario u = buscarPorCorreo(correo);
        u.setNombre(req.nombre().trim());
        u.setApellidos(req.apellidos().trim());
        u.setFechaNacimiento(req.fechaNacimiento());
        u.setDireccion(req.direccion().trim());
        u.setComuna(comunas.findById(req.comunaId())
                .orElseThrow(() -> new RecursoNoEncontradoException("La comuna no existe")));
        return UsuarioResponse.de(u);
    }

    /** Cambia la contraseña solo si la actual es correcta. */
    public void cambiarPassword(String correo, CambioPasswordRequest req) {
        Usuario u = buscarPorCorreo(correo);
        if (!encoder.matches(req.actual(), u.getPassword())) {
            throw new ReglaNegocioException("La contraseña actual no es correcta");
        }
        u.setPassword(encoder.encode(req.nueva()));
    }

    private Usuario buscarPorCorreo(String correo) {
        return usuarios.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
    }

    public void eliminar(Long id, String correoSolicitante) {
        Usuario u = buscar(id);
        if (u.getCorreo().equalsIgnoreCase(correoSolicitante)) throw new ReglaNegocioException("No puedes eliminar tu propia cuenta");
        usuarios.delete(u);
    }

    private void copiar(UsuarioRequest req, Usuario u) {
        u.setNombre(req.nombre().trim());
        u.setApellidos(req.apellidos().trim());
        u.setCorreo(req.correo().trim().toLowerCase());
        u.setFechaNacimiento(req.fechaNacimiento());
        u.setDireccion(req.direccion().trim());
        u.setComuna(comunas.findById(req.comunaId())
                .orElseThrow(() -> new RecursoNoEncontradoException("La comuna no existe")));
    }

    private Usuario buscar(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
    }
}
