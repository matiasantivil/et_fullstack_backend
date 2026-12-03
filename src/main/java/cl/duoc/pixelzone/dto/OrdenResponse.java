package cl.duoc.pixelzone.dto;

import cl.duoc.pixelzone.model.EstadoOrden;
import cl.duoc.pixelzone.model.Orden;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrdenResponse(Long id, LocalDateTime fecha, String cliente, String correo, String direccionEnvio,
                            String comuna, EstadoOrden estado, BigDecimal total, List<Detalle> detalles) {

    public record Detalle(Long productoId, String codigo, String nombre, Integer cantidad,
                          BigDecimal precioUnitario, BigDecimal subtotal) {
    }

    public static OrdenResponse de(Orden o) {
        var detalles = o.getDetalles().stream().map(d -> new Detalle(
                d.getProducto().getId(), d.getProducto().getCodigo(), d.getProducto().getNombre(),
                d.getCantidad(), d.getPrecioUnitario(),
                d.getPrecioUnitario().multiply(BigDecimal.valueOf(d.getCantidad())))).toList();
        var u = o.getUsuario();
        return new OrdenResponse(o.getId(), o.getFecha(), u.getNombre() + " " + u.getApellidos(), u.getCorreo(),
                o.getDireccionEnvio(), o.getComuna() != null ? o.getComuna().getNombre() : null,
                o.getEstado(), o.getTotal(), detalles);
    }
}
