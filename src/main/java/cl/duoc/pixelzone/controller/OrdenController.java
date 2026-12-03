package cl.duoc.pixelzone.controller;

import cl.duoc.pixelzone.dto.OrdenRequest;
import cl.duoc.pixelzone.dto.OrdenResponse;
import cl.duoc.pixelzone.model.EstadoOrden;
import cl.duoc.pixelzone.service.OrdenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/ordenes")
@Tag(name = "Órdenes", description = "Compras de los clientes")
public class OrdenController {

    private final OrdenService servicio;

    public OrdenController(OrdenService servicio) {
        this.servicio = servicio;
    }

    @Operation(summary = "Crea una orden con el carrito del usuario autenticado (checkout)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrdenResponse crear(@Valid @RequestBody OrdenRequest req, Authentication auth) {
        return servicio.crear(req, auth.getName());
    }

    @Operation(summary = "Órdenes del usuario autenticado")
    @GetMapping("/mias")
    public List<OrdenResponse> mias(Authentication auth) {
        return servicio.delCliente(auth.getName());
    }

    @Operation(summary = "Lista todas las órdenes (ADMINISTRADOR y VENDEDOR)")
    @GetMapping
    public List<OrdenResponse> listar() {
        return servicio.listar();
    }

    @Operation(summary = "Detalle de una orden (ADMINISTRADOR y VENDEDOR)")
    @GetMapping("/{id}")
    public OrdenResponse obtener(@PathVariable Long id) {
        return servicio.obtener(id);
    }

    @Operation(summary = "Cambia el estado de una orden (ADMINISTRADOR y VENDEDOR)")
    @PutMapping("/{id}/estado")
    public OrdenResponse estado(@PathVariable Long id, @RequestParam EstadoOrden estado) {
        return servicio.cambiarEstado(id, estado);
    }
}
