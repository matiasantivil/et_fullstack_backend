package cl.duoc.pixelzone.service;

import cl.duoc.pixelzone.dto.*;
import cl.duoc.pixelzone.model.Rol;
import cl.duoc.pixelzone.model.Usuario;
import cl.duoc.pixelzone.repository.UsuarioRepository;
import cl.duoc.pixelzone.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UsuarioRepository usuarios;
    private final UsuarioService usuarioService;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UsuarioRepository usuarios, UsuarioService usuarioService, PasswordEncoder encoder, JwtService jwt) {
        this.usuarios = usuarios;
        this.usuarioService = usuarioService;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public AuthResponse login(LoginRequest req) {
        Usuario u = usuarios.findByCorreoIgnoreCase(req.correo())
                .filter(x -> encoder.matches(req.password(), x.getPassword()))
                .orElseThrow(() -> new BadCredentialsException("Correo o contraseña incorrectos"));
        return respuesta(u);
    }

    /** El registro de la tienda siempre crea usuarios con rol CLIENTE. */
    public AuthResponse registrar(UsuarioRequest req) {
        Usuario u = usuarioService.crearEntidad(req, Rol.CLIENTE);
        return respuesta(u);
    }

    /** Renueva el access token a partir de un refresh token vigente. */
    public AuthResponse renovar(RefreshRequest req) {
        var claims = jwt.validar(req.refreshToken(), JwtService.TIPO_REFRESH)
                .orElseThrow(() -> new BadCredentialsException("El refresh token no es válido o expiró"));
        Usuario u = usuarios.findByCorreoIgnoreCase(claims.getSubject())
                .orElseThrow(() -> new BadCredentialsException("El usuario ya no existe"));
        return respuesta(u);
    }

    private AuthResponse respuesta(Usuario u) {
        return new AuthResponse(jwt.generarAccessToken(u), jwt.generarRefreshToken(u), "Bearer",
                jwt.segundosAccess(), UsuarioResponse.de(u));
    }
}
