package cl.duoc.pixelzone.controller;

import cl.duoc.pixelzone.dto.UsuarioRequest;
import cl.duoc.pixelzone.dto.UsuarioResponse;
import cl.duoc.pixelzone.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/usuarios")
@Tag(name = "Usuarios", description = "Mantenedor de usuarios (solo administrador)")
public class UsuarioController {

    private final UsuarioService servicio;

    public UsuarioController(UsuarioService servicio) {
        this.servicio = servicio;
    }

    @Operation(summary = "Lista los usuarios")
    @GetMapping
    public List<UsuarioResponse> listar() {
        return servicio.listar();
    }

    @Operation(summary = "Obtiene un usuario")
    @GetMapping("/{id}")
    public UsuarioResponse obtener(@PathVariable Long id) {
        return servicio.obtener(id);
    }

    @Operation(summary = "Crea un usuario con su rol")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse crear(@Valid @RequestBody UsuarioRequest req) {
        return servicio.crear(req);
    }

    @Operation(summary = "Actualiza un usuario (la contraseña es opcional)")
    @PutMapping("/{id}")
    public UsuarioResponse actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioRequest req) {
        return servicio.actualizar(id, req);
    }

    @Operation(summary = "Elimina un usuario")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id, Authentication auth) {
        servicio.eliminar(id, auth.getName());
    }
}
