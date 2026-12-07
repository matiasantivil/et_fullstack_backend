package cl.duoc.pixelzone.controller;

import cl.duoc.pixelzone.service.ResenaService;
import cl.duoc.pixelzone.service.ResenaService.ResenaResponse;
import cl.duoc.pixelzone.service.ResenaService.ResumenResenas;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/resenas")
@Tag(name = "Reseñas", description = "Microservicio de calificaciones y comentarios de productos")
public class ResenaController {

    public record ResenaRequest(
            @NotNull(message = "La calificación es obligatoria")
            @Min(value = 1, message = "La calificación mínima es 1") @Max(value = 5, message = "La calificación máxima es 5")
            Integer calificacion,
            @Size(max = 500, message = "El comentario no puede superar 500 caracteres") String comentario) {
    }

    private final ResenaService resenas;

    public ResenaController(ResenaService resenas) {
        this.resenas = resenas;
    }

    @Operation(summary = "Reseñas y promedio de un producto (público)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Reseñas del producto"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado")})
    @GetMapping("/producto/{productoId}")
    public ResumenResenas delProducto(@PathVariable Long productoId) {
        return resenas.delProducto(productoId);
    }

    @Operation(summary = "Publica una reseña (CLIENTE o ADMINISTRADOR que compró el producto)")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Reseña publicada"),
            @ApiResponse(responseCode = "400", description = "Calificación fuera de rango"),
            @ApiResponse(responseCode = "401", description = "Token ausente o inválido"),
            @ApiResponse(responseCode = "409", description = "No compró el producto o ya lo reseñó")})
    @PostMapping("/producto/{productoId}")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','CLIENTE')")
    public ResenaResponse crear(@PathVariable Long productoId, @Valid @RequestBody ResenaRequest req, Authentication auth) {
        return resenas.crear(productoId, req.calificacion(), req.comentario(), auth.getName());
    }

    @Operation(summary = "Elimina una reseña (su autor o el ADMINISTRADOR)")
    @ApiResponses({@ApiResponse(responseCode = "204", description = "Reseña eliminada"),
            @ApiResponse(responseCode = "403", description = "La reseña es de otro usuario"),
            @ApiResponse(responseCode = "404", description = "Reseña no encontrada")})
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("isAuthenticated()")
    public void eliminar(@PathVariable Long id, Authentication auth) {
        resenas.eliminar(id, auth.getName());
    }
}
