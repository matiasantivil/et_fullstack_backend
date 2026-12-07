package cl.duoc.pixelzone.controller;

import cl.duoc.pixelzone.model.MedioPago;
import cl.duoc.pixelzone.service.PagoService;
import cl.duoc.pixelzone.service.PagoService.PagoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/pagos")
@Tag(name = "Pagos", description = "Microservicio de pagos de órdenes (pasarela simulada)")
public class PagoController {

    public record PagoRequest(
            @NotNull(message = "La orden es obligatoria") Long ordenId,
            @NotNull(message = "El medio de pago es obligatorio") MedioPago medio,
            @Size(max = 25) String numeroTarjeta) {
    }

    private final PagoService pagos;

    public PagoController(PagoService pagos) {
        this.pagos = pagos;
    }

    @Operation(summary = "Paga una orden propia",
            description = "Con tarjeta se exige un número de 13 a 19 dígitos; uno terminado en 0000 simula un rechazo del banco.")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Pago registrado (APROBADO o RECHAZADO)"),
            @ApiResponse(responseCode = "403", description = "La orden pertenece a otro usuario"),
            @ApiResponse(responseCode = "404", description = "Orden no encontrada"),
            @ApiResponse(responseCode = "409", description = "Orden anulada, ya pagada o tarjeta inválida")})
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','CLIENTE')")
    public PagoResponse pagar(@Valid @RequestBody PagoRequest req, Authentication auth) {
        return pagos.pagar(req.ordenId(), req.medio(), req.numeroTarjeta(), auth.getName());
    }

    @Operation(summary = "Pagos de una orden (dueño, ADMINISTRADOR o VENDEDOR)")
    @GetMapping("/orden/{ordenId}")
    @PreAuthorize("isAuthenticated()")
    public List<PagoResponse> deOrden(@PathVariable Long ordenId, Authentication auth) {
        return pagos.deOrden(ordenId, auth.getName());
    }

    @Operation(summary = "Todos los pagos (ADMINISTRADOR y VENDEDOR)")
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','VENDEDOR')")
    public List<PagoResponse> listar() {
        return pagos.listar();
    }

    @Operation(summary = "Reembolsa el pago de una orden anulada (ADMINISTRADOR)")
    @PutMapping("/{id}/reembolso")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public PagoResponse reembolsar(@PathVariable Long id) {
        return pagos.reembolsar(id);
    }
}
