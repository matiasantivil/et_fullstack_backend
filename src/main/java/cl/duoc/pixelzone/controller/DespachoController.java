package cl.duoc.pixelzone.controller;

import cl.duoc.pixelzone.model.MetodoEntrega;
import cl.duoc.pixelzone.service.DespachoService;
import cl.duoc.pixelzone.service.DespachoService.Cotizacion;
import cl.duoc.pixelzone.service.DespachoService.Seguimiento;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/despachos")
@Tag(name = "Despachos", description = "Microservicio de cotización de envío y seguimiento de órdenes")
public class DespachoController {

    public record DespachoRequest(
            @NotBlank(message = "La empresa es obligatoria") @Size(max = 50) String empresa,
            @NotBlank(message = "El código de seguimiento es obligatorio") @Size(max = 50) String codigoSeguimiento,
            LocalDate fechaEstimada) {
    }

    private final DespachoService despachos;

    public DespachoController(DespachoService despachos) {
        this.despachos = despachos;
    }

    @Operation(summary = "Cotiza el costo de envío (público)",
            description = "Despacho $3.990, gratis desde $50.000 en productos. Retiro en tienda siempre gratis.")
    @GetMapping("/cotizar")
    public Cotizacion cotizar(@RequestParam BigDecimal subtotal,
                              @RequestParam(defaultValue = "DESPACHO") MetodoEntrega metodo) {
        return despachos.cotizar(metodo, subtotal);
    }

    @Operation(summary = "Seguimiento de una orden (dueño, ADMINISTRADOR o VENDEDOR)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Etapas del envío"),
            @ApiResponse(responseCode = "403", description = "La orden pertenece a otro usuario"),
            @ApiResponse(responseCode = "404", description = "Orden no encontrada")})
    @GetMapping("/orden/{ordenId}")
    @PreAuthorize("isAuthenticated()")
    public Seguimiento seguimiento(@PathVariable Long ordenId, Authentication auth) {
        return despachos.seguimiento(ordenId, auth.getName());
    }

    @Operation(summary = "Registra empresa y código de seguimiento (ADMINISTRADOR)")
    @PutMapping("/orden/{ordenId}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public Seguimiento registrar(@PathVariable Long ordenId, @Valid @RequestBody DespachoRequest req) {
        return despachos.registrar(ordenId, req.empresa(), req.codigoSeguimiento(), req.fechaEstimada());
    }
}
