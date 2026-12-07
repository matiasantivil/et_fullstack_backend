package cl.duoc.pixelzone.controller;

import cl.duoc.pixelzone.service.ReporteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reportes")
@Tag(name = "Reportes", description = "Microservicio de indicadores de ventas e inventario")
@PreAuthorize("hasAnyRole('ADMINISTRADOR','VENDEDOR')")
public class ReporteController {

    private final ReporteService reportes;

    public ReporteController(ReporteService reportes) {
        this.reportes = reportes;
    }

    @Operation(summary = "Resumen general: ventas, órdenes por estado, stock y usuarios por rol")
    @GetMapping("/resumen")
    public ReporteService.Resumen resumen() {
        return reportes.resumen();
    }

    @Operation(summary = "Productos más vendidos")
    @GetMapping("/top-productos")
    public List<ReporteService.ProductoVendido> topProductos(@RequestParam(defaultValue = "5") int limite) {
        return reportes.topProductos(limite);
    }

    @Operation(summary = "Ventas por categoría")
    @GetMapping("/ventas-por-categoria")
    public List<ReporteService.VentaCategoria> ventasPorCategoria() {
        return reportes.ventasPorCategoria();
    }
}
