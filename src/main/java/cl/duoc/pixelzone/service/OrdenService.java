package cl.duoc.pixelzone.service;

import cl.duoc.pixelzone.dto.OrdenRequest;
import cl.duoc.pixelzone.dto.OrdenResponse;
import cl.duoc.pixelzone.exception.RecursoNoEncontradoException;
import cl.duoc.pixelzone.exception.ReglaNegocioException;
import cl.duoc.pixelzone.model.*;
import cl.duoc.pixelzone.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;

/**
 * Reglas de negocio de la compra:
 *  - cada producto debe existir y tener stock suficiente;
 *  - máximo 10 unidades por producto y 1 unidad si el producto es gratuito;
 *  - no se repite un producto en la misma orden;
 *  - el precio se toma del servidor (precio de oferta si existe), nunca del cliente;
 *  - al confirmar se descuenta el stock en la misma transacción.
 */
@Service
@Transactional
public class OrdenService {

    private final OrdenRepository ordenes;
    private final ProductoRepository productos;
    private final UsuarioRepository usuarios;
    private final ComunaRepository comunas;

    public OrdenService(OrdenRepository ordenes, ProductoRepository productos, UsuarioRepository usuarios, ComunaRepository comunas) {
        this.ordenes = ordenes;
        this.productos = productos;
        this.usuarios = usuarios;
        this.comunas = comunas;
    }

    public OrdenResponse crear(OrdenRequest req, String correoCliente) {
        Usuario usuario = usuarios.findByCorreoIgnoreCase(correoCliente)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
        Comuna comuna = comunas.findById(req.comunaId())
                .orElseThrow(() -> new RecursoNoEncontradoException("La comuna no existe"));

        Orden orden = Orden.builder().fecha(LocalDateTime.now()).usuario(usuario)
                .direccionEnvio(req.direccionEnvio().trim()).comuna(comuna)
                .estado(EstadoOrden.PAGADA).total(BigDecimal.ZERO).build();

        var vistos = new HashSet<Long>();
        BigDecimal total = BigDecimal.ZERO;
        for (OrdenRequest.Item item : req.items()) {
            if (!vistos.add(item.productoId())) throw new ReglaNegocioException("Un producto aparece repetido en la orden");
            Producto p = productos.findById(item.productoId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("Producto " + item.productoId() + " no encontrado"));
            if (p.getPrecioFinal().signum() == 0 && item.cantidad() > 1) {
                throw new ReglaNegocioException(p.getNombre() + " es gratuito y se limita a 1 unidad");
            }
            if (item.cantidad() > p.getStock()) {
                throw new ReglaNegocioException("No hay stock suficiente de " + p.getNombre() + " (disponible: " + p.getStock() + ")");
            }
            p.setStock(p.getStock() - item.cantidad());
            orden.getDetalles().add(DetalleOrden.builder().orden(orden).producto(p)
                    .cantidad(item.cantidad()).precioUnitario(p.getPrecioFinal()).build());
            total = total.add(p.getPrecioFinal().multiply(BigDecimal.valueOf(item.cantidad())));
        }
        orden.setTotal(total);
        return OrdenResponse.de(ordenes.save(orden));
    }

    @Transactional(readOnly = true)
    public List<OrdenResponse> listar() {
        return ordenes.findAllByOrderByFechaDesc().stream().map(OrdenResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<OrdenResponse> delCliente(String correo) {
        return ordenes.findByUsuarioCorreoIgnoreCaseOrderByFechaDesc(correo).stream().map(OrdenResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public OrdenResponse obtener(Long id) {
        return OrdenResponse.de(ordenes.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Orden no encontrada")));
    }

    public OrdenResponse cambiarEstado(Long id, EstadoOrden estado) {
        Orden o = ordenes.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Orden no encontrada"));
        // Al rechazar una orden se devuelve el stock que se había descontado.
        if (estado == EstadoOrden.RECHAZADA && o.getEstado() != EstadoOrden.RECHAZADA) {
            o.getDetalles().forEach(d -> d.getProducto().setStock(d.getProducto().getStock() + d.getCantidad()));
        }
        o.setEstado(estado);
        return OrdenResponse.de(o);
    }
}
