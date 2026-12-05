package cl.duoc.pixelzone.controller;

import cl.duoc.pixelzone.dto.OrdenRequest;
import cl.duoc.pixelzone.dto.OrdenResponse;
import cl.duoc.pixelzone.model.EstadoOrden;
import cl.duoc.pixelzone.service.OrdenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Órdenes de compra de la tienda.
 * <ul>
 *   <li>CLIENTE: compra (checkout), ve solo sus órdenes y puede cancelarlas antes del envío.</li>
 *   <li>VENDEDOR: solo visualiza las órdenes.</li>
 *   <li>ADMINISTRADOR: acceso total, incluido el cambio de estado.</li>
 * </ul>
 * Los permisos se validan dos veces: por URL en {@code SecurityConfig} y por método con {@code @PreAuthorize}.
 */
@RestController
@RequestMapping("/api/v1/ordenes")
@Tag(name = "Órdenes", description = "Compras de los clientes")
@SecurityRequirement(name = "bearerAuth")
public class OrdenController {

    private final OrdenService ordenService;

    public OrdenController(OrdenService ordenService) {
        this.ordenService = ordenService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','CLIENTE')")
    @Operation(summary = "Crear una orden (checkout)",
               description = "Crea la orden con el carrito del usuario autenticado y descuenta el stock de cada producto.")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Orden creada y pagada"),
        @ApiResponse(responseCode = "400", description = "Carrito vacío, cantidad fuera de rango o datos de envío inválidos"),
        @ApiResponse(responseCode = "401", description = "Token ausente o inválido"),
        @ApiResponse(responseCode = "403", description = "Rol sin permiso para comprar (VENDEDOR)"),
        @ApiResponse(responseCode = "404", description = "Un producto o la comuna no existe"),
        @ApiResponse(responseCode = "409", description = "Stock insuficiente, producto repetido o más de 1 unidad de un juego gratuito")
    })
    public OrdenResponse crear(@Valid @RequestBody OrdenRequest request, Authentication auth) {
        // auth.getName() es el correo del usuario (campo "sub" del JWT)
        return ordenService.crear(request, auth.getName());
    }

    @GetMapping("/mias")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Mis órdenes", description = "Órdenes del usuario autenticado, de la más reciente a la más antigua.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado de órdenes del usuario"),
        @ApiResponse(responseCode = "401", description = "Token ausente o inválido")
    })
    public List<OrdenResponse> mias(Authentication auth) {
        return ordenService.delCliente(auth.getName());
    }

    @PutMapping("/{id}/cancelar")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Cancelar una orden propia",
               description = "El cliente cancela su orden mientras está PAGADA (aún no enviada). El stock vuelve al inventario.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Orden cancelada"),
        @ApiResponse(responseCode = "401", description = "Token ausente o inválido"),
        @ApiResponse(responseCode = "403", description = "La orden pertenece a otro usuario"),
        @ApiResponse(responseCode = "404", description = "Orden no encontrada"),
        @ApiResponse(responseCode = "409", description = "La orden ya fue enviada, entregada o anulada")
    })
    public OrdenResponse cancelar(@PathVariable Long id, Authentication auth) {
        return ordenService.cancelarPorCliente(id, auth.getName());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','VENDEDOR')")
    @Operation(summary = "Listar todas las órdenes", description = "Disponible para ADMINISTRADOR y VENDEDOR.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Listado de órdenes"),
        @ApiResponse(responseCode = "401", description = "Token ausente o inválido"),
        @ApiResponse(responseCode = "403", description = "Rol sin permiso (CLIENTE)")
    })
    public List<OrdenResponse> listar() {
        return ordenService.listar();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','VENDEDOR')")
    @Operation(summary = "Obtener una orden por id", description = "Disponible para ADMINISTRADOR y VENDEDOR.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Orden encontrada"),
        @ApiResponse(responseCode = "401", description = "Token ausente o inválido"),
        @ApiResponse(responseCode = "403", description = "Rol sin permiso (CLIENTE)"),
        @ApiResponse(responseCode = "404", description = "Orden no encontrada")
    })
    public OrdenResponse obtener(@PathVariable Long id) {
        return ordenService.obtener(id);
    }

    @PutMapping("/{id}/estado")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Cambiar el estado de una orden",
               description = "Solo ADMINISTRADOR. Al anular la orden (RECHAZADA o CANCELADA) se devuelve el stock; una orden anulada no se reactiva.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Estado actualizado"),
        @ApiResponse(responseCode = "400", description = "Estado inválido"),
        @ApiResponse(responseCode = "401", description = "Token ausente o inválido"),
        @ApiResponse(responseCode = "403", description = "Rol sin permiso (VENDEDOR o CLIENTE)"),
        @ApiResponse(responseCode = "404", description = "Orden no encontrada"),
        @ApiResponse(responseCode = "409", description = "Se intentó reactivar una orden anulada")
    })
    public OrdenResponse cambiarEstado(@PathVariable Long id, @RequestParam EstadoOrden estado) {
        return ordenService.cambiarEstado(id, estado);
    }
}
