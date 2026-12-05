package cl.duoc.pixelzone.controller;

import cl.duoc.pixelzone.dto.*;
import cl.duoc.pixelzone.service.AuthService;
import cl.duoc.pixelzone.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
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
    @SecurityRequirement(name = "bearerAuth")
    public UsuarioResponse perfil(Authentication authentication) {
        return usuarios.obtenerPorCorreo(authentication.getName());
    }

    @Operation(summary = "Actualiza los datos del usuario autenticado",
               description = "Permite cambiar nombre, apellidos, fecha de nacimiento y dirección. RUN, correo y rol no se modifican aquí.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Perfil actualizado"),
        @ApiResponse(responseCode = "400", description = "Datos inválidos"),
        @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    })
    @PutMapping("/perfil")
    @SecurityRequirement(name = "bearerAuth")
    public UsuarioResponse actualizarPerfil(@Valid @RequestBody PerfilRequest req, Authentication authentication) {
        return usuarios.actualizarPerfil(authentication.getName(), req);
    }

    @Operation(summary = "Cambia la contraseña del usuario autenticado", description = "Exige la contraseña actual.")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Contraseña cambiada"),
        @ApiResponse(responseCode = "400", description = "La nueva contraseña no cumple el largo (4 a 10)"),
        @ApiResponse(responseCode = "401", description = "Token ausente o inválido"),
        @ApiResponse(responseCode = "409", description = "La contraseña actual no es correcta")
    })
    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    public void cambiarPassword(@Valid @RequestBody CambioPasswordRequest req, Authentication authentication) {
        usuarios.cambiarPassword(authentication.getName(), req);
    }
}
