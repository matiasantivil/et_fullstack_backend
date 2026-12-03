package cl.duoc.pixelzone.controller;

import cl.duoc.pixelzone.dto.ProductoRequest;
import cl.duoc.pixelzone.model.Producto;
import cl.duoc.pixelzone.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/productos")
@Tag(name = "Productos", description = "Catálogo (lectura pública) y mantenedor (solo administrador)")
public class ProductoController {

    private final ProductoService servicio;

    public ProductoController(ProductoService servicio) {
        this.servicio = servicio;
    }

    @Operation(summary = "Lista los productos, opcionalmente filtrados por categoría")
    @GetMapping
    public List<Producto> listar(@RequestParam(required = false) Long categoriaId) {
        return servicio.listar(categoriaId);
    }

    @Operation(summary = "Lista los productos en oferta")
    @GetMapping("/ofertas")
    public List<Producto> ofertas() {
        return servicio.ofertas();
    }

    @Operation(summary = "Lista los productos con stock igual o menor al stock crítico")
    @GetMapping("/stock-critico")
    public List<Producto> stockCritico() {
        return servicio.stockCritico();
    }

    @Operation(summary = "Obtiene un producto por id")
    @GetMapping("/{id}")
    public Producto obtener(@PathVariable Long id) {
        return servicio.obtener(id);
    }

    @Operation(summary = "Crea un producto (ADMINISTRADOR)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Producto crear(@Valid @RequestBody ProductoRequest req) {
        return servicio.crear(req);
    }

    @Operation(summary = "Actualiza un producto (ADMINISTRADOR)")
    @PutMapping("/{id}")
    public Producto actualizar(@PathVariable Long id, @Valid @RequestBody ProductoRequest req) {
        return servicio.actualizar(id, req);
    }

    @Operation(summary = "Elimina un producto (ADMINISTRADOR)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        servicio.eliminar(id);
    }
}
