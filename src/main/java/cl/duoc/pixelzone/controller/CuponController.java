package cl.duoc.pixelzone.controller;

import cl.duoc.pixelzone.model.Cupon;
import cl.duoc.pixelzone.service.CuponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/cupones")
@Tag(name = "Cupones", description = "Microservicio de cupones de descuento")
@Validated
public class CuponController {

    public record CuponRequest(
            @NotBlank(message = "El código es obligatorio")
            @Pattern(regexp = "^[A-Za-z0-9]{3,30}$", message = "El código debe tener entre 3 y 30 letras o números")
            String codigo,
            @NotNull(message = "El porcentaje es obligatorio")
            @Min(value = 1, message = "El porcentaje mínimo es 1") @Max(value = 90, message = "El porcentaje máximo es 90")
            Integer porcentaje,
            @PositiveOrZero(message = "El monto mínimo no puede ser negativo") BigDecimal montoMinimo,
            LocalDate vence,
            Boolean activo) {

        CuponService.CuponDatos datos() {
            return new CuponService.CuponDatos(codigo, porcentaje, montoMinimo, vence, activo);
        }
    }

    private final CuponService cupones;

    public CuponController(CuponService cupones) {
        this.cupones = cupones;
    }

    @Operation(summary = "Valida un cupón y calcula el descuento (público)")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Cupón válido con el descuento calculado"),
            @ApiResponse(responseCode = "404", description = "Cupón no encontrado"),
            @ApiResponse(responseCode = "409", description = "Cupón vencido, inactivo o compra bajo el mínimo")})
    @GetMapping("/validar")
    public CuponService.ValidacionCupon validar(@RequestParam String codigo,
                                                @RequestParam @PositiveOrZero(message = "El subtotal no puede ser negativo") BigDecimal subtotal) {
        return cupones.validar(codigo, subtotal);
    }

    @Operation(summary = "Lista los cupones (ADMINISTRADOR)")
    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<Cupon> listar() {
        return cupones.listar();
    }

    @Operation(summary = "Crea un cupón (ADMINISTRADOR)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public Cupon crear(@Valid @RequestBody CuponRequest req) {
        return cupones.crear(req.datos());
    }

    @Operation(summary = "Edita un cupón (ADMINISTRADOR)")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public Cupon actualizar(@PathVariable Long id, @Valid @RequestBody CuponRequest req) {
        return cupones.actualizar(id, req.datos());
    }

    @Operation(summary = "Elimina un cupón (ADMINISTRADOR)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public void eliminar(@PathVariable Long id) {
        cupones.eliminar(id);
    }
}
