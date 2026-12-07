package cl.duoc.pixelzone.service;

import cl.duoc.pixelzone.model.*;
import cl.duoc.pixelzone.repository.OrdenRepository;
import cl.duoc.pixelzone.repository.ProductoRepository;
import cl.duoc.pixelzone.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Microservicio de Reportes: indicadores de ventas para el panel de administración.
 * Solo cuenta como venta una orden no anulada (PAGADA, ENVIADA o ENTREGADA).
 */
@Service
public class ReporteService {

    public record Resumen(long ordenesTotales, long ordenesVigentes, BigDecimal ventasTotales, BigDecimal ticketPromedio,
                          long unidadesVendidas, Map<EstadoOrden, Long> ordenesPorEstado, long productos,
                          long productosStockCritico, long productosSinStock, Map<Rol, Long> usuariosPorRol) {
    }

    public record ProductoVendido(Long productoId, String codigo, String nombre, long unidades, BigDecimal monto) {
    }

    public record VentaCategoria(String categoria, long unidades, BigDecimal monto) {
    }

    private final OrdenRepository ordenes;
    private final ProductoRepository productos;
    private final UsuarioRepository usuarios;

    public ReporteService(OrdenRepository ordenes, ProductoRepository productos, UsuarioRepository usuarios) {
        this.ordenes = ordenes;
        this.productos = productos;
        this.usuarios = usuarios;
    }

    @Transactional(readOnly = true)
    public Resumen resumen() {
        List<Orden> todas = ordenes.findAll();
        List<Orden> vigentes = todas.stream().filter(o -> !o.getEstado().esAnulada()).toList();
        BigDecimal ventas = vigentes.stream().map(Orden::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal ticket = vigentes.isEmpty() ? BigDecimal.ZERO
                : ventas.divide(BigDecimal.valueOf(vigentes.size()), 0, RoundingMode.HALF_UP);
        long unidades = vigentes.stream().flatMap(o -> o.getDetalles().stream()).mapToLong(DetalleOrden::getCantidad).sum();
        Map<EstadoOrden, Long> porEstado = new EnumMap<>(EstadoOrden.class);
        for (EstadoOrden e : EstadoOrden.values()) porEstado.put(e, 0L);
        todas.forEach(o -> porEstado.merge(o.getEstado(), 1L, Long::sum));
        List<Producto> prods = productos.findAll();
        Map<Rol, Long> porRol = new EnumMap<>(Rol.class);
        for (Rol r : Rol.values()) porRol.put(r, 0L);
        usuarios.findAll().forEach(u -> porRol.merge(u.getRol(), 1L, Long::sum));
        return new Resumen(todas.size(), vigentes.size(), ventas, ticket, unidades, porEstado, prods.size(),
                prods.stream().filter(Producto::isAlertaStock).count(),
                prods.stream().filter(p -> p.getStock() == 0).count(), porRol);
    }

    /** Productos más vendidos por unidades (máximo {@code limite}). */
    @Transactional(readOnly = true)
    public List<ProductoVendido> topProductos(int limite) {
        Map<Producto, List<DetalleOrden>> porProducto = detallesVigentes().stream()
                .collect(Collectors.groupingBy(DetalleOrden::getProducto));
        return porProducto.entrySet().stream()
                .map(e -> new ProductoVendido(e.getKey().getId(), e.getKey().getCodigo(), e.getKey().getNombre(),
                        e.getValue().stream().mapToLong(DetalleOrden::getCantidad).sum(), monto(e.getValue())))
                .sorted(Comparator.comparingLong(ProductoVendido::unidades).reversed()
                        .thenComparing(ProductoVendido::nombre))
                .limit(Math.max(1, limite)).toList();
    }

    @Transactional(readOnly = true)
    public List<VentaCategoria> ventasPorCategoria() {
        Map<String, List<DetalleOrden>> porCategoria = detallesVigentes().stream()
                .collect(Collectors.groupingBy(d -> d.getProducto().getCategoria().getNombre(), TreeMap::new, Collectors.toList()));
        return porCategoria.entrySet().stream()
                .map(e -> new VentaCategoria(e.getKey(), e.getValue().stream().mapToLong(DetalleOrden::getCantidad).sum(),
                        monto(e.getValue())))
                .sorted(Comparator.comparing(VentaCategoria::monto).reversed()).toList();
    }

    private List<DetalleOrden> detallesVigentes() {
        return ordenes.findAll().stream().filter(o -> !o.getEstado().esAnulada())
                .flatMap(o -> o.getDetalles().stream()).toList();
    }

    private static BigDecimal monto(List<DetalleOrden> detalles) {
        return detalles.stream().map(d -> d.getPrecioUnitario().multiply(BigDecimal.valueOf(d.getCantidad())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
