package cl.duoc.pixelzone.controller;

import cl.duoc.pixelzone.dto.*;
import cl.duoc.pixelzone.service.AuthService;
import cl.duoc.pixelzone.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación", description = "Inicio de sesión, registro y renovación de tokens JWT")
public class AuthController {

    private final AuthService auth;
    private final UsuarioService usuarios;

    public AuthController(AuthService auth, UsuarioService usuarios) {
        this.auth = auth;
        this.usuarios = usuarios;
    }

    @Operation(summary = "Inicia sesión y entrega access token y refresh token")
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return auth.login(req);
    }

    @Operation(summary = "Registra un cliente nuevo y deja la sesión iniciada")
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse registro(@Valid @RequestBody UsuarioRequest req) {
        return auth.registrar(req);
    }

    @Operation(summary = "Renueva el access token usando el refresh token")
    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest req) {
        return auth.renovar(req);
    }

    @Operation(summary = "Datos del usuario autenticado")
    @GetMapping("/perfil")
    public UsuarioResponse perfil(Authentication authentication) {
        return usuarios.obtenerPorCorreo(authentication.getName());
    }
}
