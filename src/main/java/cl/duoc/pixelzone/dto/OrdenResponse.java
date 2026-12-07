package cl.duoc.pixelzone.dto;

import cl.duoc.pixelzone.model.EstadoOrden;
import cl.duoc.pixelzone.model.MetodoEntrega;
import cl.duoc.pixelzone.model.Orden;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Orden tal como la ve el frontend: datos del cliente, entrega, montos y detalle. */
public record OrdenResponse(Long id, LocalDateTime fecha, String cliente, String correo, String direccionEnvio,
                            String comuna, EstadoOrden estado, MetodoEntrega metodoEntrega,
                            BigDecimal subtotal, BigDecimal descuento, String codigoCupon,
                            BigDecimal costoEnvio, BigDecimal total, List<Detalle> detalles) {

    public record Detalle(Long productoId, String codigo, String nombre, Integer cantidad,
                          BigDecimal precioUnitario, BigDecimal subtotal) {
    }

    public static OrdenResponse de(Orden o) {
        var detalles = o.getDetalles().stream().map(d -> new Detalle(
                d.getProducto().getId(), d.getProducto().getCodigo(), d.getProducto().getNombre(),
                d.getCantidad(), d.getPrecioUnitario(),
                d.getPrecioUnitario().multiply(BigDecimal.valueOf(d.getCantidad())))).toList();
        var u = o.getUsuario();
        BigDecimal envio = o.getCostoEnvio() != null ? o.getCostoEnvio() : BigDecimal.ZERO;
        BigDecimal descuento = o.getDescuento() != null ? o.getDescuento() : BigDecimal.ZERO;
        MetodoEntrega metodo = o.getMetodoEntrega() != null ? o.getMetodoEntrega() : MetodoEntrega.DESPACHO;
        return new OrdenResponse(o.getId(), o.getFecha(), u.getNombre() + " " + u.getApellidos(), u.getCorreo(),
                o.getDireccionEnvio(), o.getComuna() != null ? o.getComuna().getNombre() : null,
                o.getEstado(), metodo, o.getTotal().subtract(envio).add(descuento), descuento, o.getCodigoCupon(),
                envio, o.getTotal(), detalles);
    }
}
