package cl.duoc.pixelzone.controller;

import cl.duoc.pixelzone.model.MovimientoStock;
import cl.duoc.pixelzone.model.TipoMovimiento;
import cl.duoc.pixelzone.service.InventarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/inventario")
@Tag(name = "Inventario", description = "Microservicio de movimientos de stock (kardex)")
public class InventarioController {

    public record MovimientoRequest(
            @NotNull(message = "El producto es obligatorio") Long productoId,
            @NotNull(message = "El tipo es obligatorio") TipoMovimiento tipo,
            @NotNull(message = "La cantidad es obligatoria") @Max(value = 100000, message = "Cantidad demasiado alta") Integer cantidad,
            @NotBlank(message = "El motivo es obligatorio") @Size(max = 200) String motivo) {
    }

    private final InventarioService inventario;

    public InventarioController(InventarioService inventario) {
        this.inventario = inventario;
    }

    @Operation(summary = "Historial de movimientos (ADMINISTRADOR y VENDEDOR)",
            description = "Filtra por producto con el parámetro opcional productoId.")
    @GetMapping("/movimientos")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','VENDEDOR')")
    public List<MovimientoStock> listar(@RequestParam(required = false) Long productoId) {
        return inventario.listar(productoId);
    }

    @Operation(summary = "Registra una entrada, salida o ajuste de stock (ADMINISTRADOR)",
            description = "ENTRADA suma, SALIDA resta y AJUSTE fija el stock al valor indicado.")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Movimiento registrado y stock actualizado"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado"),
            @ApiResponse(responseCode = "409", description = "Cantidad inválida o stock insuficiente")})
    @PostMapping("/movimientos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public MovimientoStock registrar(@Valid @RequestBody MovimientoRequest req, Authentication auth) {
        return inventario.registrar(req.productoId(), req.tipo(), req.cantidad(), req.motivo(), auth.getName());
    }
}
