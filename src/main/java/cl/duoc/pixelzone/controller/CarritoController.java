package cl.duoc.pixelzone.controller;

import cl.duoc.pixelzone.service.CarritoService;
import cl.duoc.pixelzone.service.CarritoService.CarritoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/carrito")
@Tag(name = "Carrito", description = "Microservicio de carrito de compras guardado en el servidor")
@PreAuthorize("isAuthenticated()")
public class CarritoController {

    public record CantidadRequest(
            @NotNull(message = "La cantidad es obligatoria")
            @Min(value = 1, message = "La cantidad mínima es 1") @Max(value = 10, message = "La cantidad máxima es 10")
            Integer cantidad) {
    }

    private final CarritoService carrito;

    public CarritoController(CarritoService carrito) {
        this.carrito = carrito;
    }

    @Operation(summary = "Ver mi carrito", description = "Incluye subtotal y costo de despacho estimado.")
    @GetMapping
    public CarritoResponse ver(Authentication auth) {
        return carrito.ver(auth.getName());
    }

    @Operation(summary = "Agrega un producto o cambia su cantidad")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Carrito actualizado"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado"),
            @ApiResponse(responseCode = "409", description = "Stock insuficiente o más de 1 unidad de un juego gratuito")})
    @PutMapping("/items/{productoId}")
    public CarritoResponse fijar(@PathVariable Long productoId, @Valid @RequestBody CantidadRequest req, Authentication auth) {
        return carrito.fijarCantidad(productoId, req.cantidad(), auth.getName());
    }

    @Operation(summary = "Quita un producto del carrito")
    @DeleteMapping("/items/{productoId}")
    public CarritoResponse quitar(@PathVariable Long productoId, Authentication auth) {
        return carrito.quitar(productoId, auth.getName());
    }

    @Operation(summary = "Vacía el carrito")
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void vaciar(Authentication auth) {
        carrito.vaciar(auth.getName());
    }
}
